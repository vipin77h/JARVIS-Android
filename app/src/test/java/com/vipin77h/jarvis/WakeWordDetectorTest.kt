package com.vipin77h.jarvis

import com.vipin77h.jarvis.core.voice.HeyJarvisWakeWordDetector
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.sin

class WakeWordDetectorTest {

    private fun synthesizeSpeechBandFrame(
        freqHz: Float = 680f,
        freq2Hz: Float = 1350f,
        amplitude: Float = 0.35f,
        samples: Int = HeyJarvisWakeWordDetector.FRAME_SIZE
    ): ShortArray {
        return ShortArray(samples) { idx ->
            val t = idx.toDouble() / HeyJarvisWakeWordDetector.SAMPLE_RATE_HZ
            val s = 0.65 * sin(2.0 * PI * freqHz * t) + 0.35 * sin(2.0 * PI * freq2Hz * t)
            (s * amplitude * 32767.0).toInt().coerceIn(-32768, 32767).toShort()
        }
    }

    private fun synthesizeSilenceFrame(amplitude: Float = 0.001f): ShortArray =
        ShortArray(HeyJarvisWakeWordDetector.FRAME_SIZE) { idx ->
            val v = sin(idx * 0.7) * amplitude * 32767.0
            v.toInt().coerceIn(-32768, 32767).toShort()
        }

    @Test
    fun `detects synthetic two-syllable Hey JARVIS speech cadence offline`() {
        val detector = HeyJarvisWakeWordDetector(sensitivity = 0.70f)
        var ts = 10_000L
        var detected: Boolean = false

        // Warmup 15 frames of quiet ambient noise
        repeat(15) {
            assertNull(detector.processFrame(synthesizeSilenceFrame(), timestampMs = ts))
            ts += 20L
        }
        // Syllable 1: "Hey" (~240ms)
        repeat(12) {
            detector.processFrame(synthesizeSpeechBandFrame(620f, 1450f, 0.34f), timestampMs = ts)
            ts += 20L
        }
        // Inter-word dip (~80ms)
        repeat(4) {
            detector.processFrame(synthesizeSilenceFrame(0.001f), timestampMs = ts)
            ts += 20L
        }
        // Syllable 2-3: "JAR-VIS" (~580ms)
        repeat(29) {
            detector.processFrame(synthesizeSpeechBandFrame(540f, 1180f, 0.42f), timestampMs = ts)
            ts += 20L
        }
        // Trailing end silence (>220ms)
        repeat(15) {
            val res = detector.processFrame(synthesizeSilenceFrame(), timestampMs = ts)
            if (res != null) {
                detected = true
                assertTrue(res.confidence >= 0.65f)
                assertTrue(res.signalToNoiseRatio >= 2.2f)
            }
            ts += 20L
        }
        assertTrue("Expected offline DSP detector to recognize two-syllable Hey JARVIS cadence", detected)
    }

    @Test
    fun `rejects faint near-noise-floor speech below SNR gate`() {
        val detector = HeyJarvisWakeWordDetector(sensitivity = 0.70f)
        var ts = 1_000L
        // Raise noise floor slightly with moderate ambient hum
        repeat(25) {
            assertNull(detector.processFrame(synthesizeSilenceFrame(0.025f), timestampMs = ts))
            ts += 20L
        }
        // Weak signal barely above ambient floor
        repeat(12) {
            assertNull(detector.processFrame(synthesizeSpeechBandFrame(620f, 1450f, 0.03f), timestampMs = ts))
            ts += 20L
        }
        repeat(4) {
            assertNull(detector.processFrame(synthesizeSilenceFrame(0.025f), timestampMs = ts))
            ts += 20L
        }
        repeat(24) {
            assertNull(detector.processFrame(synthesizeSpeechBandFrame(540f, 1180f, 0.032f), timestampMs = ts))
            ts += 20L
        }
        repeat(15) {
            assertNull(detector.processFrame(synthesizeSilenceFrame(0.025f), timestampMs = ts))
            ts += 20L
        }
    }

    @Test
    fun `rejects brief impulse clap and steady silence`() {
        val detector = HeyJarvisWakeWordDetector(sensitivity = 0.75f)
        var ts = 1_000L

        repeat(20) {
            assertNull(detector.processFrame(synthesizeSilenceFrame(), timestampMs = ts))
            ts += 20L
        }
        // Brief 80ms clap/impulse
        repeat(4) {
            assertNull(detector.processFrame(synthesizeSpeechBandFrame(900f, 2200f, 0.7f), timestampMs = ts))
            ts += 20L
        }
        repeat(20) {
            assertNull(detector.processFrame(synthesizeSilenceFrame(), timestampMs = ts))
            ts += 20L
        }
    }

    @Test
    fun `rejects overly long continuous monologue`() {
        val detector = HeyJarvisWakeWordDetector(sensitivity = 0.75f)
        var ts = 5_000L

        // Continuous 3.0s speech (> 2.1s cutoff)
        repeat(150) {
            assertNull(detector.processFrame(synthesizeSpeechBandFrame(600f, 1200f, 0.35f), timestampMs = ts))
            ts += 20L
        }
        repeat(20) {
            assertNull(detector.processFrame(synthesizeSilenceFrame(), timestampMs = ts))
            ts += 20L
        }
    }

    @Test
    fun `calibration template roundtrip and DTW matching work deterministically`() {
        val sampleCount = (HeyJarvisWakeWordDetector.SAMPLE_RATE_HZ * 1.2f).toInt()
        val fullPcm = ShortArray(sampleCount) { i ->
            val t = i.toDouble() / HeyJarvisWakeWordDetector.SAMPLE_RATE_HZ
            // Pause briefly around 0.25..0.32s to simulate "Hey [pause] JARVIS"
            if (t in 0.25..0.32) 0 else ((0.6 * sin(2 * PI * 640 * t) + 0.4 * sin(2 * PI * 1380 * t)) * 0.4 * 32767).toInt().toShort()
        }
        val json = HeyJarvisWakeWordDetector.extractCalibrationTemplate(fullPcm)
        assertNotNull(json)
        val decoded = HeyJarvisWakeWordDetector.decodeTemplate(json!!)
        assertTrue(decoded.size >= 8)
        val selfSimilarity = HeyJarvisWakeWordDetector.computeDtwCosineSimilarity(decoded, decoded)
        assertEquals(1.0f, selfSimilarity, 0.02f)

        // Feed matching utterance into personalized detector
        val personalizedDetector = HeyJarvisWakeWordDetector(sensitivity = 0.65f, templateJson = json)
        var ts = 20_000L
        var triggered = false
        var offset = 0
        while (offset + HeyJarvisWakeWordDetector.FRAME_SIZE <= fullPcm.size) {
            val frame = fullPcm.copyOfRange(offset, offset + HeyJarvisWakeWordDetector.FRAME_SIZE)
            if (personalizedDetector.processFrame(frame, frame.size, ts) != null) triggered = true
            offset += HeyJarvisWakeWordDetector.FRAME_SIZE
            ts += 20L
        }
        repeat(15) {
            val res = personalizedDetector.processFrame(synthesizeSilenceFrame(), timestampMs = ts)
            if (res != null) {
                triggered = true
                assertTrue(res.matchedPersonalizedTemplate)
            }
            ts += 20L
        }
        assertTrue(triggered)
    }
}
