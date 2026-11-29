package io.github.azevedo1z.maku.render

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class GlitchSchedulerTest {

    private fun scheduler(glitchesPerMinute: Float, maxFrames: Int = MAX_FRAMES) =
        GlitchScheduler(Random(SEED), glitchesPerMinute, maxFrames, MIN_INTENSITY, FRAME_RATE)

    @Test
    fun `zero rate never glitches`() {
        val glitches = scheduler(glitchesPerMinute = 0f)

        repeat(10_000) { assertEquals(0f, glitches.nextFrame()) }
    }

    @Test
    fun `a glitch never lasts longer than maxFrames`() {
        // Start probability of 1: a new glitch begins the moment the previous one ends.
        val glitches = scheduler(glitchesPerMinute = ALWAYS)
        val runLengths = glitchRunLengths(glitches, frames = 1_000)

        assertTrue("runs: $runLengths", runLengths.all { it in 1..MAX_FRAMES })
    }

    @Test
    fun `intensity stays between the minimum and 1`() {
        val glitches = scheduler(glitchesPerMinute = ALWAYS)

        repeat(1_000) {
            val intensity = glitches.nextFrame()
            assertTrue("intensity $intensity", intensity in MIN_INTENSITY..1f)
        }
    }

    @Test
    fun `average rate is close to the configured one`() {
        val glitches = scheduler(glitchesPerMinute = 3f, maxFrames = 1)
        val minutes = 200
        var events = 0

        repeat(minutes * SECONDS_PER_MINUTE * FRAME_RATE) { if (glitches.nextFrame() > 0f) events++ }

        val perMinute = events.toFloat() / minutes
        assertTrue("average of $perMinute per minute", perMinute in 2f..4f)
    }

    /**
     * Lengths of consecutive glitch runs. A run ends when the intensity changes, because each event
     * draws a fresh random intensity (two events sharing one exactly is practically impossible).
     */
    private fun glitchRunLengths(glitches: GlitchScheduler, frames: Int): List<Int> {
        val runs = mutableListOf<Int>()
        var previous = 0f
        repeat(frames) {
            val intensity = glitches.nextFrame()
            if (intensity == previous && runs.isNotEmpty()) runs[runs.lastIndex]++ else runs.add(1)
            previous = intensity
        }
        return runs
    }

    private companion object {
        const val SEED = 42
        const val FRAME_RATE = 30
        const val SECONDS_PER_MINUTE = 60
        const val MAX_FRAMES = 3
        const val MIN_INTENSITY = 0.4f

        /** A rate that makes a glitch start on every frame where none is running. */
        const val ALWAYS = (SECONDS_PER_MINUTE * FRAME_RATE).toFloat()
    }
}
