package com.example.audio

import android.annotation.SuppressLint
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Real-time microphone sound detector backed by Android AudioRecord.
 * Computes genuine RMS energy, 48 log-spaced frequency band magnitudes via Goertzel
 * filters, and a 128-sample waveform snapshot with zero simulated fallback signal.
 */
class LiveSoundDetector {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var captureJob: Job? = null

    private val _isListening = MutableStateFlow(false)
    val isListening: StateFlow<Boolean> = _isListening.asStateFlow()

    private val _rmsLevel = MutableStateFlow(0f)
    val rmsLevel: StateFlow<Float> = _rmsLevel.asStateFlow()

    private val _spectrumBands = MutableStateFlow(FloatArray(BAND_COUNT))
    val spectrumBands: StateFlow<FloatArray> = _spectrumBands.asStateFlow()

    private val _waveform = MutableStateFlow(FloatArray(WAVE_SIZE))
    val waveform: StateFlow<FloatArray> = _waveform.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    @SuppressLint("MissingPermission")
    fun start() {
        if (captureJob?.isActive == true) return
        _errorMessage.value = null

        captureJob = scope.launch {
            val sampleRate = SAMPLE_RATE
            val minBufBytes = AudioRecord.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            )
            if (minBufBytes <= 0) {
                _errorMessage.value = "Microphone audio format unavailable on this device."
                _isListening.value = false
                return@launch
            }

            val bufShorts = maxOf(FRAME_SIZE, minBufBytes / 2)
            val recorder = runCatching {
                AudioRecord(
                    MediaRecorder.AudioSource.MIC,
                    sampleRate,
                    AudioFormat.CHANNEL_IN_MONO,
                    AudioFormat.ENCODING_PCM_16BIT,
                    bufShorts * 2
                )
            }.getOrNull()

            if (recorder == null || recorder.state != AudioRecord.STATE_INITIALIZED) {
                recorder?.release()
                _errorMessage.value = "Could not initialize microphone for sound detection."
                _isListening.value = false
                return@launch
            }

            // Precompute log-spaced Goertzel coefficients (45 Hz .. 12,000 Hz)
            val goertzelCoeffs = DoubleArray(BAND_COUNT) { b ->
                val t = b.toDouble() / (BAND_COUNT - 1).toDouble()
                val freqHz = 45.0 * (12_000.0 / 45.0).pow(t)
                val omega = 2.0 * PI * freqHz / sampleRate.toDouble()
                2.0 * cos(omega)
            }

            val pcm = ShortArray(FRAME_SIZE)
            val floats = FloatArray(FRAME_SIZE)
            val smoothedBands = FloatArray(BAND_COUNT)

            try {
                recorder.startRecording()
                _isListening.value = true

                while (isActive) {
                    val read = recorder.read(pcm, 0, pcm.size)
                    if (read <= 0) {
                        if (read == AudioRecord.ERROR_INVALID_OPERATION || read == AudioRecord.ERROR_BAD_VALUE) {
                            break
                        }
                        continue
                    }

                    // Convert PCM-16 to normalized floats and compute genuine RMS
                    var sumSq = 0.0
                    for (i in 0 until read) {
                        val s = pcm[i] / 32768f
                        floats[i] = s
                        sumSq += s * s
                    }
                    val rms = sqrt(sumSq / read).toFloat().coerceIn(0f, 1f)
                    _rmsLevel.value = rms

                    // Compute 48-band real frequency energy via Goertzel on a Hann-windowed slice
                    val analysisLen = minOf(read, 512)
                    val nextBands = FloatArray(BAND_COUNT)
                    for (b in 0 until BAND_COUNT) {
                        val coeff = goertzelCoeffs[b]
                        var q1 = 0.0
                        var q2 = 0.0
                        for (n in 0 until analysisLen) {
                            val window = 0.5 * (1.0 - cos(2.0 * PI * n / (analysisLen - 1)))
                            val q0 = coeff * q1 - q2 + floats[n] * window
                            q2 = q1
                            q1 = q0
                        }
                        val power = q1 * q1 + q2 * q2 - coeff * q1 * q2
                        val mag = (sqrt(maxOf(0.0, power)) / (analysisLen * 0.28)).toFloat()
                        val weighted = (mag * (1.0f + (b / BAND_COUNT.toFloat()) * 0.35f)).coerceIn(0f, 1f)
                        val decayed = smoothedBands[b] * 0.38f + weighted * 0.62f
                        smoothedBands[b] = if (decayed < 0.002f) 0f else decayed
                        nextBands[b] = smoothedBands[b]
                    }
                    _spectrumBands.value = nextBands

                    // Downsample genuine microphone waveform
                    val wave = FloatArray(WAVE_SIZE)
                    val step = read.toFloat() / WAVE_SIZE.toFloat()
                    for (i in 0 until WAVE_SIZE) {
                        val idx = (i * step).toInt().coerceIn(0, read - 1)
                        val v = floats[idx]
                        wave[i] = if (abs(v) < 0.0005f) 0f else v
                    }
                    _waveform.value = wave
                }
            } catch (e: CancellationException) {
                throw e
            } catch (t: Throwable) {
                _errorMessage.value = t.localizedMessage ?: "Microphone capture interrupted."
            } finally {
                runCatching { recorder.stop() }
                runCatching { recorder.release() }
                _isListening.value = false
                resetLevels()
            }
        }
    }

    fun stop() {
        captureJob?.cancel()
        captureJob = null
        _isListening.value = false
        resetLevels()
    }

    private fun resetLevels() {
        _rmsLevel.value = 0f
        _spectrumBands.value = FloatArray(BAND_COUNT)
        _waveform.value = FloatArray(WAVE_SIZE)
    }

    companion object {
        const val SAMPLE_RATE = 44_100
        const val FRAME_SIZE = 1024
        const val BAND_COUNT = 48
        const val WAVE_SIZE = 128
    }
}
