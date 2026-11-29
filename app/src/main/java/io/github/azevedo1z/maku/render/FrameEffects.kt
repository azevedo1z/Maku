package io.github.azevedo1z.maku.render

import kotlin.random.Random

/** Random values for one frame (grain and glitch). Reused so nothing is allocated per frame. */
internal class FrameEffects {

    var seed = 0f
        private set
    var glitch = 0f
        private set
    var glitchSeed = 0f
        private set

    fun next(random: Random, glitchIntensity: Float) {
        seed = random.nextFloat()
        glitch = glitchIntensity
        if (glitchIntensity > 0f) glitchSeed = random.nextFloat()
    }
}
