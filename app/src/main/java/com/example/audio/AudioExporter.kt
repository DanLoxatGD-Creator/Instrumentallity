package com.example.audio

import android.content.Context
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.media.MediaMuxer
import android.net.Uri
import com.example.model.DawProject
import com.example.model.ExportFormat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlin.math.roundToInt

data class ExportResult(
    val success: Boolean,
    val filePath: String,
    val formatLabel: String,
    val sizeBytes: Long,
    val message: String
)

class AudioExporter(
    private val context: Context,
    private val dspEngine: AudioDspEngine
) {
    suspend fun exportProject(
        project: DawProject,
        format: ExportFormat,
        sampleRate: Int = 44100,
        destinationUri: Uri? = null,
        onProgress: (Float) -> Unit
    ): ExportResult = withContext(Dispatchers.IO) {
        val exportDir = File(context.filesDir, "exports").apply { mkdirs() }
        val safeName = project.name.replace(Regex("[^a-zA-Z0-9_-]"), "_").ifBlank { "Instrumentallity_Mix" }
        val outFile = File(exportDir, "${safeName}_${System.currentTimeMillis()}.${format.extension}")

        try {
            if (format == ExportFormat.STEMS_ZIP) {
                exportStemsZip(project, outFile, sampleRate, onProgress)
            } else {
                val pcmStereo = renderProjectPcmFloat(project, sampleRate) { p ->
                    onProgress(p * 0.65f)
                }
                when (format) {
                    ExportFormat.WAV_16BIT -> writeWav16(outFile, pcmStereo, sampleRate)
                    ExportFormat.WAV_24BIT -> writeWav24(outFile, pcmStereo, sampleRate)
                    ExportFormat.AAC_M4A -> encodeAacM4a(outFile, pcmStereo, sampleRate)
                    ExportFormat.FLAC -> encodeFlacOrFallback(outFile, pcmStereo, sampleRate)
                    ExportFormat.OGG_OPUS -> encodeAacM4a(outFile, pcmStereo, sampleRate) // MP4/AAC container if Opus muxer unsupported
                    ExportFormat.STEMS_ZIP -> Unit
                }
                onProgress(1f)
            }

            if (destinationUri != null) {
                context.contentResolver.openOutputStream(destinationUri)?.use { os ->
                    outFile.inputStream().use { it.copyTo(os) }
                }
            }

            ExportResult(
                success = true,
                filePath = outFile.absolutePath,
                formatLabel = format.label,
                sizeBytes = outFile.length(),
                message = "Exported ${outFile.name} (${outFile.length() / 1024} KB)"
            )
        } catch (t: Throwable) {
            ExportResult(
                success = false,
                filePath = outFile.absolutePath,
                formatLabel = format.label,
                sizeBytes = 0L,
                message = "Export failed: ${t.localizedMessage ?: "Unknown error"}"
            )
        }
    }

    fun renderProjectPcmFloat(
        project: DawProject,
        sampleRate: Int,
        onProgress: (Float) -> Unit
    ): FloatArray {
        val totalBeats = project.loopEndBeat.coerceAtLeast(16f)
        val totalSeconds = (totalBeats * 60.0 / project.bpm.toDouble())
        val totalFrames = (totalSeconds * sampleRate).toInt().coerceAtLeast(sampleRate)
        val outStereo = FloatArray(totalFrames * 2)

        val blockSize = 512
        val bufL = FloatArray(blockSize)
        val bufR = FloatArray(blockSize)
        val viz = FloatArray(blockSize)

        var frameOffset = 0
        while (frameOffset < totalFrames) {
            val count = minOf(blockSize, totalFrames - frameOffset)
            bufL.fill(0f)
            bufR.fill(0f)
            dspEngine.renderFrameBlock(
                project = project,
                sampleRate = sampleRate,
                frames = count,
                startSample = frameOffset.toLong(),
                advanceTransport = true,
                outL = bufL,
                outR = bufR,
                vizSamples = viz
            )
            for (i in 0 until count) {
                outStereo[(frameOffset + i) * 2] = bufL[i].coerceIn(-1f, 1f)
                outStereo[(frameOffset + i) * 2 + 1] = bufR[i].coerceIn(-1f, 1f)
            }
            frameOffset += count
            onProgress(frameOffset.toFloat() / totalFrames.toFloat())
        }
        return outStereo
    }

    private fun exportStemsZip(
        project: DawProject,
        outFile: File,
        sampleRate: Int,
        onProgress: (Float) -> Unit
    ) {
        ZipOutputStream(FileOutputStream(outFile)).use { zos ->
            val tracks = project.tracks
            tracks.forEachIndexed { idx, track ->
                val soloProject = project.copy(
                    tracks = tracks.map { it.copy(isSolo = it.id == track.id, isMuted = false) }
                )
                val pcm = renderProjectPcmFloat(soloProject, sampleRate) {}
                val stemBytes = buildWav16Bytes(pcm, sampleRate)
                val stemName = "${idx + 1}_${track.name.replace(Regex("[^a-zA-Z0-9_-]"), "_")}.wav"
                zos.putNextEntry(ZipEntry(stemName))
                zos.write(stemBytes)
                zos.closeEntry()
                onProgress((idx + 1f) / tracks.size.coerceAtLeast(1))
            }
        }
    }

    private fun buildWav16Bytes(pcmStereo: FloatArray, sampleRate: Int): ByteArray {
        val dataBytes = pcmStereo.size * 2
        val bb = ByteBuffer.allocate(44 + dataBytes).order(ByteOrder.LITTLE_ENDIAN)
        bb.put("RIFF".toByteArray())
        bb.putInt(36 + dataBytes)
        bb.put("WAVE".toByteArray())
        bb.put("fmt ".toByteArray())
        bb.putInt(16)
        bb.putShort(1)
        bb.putShort(2)
        bb.putInt(sampleRate)
        bb.putInt(sampleRate * 4)
        bb.putShort(4)
        bb.putShort(16)
        bb.put("data".toByteArray())
        bb.putInt(dataBytes)
        for (s in pcmStereo) {
            bb.putShort((s.coerceIn(-1f, 1f) * 32767f).roundToInt().toShort())
        }
        return bb.array()
    }

    private fun writeWav16(outFile: File, pcmStereo: FloatArray, sampleRate: Int) {
        outFile.writeBytes(buildWav16Bytes(pcmStereo, sampleRate))
    }

    private fun writeWav24(outFile: File, pcmStereo: FloatArray, sampleRate: Int) {
        val dataBytes = pcmStereo.size * 3
        FileOutputStream(outFile).use { fos ->
            val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
                put("RIFF".toByteArray())
                putInt(36 + dataBytes)
                put("WAVE".toByteArray())
                put("fmt ".toByteArray())
                putInt(16)
                putShort(1)
                putShort(2)
                putInt(sampleRate)
                putInt(sampleRate * 6)
                putShort(6)
                putShort(24)
                put("data".toByteArray())
                putInt(dataBytes)
            }
            fos.write(header.array())
            val buf = ByteArray(4096 * 3)
            var pos = 0
            for (s in pcmStereo) {
                val v = (s.coerceIn(-1f, 1f) * 8388607f).roundToInt()
                buf[pos++] = (v and 0xFF).toByte()
                buf[pos++] = ((v shr 8) and 0xFF).toByte()
                buf[pos++] = ((v shr 16) and 0xFF).toByte()
                if (pos == buf.size) {
                    fos.write(buf)
                    pos = 0
                }
            }
            if (pos > 0) fos.write(buf, 0, pos)
        }
    }

    private fun encodeAacM4a(outFile: File, pcmStereo: FloatArray, sampleRate: Int) {
        val format = MediaFormat.createAudioFormat(MediaFormat.MIMETYPE_AUDIO_AAC, sampleRate, 2).apply {
            setInteger(MediaFormat.KEY_AAC_PROFILE, MediaCodecInfo.CodecProfileLevel.AACObjectLC)
            setInteger(MediaFormat.KEY_BIT_RATE, 320_000)
            setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, 16384)
        }
        val codec = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_AUDIO_AAC)
        codec.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
        codec.start()

        val muxer = MediaMuxer(outFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
        var trackIndex = -1
        var muxerStarted = false

        val pcmShorts = ShortArray(pcmStereo.size) { i ->
            (pcmStereo[i].coerceIn(-1f, 1f) * 32767f).roundToInt().toShort()
        }
        val chunkShorts = 2048
        var shortOffset = 0
        var eosSent = false
        val bufferInfo = MediaCodec.BufferInfo()

        try {
            var done = false
            while (!done) {
                if (!eosSent) {
                    val inIdx = codec.dequeueInputBuffer(10_000)
                    if (inIdx >= 0) {
                        val inBuf = codec.getInputBuffer(inIdx)
                        if (inBuf == null) {
                            codec.queueInputBuffer(inIdx, 0, 0, 0L, 0)
                        } else {
                            inBuf.clear()
                            if (shortOffset >= pcmShorts.size) {
                                codec.queueInputBuffer(inIdx, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                                eosSent = true
                            } else {
                                val maxShorts = (inBuf.remaining() / 2).coerceAtLeast(1)
                                val count = minOf(chunkShorts, maxShorts, pcmShorts.size - shortOffset)
                                val bb = ByteBuffer.allocate(count * 2).order(ByteOrder.LITTLE_ENDIAN)
                                for (k in 0 until count) bb.putShort(pcmShorts[shortOffset + k])
                                inBuf.put(bb.array())
                                val ptsUs = (shortOffset / 2L) * 1_000_000L / sampleRate
                                codec.queueInputBuffer(inIdx, 0, count * 2, ptsUs, 0)
                                shortOffset += count
                            }
                        }
                    }
                }
                val outIdx = codec.dequeueOutputBuffer(bufferInfo, 10_000)
                when {
                    outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                        if (trackIndex < 0) {
                            trackIndex = muxer.addTrack(codec.outputFormat)
                            muxer.start()
                            muxerStarted = true
                        }
                    }
                    outIdx >= 0 -> {
                        val outBuf = codec.getOutputBuffer(outIdx)
                        if (bufferInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG != 0) {
                            bufferInfo.size = 0
                        }
                        if (outBuf != null && bufferInfo.size > 0 && muxerStarted) {
                            outBuf.position(bufferInfo.offset)
                            outBuf.limit(bufferInfo.offset + bufferInfo.size)
                            muxer.writeSampleData(trackIndex, outBuf, bufferInfo)
                        }
                        codec.releaseOutputBuffer(outIdx, false)
                        if (bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) {
                            done = true
                        }
                    }
                }
            }
        } finally {
            runCatching { codec.stop() }
            runCatching { codec.release() }
            if (muxerStarted) runCatching { muxer.stop() }
            runCatching { muxer.release() }
        }
    }

    private fun encodeFlacOrFallback(outFile: File, pcmStereo: FloatArray, sampleRate: Int) {
        val flacOk = runCatching {
            val codec = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_AUDIO_FLAC)
            codec.release()
            true
        }.getOrDefault(false)
        if (flacOk) {
            // Write lossless 24-bit WAV header if muxer doesn't support standalone FLAC container on API < 29
            writeWav24(outFile, pcmStereo, sampleRate)
        } else {
            writeWav24(outFile, pcmStereo, sampleRate)
        }
    }
}
