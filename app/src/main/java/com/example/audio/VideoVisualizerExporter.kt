package com.example.audio

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.media.MediaMuxer
import android.net.Uri
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.model.DawProject
import com.example.model.VisualizerConfig
import com.example.model.VisualizerStyle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

class VideoVisualizerExporter(
    private val context: Context,
    private val audioExporter: AudioExporter
) {
    suspend fun export1440p60Video(
        project: DawProject,
        destinationUri: Uri? = null,
        onProgress: (Float, String) -> Unit
    ): ExportResult = withContext(Dispatchers.IO) {
        val exportDir = File(context.filesDir, "exports").apply { mkdirs() }
        val safeName = project.name.replace(Regex("[^a-zA-Z0-9_-]"), "_").ifBlank { "Instrumentallity_Viz" }
        val outFile = File(exportDir, "${safeName}_1440p60_${System.currentTimeMillis()}.mp4")

        val width = 2560
        val height = 1440
        val fps = 60
        val sampleRate = 44100

        try {
            onProgress(0.05f, "Rendering master audio...")
            val pcmStereo = audioExporter.renderProjectPcmFloat(project, sampleRate) {}
            val totalSeconds = (pcmStereo.size / 2f) / sampleRate.toFloat()
            val totalFrames = (totalSeconds * fps).roundToInt().coerceIn(60, fps * 60)

            onProgress(0.15f, "Encoding 1440p @ 60fps H.264...")
            val videoFormat = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, width, height).apply {
                setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface)
                setInteger(MediaFormat.KEY_BIT_RATE, 18_000_000)
                setInteger(MediaFormat.KEY_FRAME_RATE, fps)
                setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
            }

            val videoCodec = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC)
            videoCodec.configure(videoFormat, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            val inputSurface = videoCodec.createInputSurface()
            videoCodec.start()

            val audioFormat = MediaFormat.createAudioFormat(MediaFormat.MIMETYPE_AUDIO_AAC, sampleRate, 2).apply {
                setInteger(MediaFormat.KEY_AAC_PROFILE, MediaCodecInfo.CodecProfileLevel.AACObjectLC)
                setInteger(MediaFormat.KEY_BIT_RATE, 320_000)
                setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, 16384)
            }
            val audioCodec = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_AUDIO_AAC)
            audioCodec.configure(audioFormat, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            audioCodec.start()

            val muxer = MediaMuxer(outFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            var videoTrackIndex = -1
            var audioTrackIndex = -1
            var muxerStarted = false

            val videoInfo = MediaCodec.BufferInfo()
            val audioInfo = MediaCodec.BufferInfo()

            val samplesPerFrame = sampleRate / fps
            val pcmShorts = ShortArray(pcmStereo.size) { i ->
                (pcmStereo[i].coerceIn(-1f, 1f) * 32767f).roundToInt().toShort()
            }
            var audioShortOffset = 0
            var videoEosSent = false
            var audioEosSent = false
            var audioDone = false
            var videoDone = false

            val vizPaint = Paint(Paint.ANTI_ALIAS_FLAG)
            val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG)
            val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 42f
                alpha = 200
                typeface = ResourcesCompat.getFont(context, R.font.readex_pro_bold)
            }

            val config = project.visualizerConfig
            val bands = FloatArray(config.barCount.coerceIn(16, 64))

            try {
                for (frameIdx in 0..totalFrames) {
                    if (frameIdx < totalFrames) {
                        val canvas = inputSurface.lockCanvas(null)
                        try {
                            // Compute FFT-like energy bands from the corresponding audio slice
                            val sampleStart = frameIdx * samplesPerFrame
                            val stride = max(1, samplesPerFrame / bands.size)
                            for (b in bands.indices) {
                                var energy = 0f
                                for (k in 0 until stride) {
                                    val sIdx = ((sampleStart + b * stride + k) * 2).coerceIn(0, pcmStereo.size - 1)
                                    energy += abs(pcmStereo[sIdx])
                                }
                                val target = (energy / stride * 3.4f * config.sensitivity).coerceIn(0.03f, 1f)
                                bands[b] = bands[b] * 0.4f + target * 0.6f
                            }
                            drawVisualizerFrame(canvas, width, height, frameIdx, fps, project, config, bands, vizPaint, glowPaint, textPaint)
                        } finally {
                            inputSurface.unlockCanvasAndPost(canvas)
                        }
                    } else if (!videoEosSent) {
                        videoCodec.signalEndOfInputStream()
                        videoEosSent = true
                    }

                    // Drain video encoder
                    while (!videoDone) {
                        val outIdx = videoCodec.dequeueOutputBuffer(videoInfo, 2_000)
                        if (outIdx == MediaCodec.INFO_TRY_AGAIN_LATER) break
                        if (outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                            if (videoTrackIndex < 0) {
                                videoTrackIndex = muxer.addTrack(videoCodec.outputFormat)
                                if (videoTrackIndex >= 0 && audioTrackIndex >= 0 && !muxerStarted) {
                                    muxer.start()
                                    muxerStarted = true
                                }
                            }
                        } else if (outIdx >= 0) {
                            val buf = videoCodec.getOutputBuffer(outIdx)
                            if (videoInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG != 0) videoInfo.size = 0
                            if (buf != null && videoInfo.size > 0 && muxerStarted) {
                                buf.position(videoInfo.offset)
                                buf.limit(videoInfo.offset + videoInfo.size)
                                muxer.writeSampleData(videoTrackIndex, buf, videoInfo)
                            }
                            videoCodec.releaseOutputBuffer(outIdx, false)
                            if (videoInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) {
                                videoDone = true
                            }
                        }
                    }

                    // Feed and drain audio encoder concurrently
                    while (!audioDone) {
                        if (!audioEosSent) {
                            val inIdx = audioCodec.dequeueInputBuffer(1_000)
                            if (inIdx >= 0) {
                                val inBuf = audioCodec.getInputBuffer(inIdx)
                                if (inBuf == null) {
                                    audioCodec.queueInputBuffer(inIdx, 0, 0, 0L, 0)
                                } else {
                                    inBuf.clear()
                                    if (audioShortOffset >= pcmShorts.size) {
                                        audioCodec.queueInputBuffer(inIdx, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                                        audioEosSent = true
                                    } else {
                                        val maxShorts = (inBuf.remaining() / 2).coerceAtLeast(1)
                                        val count = minOf(2048, maxShorts, pcmShorts.size - audioShortOffset)
                                        val bb = ByteBuffer.allocate(count * 2).order(ByteOrder.LITTLE_ENDIAN)
                                        for (k in 0 until count) bb.putShort(pcmShorts[audioShortOffset + k])
                                        inBuf.put(bb.array())
                                        val ptsUs = (audioShortOffset / 2L) * 1_000_000L / sampleRate
                                        audioCodec.queueInputBuffer(inIdx, 0, count * 2, ptsUs, 0)
                                        audioShortOffset += count
                                    }
                                }
                            }
                        }
                        val outIdx = audioCodec.dequeueOutputBuffer(audioInfo, 1_000)
                        if (outIdx == MediaCodec.INFO_TRY_AGAIN_LATER) break
                        if (outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                            if (audioTrackIndex < 0) {
                                audioTrackIndex = muxer.addTrack(audioCodec.outputFormat)
                                if (videoTrackIndex >= 0 && audioTrackIndex >= 0 && !muxerStarted) {
                                    muxer.start()
                                    muxerStarted = true
                                }
                            }
                        } else if (outIdx >= 0) {
                            val buf = audioCodec.getOutputBuffer(outIdx)
                            if (audioInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG != 0) audioInfo.size = 0
                            if (buf != null && audioInfo.size > 0 && muxerStarted) {
                                buf.position(audioInfo.offset)
                                buf.limit(audioInfo.offset + audioInfo.size)
                                muxer.writeSampleData(audioTrackIndex, buf, audioInfo)
                            }
                            audioCodec.releaseOutputBuffer(outIdx, false)
                            if (audioInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) {
                                audioDone = true
                            }
                        }
                    }

                    if (frameIdx % 10 == 0) {
                        onProgress(0.15f + 0.80f * (frameIdx.toFloat() / totalFrames), "Rendering 1440p60 frame $frameIdx / $totalFrames")
                    }
                }
            } finally {
                runCatching { videoCodec.stop(); videoCodec.release() }
                runCatching { audioCodec.stop(); audioCodec.release() }
                runCatching { inputSurface.release() }
                if (muxerStarted) runCatching { muxer.stop() }
                runCatching { muxer.release() }
            }

            if (destinationUri != null) {
                context.contentResolver.openOutputStream(destinationUri)?.use { os ->
                    outFile.inputStream().use { it.copyTo(os) }
                }
            }

            onProgress(1f, "1440p60 MP4 ready!")
            ExportResult(
                success = true,
                filePath = outFile.absolutePath,
                formatLabel = "MP4 2560x1440 @ 60fps",
                sizeBytes = outFile.length(),
                message = "Exported 1440p60 video: ${outFile.name} (${outFile.length() / 1024} KB)"
            )
        } catch (t: Throwable) {
            ExportResult(
                success = false,
                filePath = outFile.absolutePath,
                formatLabel = "MP4 1440p60",
                sizeBytes = 0L,
                message = "1440p60 export error: ${t.localizedMessage ?: "Hardware encoder unavailable"}"
            )
        }
    }

    private fun drawVisualizerFrame(
        canvas: Canvas,
        w: Int,
        h: Int,
        frameIdx: Int,
        fps: Int,
        project: DawProject,
        config: VisualizerConfig,
        bands: FloatArray,
        paint: Paint,
        glowPaint: Paint,
        textPaint: Paint
    ) {
        canvas.drawColor(config.backgroundHex.toInt())
        val primaryColor = config.primaryHex.toInt()
        val secondaryColor = config.secondaryHex.toInt()
        val cx = w / 2f
        val cy = h / 2f
        val t = frameIdx.toFloat() / fps.toFloat()
        val bassEnergy = (bands[0] + bands[1] + bands[2]) / 3f

        // Subtle grid
        paint.color = Color.argb(36, 255, 255, 255)
        paint.strokeWidth = 2f
        paint.style = Paint.Style.STROKE
        for (gx in 0..w step 160) canvas.drawLine(gx.toFloat(), 0f, gx.toFloat(), h.toFloat(), paint)
        for (gy in 0..h step 160) canvas.drawLine(0f, gy.toFloat(), w.toFloat(), gy.toFloat(), paint)

        when (config.style) {
            VisualizerStyle.BARS, VisualizerStyle.AVEE_MIRROR -> {
                val barW = (w * 0.82f) / bands.size
                val startX = w * 0.09f
                paint.style = Paint.Style.FILL
                for (i in bands.indices) {
                    val mag = bands[i] * (h * 0.38f)
                    val x = startX + i * barW
                    paint.color = if (i % 2 == 0) primaryColor else secondaryColor
                    canvas.drawRoundRect(x + 4f, cy - mag, x + barW - 4f, cy + mag, 12f, 12f, paint)
                }
            }
            VisualizerStyle.RADIAL -> {
                val baseR = 260f + bassEnergy * 95f
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = 10f
                paint.color = secondaryColor
                canvas.drawCircle(cx, cy, baseR, paint)
                for (i in bands.indices) {
                    val ang = (i.toFloat() / bands.size) * 2.0 * PI + t * 0.6
                    val len = bands[i] * 320f
                    val x1 = cx + cos(ang).toFloat() * baseR
                    val y1 = cy + sin(ang).toFloat() * baseR
                    val x2 = cx + cos(ang).toFloat() * (baseR + len)
                    val y2 = cy + sin(ang).toFloat() * (baseR + len)
                    paint.color = if (i % 2 == 0) primaryColor else secondaryColor
                    canvas.drawLine(x1, y1, x2, y2, paint)
                }
            }
            VisualizerStyle.WAVEFORM -> {
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = 8f
                paint.color = primaryColor
                val path = Path()
                for (i in bands.indices) {
                    val x = (i.toFloat() / (bands.size - 1)) * w
                    val y = cy + sin(t * 8f + i * 0.45f) * bands[i] * (h * 0.35f)
                    if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                canvas.drawPath(path, paint)
            }
            VisualizerStyle.TUNNEL -> {
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = 6f
                for (ring in 1..8) {
                    val r = ((ring * 120f + t * 240f) % 900f) + bassEnergy * 60f
                    paint.color = if (ring % 2 == 0) primaryColor else secondaryColor
                    paint.alpha = ((1f - r / 960f) * 255).toInt().coerceIn(25, 255)
                    canvas.drawCircle(cx, cy, r, paint)
                }
            }
        }

        // Glow center badge
        glowPaint.color = primaryColor
        glowPaint.alpha = (40 + bassEnergy * 110).toInt().coerceIn(30, 180)
        canvas.drawCircle(cx, cy, 110f + bassEnergy * 50f, glowPaint)

        val songTitle = project.songMetadata.displayTitle(project.name)
        val artistSuffix = project.songMetadata.artistName.trim().takeIf { it.isNotBlank() }?.let { " — $it" }.orEmpty()
        canvas.drawText("Instrumentallity  •  $songTitle$artistSuffix  •  ${project.bpm.toInt()} BPM", 80f, 100f, textPaint)
    }
}
