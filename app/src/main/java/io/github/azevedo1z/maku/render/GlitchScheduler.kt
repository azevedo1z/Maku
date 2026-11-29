package io.github.azevedo1z.maku.render

import kotlin.random.Random

/**
 * Rolls the rare viewfinder and video glitches: on average [glitchesPerMinute] events per minute,
 * each lasting 1 to [maxFrames] frames at a fixed intensity between [minIntensity] and 1.
 */
internal class GlitchScheduler(
    private val random: Random,
    glitchesPerMinute: Float,
    private val maxFrames: Int,
    private val minIntensity: Float,
    frameRate: Int,
) {
    private val startProbability = glitchesPerMinute / (SECONDS_PER_MINUTE * frameRate)
    private var remainingFrames = 0
    private var intensity = 0f

    /** Glitch intensity for the next frame; 0 when there is no glitch. */
    fun nextFrame(): Float {
        if (remainingFrames == 0 && random.nextFloat() < startProbability) {
            remainingFrames = 1 + random.nextInt(maxFrames)
            intensity = minIntensity + random.nextFloat() * (1f - minIntensity)
        }
        if (remainingFrames == 0) return 0f
        remainingFrames--
        return intensity
    }

    private companion object {
        const val SECONDS_PER_MINUTE = 60f
    }
}
