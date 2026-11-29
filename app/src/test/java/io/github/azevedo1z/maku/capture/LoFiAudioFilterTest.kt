package io.github.azevedo1z.maku.capture

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

class LoFiAudioFilterTest {

    private val sampleRate = 44_100

    private fun filter(hissLevel: Float = 0f) =
        LoFiAudioFilter(sampleRate, hissLevel = hissLevel, random = Random(SEED))

    private fun sine(frequencyHz: Double, amplitude: Int = 10_000, seconds: Double = 0.5) =
        ShortArray((sampleRate * seconds).toInt()) { i ->
            (amplitude * sin(2 * PI * frequencyHz * i / sampleRate)).roundToInt().toShort()
        }

    /** Signal peak after skipping the start, where the filter is still settling. */
    private fun steadyPeak(samples: ShortArray) = samples.drop(samples.size / 2).maxOf { abs(it.toInt()) }

    private fun largestStep(samples: ShortArray) = samples.toList().zipWithNext { a, b -> abs(b - a) }.max()

    @Test
    fun `removes a DC offset`() {
        val samples = ShortArray(sampleRate) { 8_000 }

        filter().process(samples, samples.size)

        assertTrue("left ${steadyPeak(samples)}", steadyPeak(samples) < 50)
    }

    @Test
    fun `keeps the voice band`() {
        val samples = sine(1_000.0)

        filter().process(samples, samples.size)

        assertTrue("peak ${steadyPeak(samples)}", steadyPeak(samples) in 9_000..10_500)
    }

    @Test
    fun `attenuates highs above the cutoff`() {
        val samples = sine(16_000.0)

        filter().process(samples, samples.size)

        assertTrue("peak ${steadyPeak(samples)}", steadyPeak(samples) < 3_000)
    }

    @Test
    fun `processes only the first count samples`() {
        val samples = ShortArray(10) { 1_000 }

        filter().process(samples, 5)

        assertEquals(1_000, samples[5].toInt())
        assertEquals(1_000, samples[9].toInt())
    }

    @Test
    fun `loud peaks saturate instead of wrapping around`() {
        // Full-scale sine plus hiss pushes the peaks past the 16-bit range.
        val samples = sine(1_000.0, amplitude = Short.MAX_VALUE.toInt())

        filter(hissLevel = 0.05f).process(samples, samples.size)

        assertEquals("peaks should clip at the rail", Short.MAX_VALUE, samples.max())
        // A wrapped sample jumps by about 65,000; a 1 kHz sine plus hiss moves far less per sample.
        assertTrue("largest step ${largestStep(samples)}", largestStep(samples) < MAX_HONEST_STEP)
    }

    private companion object {
        const val SEED = 42
        const val MAX_HONEST_STEP = 20_000
    }
}
