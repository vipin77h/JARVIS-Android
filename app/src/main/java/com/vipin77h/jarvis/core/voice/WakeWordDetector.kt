package com.vipin77h.jarvis.core.voice

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt

interface WakeWordEngine {
    fun updateConfig(sensitivity: Float, templateJson: String)
    fun processFrame(pcm16: ShortArray, length: Int = pcm16.size, timestampMs: Long = System.currentTimeMillis()): WakeWordDetectionResult?
    fun reset()
}

data class WakeWordDetectionResult(
    val confidence: Float,
    val matchedPersonalizedTemplate: Boolean,
    val durationMs: Long,
    val signalToNoiseRatio: Float = 1f
)

data class AcousticFrameFeatures(
    val rms: Float,
    val voiceBandRatio: Float,
    val zeroCrossingRate: Float,
    val bands: FloatArray
)

/**
 * 100% offline, zero-cost DSP wake-word engine for "Hey JARVIS" operating on 16kHz mono PCM frames.
 *
 * How it works without cloud or paid SDKs:
 * 1. Adaptive noise-floor Voice Activity Detection (VAD) + 300-3400Hz Goertzel speech-band energy filter.
 * 2. Two-syllable cadence tracker ("Hey [dip] JAR-VIS") rejecting steady noise and brief single claps.
 * 3. Optional personalized 8-band log-spectrum Dynamic Time Warping (DTW) template matcher when the owner
 *    records 1-3 calibration samples of "Hey JARVIS" in Settings.
 */
class HeyJarvisWakeWordDetector(
    private val sampleRateHz: Int = SAMPLE_RATE_HZ,
    sensitivity: Float = 0.65f,
    templateJson: String = ""
) : WakeWordEngine {

    private var sensitivity: Float = sensitivity.coerceIn(0.35f, 0.95f)
    private var enrolledTemplate: List<FloatArray> = decodeTemplate(templateJson)

    private var noiseFloorRms: Float = 0.006f
    private var inSpeechSegment: Boolean = false
    private var segmentStartMs: Long = 0L
    private var lastVoiceMs: Long = 0L
    private var lastTriggerMs: Long = 0L
    private var peakCountInSegment: Int = 0
    private var currentlyInSyllable: Boolean = false
    private var lastSyllableTransitionMs: Long = 0L
    private var dipFramesCount: Int = 0
    private var speechBandSum: Float = 0f
    private var maxPeakRmsInSegment: Float = 0f
    private var segmentFrameCount: Int = 0
    private val capturedFeatureFrames = ArrayList<FloatArray>(MAX_SEGMENT_FRAMES)

    override fun updateConfig(sensitivity: Float, templateJson: String) {
        this.sensitivity = sensitivity.coerceIn(0.35f, 0.95f)
        this.enrolledTemplate = decodeTemplate(templateJson)
    }

    override fun reset() {
        inSpeechSegment = false
        segmentStartMs = 0L
        lastVoiceMs = 0L
        peakCountInSegment = 0
        currentlyInSyllable = false
        lastSyllableTransitionMs = 0L
        dipFramesCount = 0
        speechBandSum = 0f
        maxPeakRmsInSegment = 0f
        segmentFrameCount = 0
        capturedFeatureFrames.clear()
    }

    override fun processFrame(
        pcm16: ShortArray,
        length: Int,
        timestampMs: Long
    ): WakeWordDetectionResult? {
        if (length <= 0 || length > pcm16.size) return null
        if (timestampMs - lastTriggerMs < COOLDOWN_MS) {
            return null
        }

        val features = extractFeatures(pcm16, length, sampleRateHz)

        // Update adaptive noise floor slowly only when energy is close to background
        if (!inSpeechSegment && features.rms < noiseFloorRms * 2.4f) {
            noiseFloorRms = (noiseFloorRms * 0.96f + features.rms * 0.04f).coerceIn(0.002f, 0.08f)
        }

        val vadThreshold = max(0.015f, noiseFloorRms * (3.2f - sensitivity * 1.1f))
        val isVoiceFrame = features.rms >= vadThreshold &&
            features.voiceBandRatio >= 0.42f &&
            features.zeroCrossingRate in 0.015f..0.34f

        if (isVoiceFrame) {
            if (!inSpeechSegment) {
                inSpeechSegment = true
                segmentStartMs = timestampMs
                peakCountInSegment = 1
                currentlyInSyllable = true
                lastSyllableTransitionMs = timestampMs
                dipFramesCount = 0
                speechBandSum = 0f
                maxPeakRmsInSegment = 0f
                segmentFrameCount = 0
                capturedFeatureFrames.clear()
            } else if (!currentlyInSyllable && dipFramesCount >= 1) {
                currentlyInSyllable = true
                peakCountInSegment++
                lastSyllableTransitionMs = timestampMs
                dipFramesCount = 0
            }
            lastVoiceMs = timestampMs
            speechBandSum += features.voiceBandRatio
            if (features.rms > maxPeakRmsInSegment) maxPeakRmsInSegment = features.rms
            segmentFrameCount++
            if (capturedFeatureFrames.size < MAX_SEGMENT_FRAMES) {
                capturedFeatureFrames.add(features.bands)
            }

            // Abort overly long continuous speech (> 2.3s) so monologue doesn't accumulate forever
            if (timestampMs - segmentStartMs > MAX_UTTERANCE_MS) {
                reset()
            }
            return null
        }

        // Frame is below speech threshold while inside an active segment
        if (inSpeechSegment) {
            currentlyInSyllable = false
            dipFramesCount++
            val silenceSinceVoice = timestampMs - lastVoiceMs
            if (silenceSinceVoice >= END_SILENCE_MS) {
                val durationMs = (lastVoiceMs - segmentStartMs).coerceAtLeast(0L)
                val evaluation = evaluateSegment(durationMs)
                reset()
                if (evaluation != null) {
                    lastTriggerMs = timestampMs
                }
                return evaluation
            }
        }
        return null
    }

    private fun evaluateSegment(durationMs: Long): WakeWordDetectionResult? {
        // "Hey JARVIS" lasts roughly 420ms..1950ms and has at least 2 energy syllables ("Hey" + "JAR-VIS")
        if (durationMs !in MIN_UTTERANCE_MS..MAX_UTTERANCE_MS) return null
        if (segmentFrameCount < MIN_SPEECH_FRAMES) return null

        val avgVoiceBand = speechBandSum / segmentFrameCount.toFloat()
        if (avgVoiceBand < 0.48f) return null

        val snr = (maxPeakRmsInSegment / max(noiseFloorRms, 0.002f)).coerceIn(1f, 30f)
        if (snr < 2.2f) return null

        val template = enrolledTemplate
        if (template.isNotEmpty() && capturedFeatureFrames.size >= MIN_SPEECH_FRAMES) {
            val similarity = computeDtwCosineSimilarity(capturedFeatureFrames, template)
            val minSim = 0.78f - (sensitivity - 0.5f) * 0.14f
            if (similarity >= minSim && peakCountInSegment >= 2) {
                return WakeWordDetectionResult(
                    confidence = similarity.coerceIn(0f, 0.99f),
                    matchedPersonalizedTemplate = true,
                    durationMs = durationMs,
                    signalToNoiseRatio = snr
                )
            }
            return null
        }

        // Generic un-enrolled acoustic heuristic: requires 2..4 syllables in 420..2100ms with strong speech-band focus
        val hasMultiSyllableCadence = peakCountInSegment in 2..4
        val cadenceBonus = if (peakCountInSegment == 2 || peakCountInSegment == 3) 0.12f else 0.04f
        val durationCenterScore = 1f - (abs(durationMs - 1050L) / 1100f).coerceIn(0f, 0.5f)
        val rawConfidence = (avgVoiceBand * 0.58f + durationCenterScore * 0.34f + cadenceBonus).coerceIn(0f, 0.96f)
        val requiredConfidence = 0.77f - (sensitivity - 0.5f) * 0.18f

        return if (hasMultiSyllableCadence && rawConfidence >= requiredConfidence) {
            WakeWordDetectionResult(
                confidence = rawConfidence,
                matchedPersonalizedTemplate = false,
                durationMs = durationMs,
                signalToNoiseRatio = snr
            )
        } else {
            null
        }
    }

    companion object {
        const val SAMPLE_RATE_HZ = 16_000
        const val FRAME_SIZE = 320 // 20ms at 16kHz
        private const val MIN_UTTERANCE_MS = 420L
        private const val MAX_UTTERANCE_MS = 2100L
        private const val END_SILENCE_MS = 180L
        private const val COOLDOWN_MS = 2400L
        private const val MIN_SPEECH_FRAMES = 8
        private const val MAX_SEGMENT_FRAMES = 110

        private val BAND_FREQUENCIES_HZ = floatArrayOf(300f, 520f, 800f, 1150f, 1600f, 2150f, 2800f, 3400f)

        fun extractFeatures(pcm16: ShortArray, length: Int, sampleRateHz: Int = SAMPLE_RATE_HZ): AcousticFrameFeatures {
            var sumSq = 0.0
            var speechBandSq = 0.0
            var zeroCrossings = 0
            var prevSign = 0

            // Continuous 220Hz..3600Hz speech-band filter (1st-order HP @ 220Hz + 1st-order LP @ 3600Hz)
            val hpAlpha = 0.917
            val lpAlpha = 0.59
            var hpPrevX = 0.0
            var hpPrevY = 0.0
            var lpPrevY = 0.0

            for (i in 0 until length) {
                val x = pcm16[i] / 32768.0
                sumSq += x * x

                val hpY = hpAlpha * (hpPrevY + x - hpPrevX)
                hpPrevX = x
                hpPrevY = hpY
                val bpY = lpPrevY + lpAlpha * (hpY - lpPrevY)
                lpPrevY = bpY
                speechBandSq += bpY * bpY

                val sign = if (pcm16[i] >= 0) 1 else -1
                if (i > 0 && sign != prevSign) zeroCrossings++
                prevSign = sign
            }
            val rms = sqrt(sumSq / length.toDouble()).toFloat().coerceIn(0f, 1f)
            val zcr = zeroCrossings.toFloat() / max(1, length - 1).toFloat()
            val voiceRatio = if (sumSq > 1e-12) {
                (speechBandSq / sumSq).toFloat().coerceIn(0f, 1f)
            } else {
                0f
            }

            val bandEnergies = FloatArray(BAND_FREQUENCIES_HZ.size)
            BAND_FREQUENCIES_HZ.forEachIndexed { idx, freq ->
                val p = goertzelBandPower(pcm16, length, freq, sampleRateHz)
                bandEnergies[idx] = ln(1.0 + p * 1e4).toFloat()
            }

            // Normalize band vector to unit L2 norm for speaker/volume-invariant DTW similarity
            var normSq = 0f
            for (v in bandEnergies) normSq += v * v
            val invNorm = if (normSq > 1e-6f) 1f / sqrt(normSq) else 0f
            if (invNorm > 0f) {
                for (i in bandEnergies.indices) bandEnergies[i] *= invNorm
            }

            return AcousticFrameFeatures(
                rms = rms,
                voiceBandRatio = voiceRatio,
                zeroCrossingRate = zcr,
                bands = bandEnergies
            )
        }

        private fun goertzelBandPower(samples: ShortArray, length: Int, centerFreqHz: Float, sampleRateHz: Int): Double {
            val centerK = (0.5 + (length * centerFreqHz) / sampleRateHz).toInt()
            var total = 0.0
            for (k in max(1, centerK - 1)..(centerK + 1)) {
                val omega = (2.0 * PI * k) / length
                val coeff = 2.0 * cos(omega)
                var q0: Double
                var q1 = 0.0
                var q2 = 0.0
                for (i in 0 until length) {
                    val x = samples[i] / 32768.0
                    q0 = coeff * q1 - q2 + x
                    q2 = q1
                    q1 = q0
                }
                total += (q1 * q1 + q2 * q2 - q1 * q2 * coeff).coerceAtLeast(0.0) / max(1, length)
            }
            return total
        }

        fun extractCalibrationTemplate(pcm16: ShortArray, length: Int = pcm16.size, sampleRateHz: Int = SAMPLE_RATE_HZ): String? {
            val frames = mutableListOf<FloatArray>()
            var offset = 0
            while (offset + FRAME_SIZE <= length) {
                val slice = pcm16.copyOfRange(offset, offset + FRAME_SIZE)
                val f = extractFeatures(slice, slice.size, sampleRateHz)
                if (f.rms >= 0.015f && f.voiceBandRatio >= 0.38f) {
                    frames.add(f.bands)
                }
                offset += FRAME_SIZE
            }
            if (frames.size < MIN_SPEECH_FRAMES) return null
            return encodeTemplate(frames.take(MAX_SEGMENT_FRAMES))
        }

        fun encodeTemplate(frames: List<FloatArray>): String {
            return buildString {
                append('[')
                frames.forEachIndexed { fIdx, vec ->
                    if (fIdx > 0) append(',')
                    append('[')
                    vec.forEachIndexed { vIdx, value ->
                        if (vIdx > 0) append(',')
                        val scaled = (value * 10_000f).roundToInt() / 10_000f
                        append(scaled)
                    }
                    append(']')
                }
                append(']')
            }
        }

        fun decodeTemplate(json: String): List<FloatArray> {
            val trimmed = json.trim()
            if (trimmed.length < 4 || !trimmed.startsWith("[") || !trimmed.endsWith("]")) return emptyList()
            return runCatching {
                val inner = trimmed.substring(1, trimmed.length - 1).trim()
                if (inner.isEmpty()) return emptyList()
                val result = mutableListOf<FloatArray>()
                var depth = 0
                var start = -1
                for (i in inner.indices) {
                    when (inner[i]) {
                        '[' -> if (depth++ == 0) start = i + 1
                        ']' -> if (--depth == 0 && start >= 0) {
                            val rowText = inner.substring(start, i)
                            val values = rowText.split(',')
                                .mapNotNull { it.trim().toFloatOrNull() }
                                .toFloatArray()
                            if (values.isNotEmpty()) result.add(values)
                            start = -1
                        }
                    }
                }
                result
            }.getOrDefault(emptyList())
        }

        fun computeDtwCosineSimilarity(seqA: List<FloatArray>, seqB: List<FloatArray>): Float {
            if (seqA.isEmpty() || seqB.isEmpty()) return 0f
            val n = seqA.size
            val m = seqB.size
            val dp = Array(n + 1) { FloatArray(m + 1) { Float.POSITIVE_INFINITY } }
            dp[0][0] = 0f
            for (i in 1..n) {
                for (j in 1..m) {
                    val cosDist = 1f - cosineDot(seqA[i - 1], seqB[j - 1])
                    val bestPrev = min(dp[i - 1][j], min(dp[i][j - 1], dp[i - 1][j - 1]))
                    dp[i][j] = cosDist + bestPrev
                }
            }
            val avgDist = dp[n][m] / max(n, m).toFloat()
            return (1f - avgDist).coerceIn(0f, 1f)
        }

        private fun cosineDot(a: FloatArray, b: FloatArray): Float {
            val len = min(a.size, b.size)
            var sum = 0f
            for (i in 0 until len) sum += a[i] * b[i]
            return sum.coerceIn(-1f, 1f)
        }
    }
}
