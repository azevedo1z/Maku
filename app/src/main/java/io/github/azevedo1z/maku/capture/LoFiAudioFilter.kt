package io.github.azevedo1z.maku.capture

import kotlin.math.roundToInt
import kotlin.random.Random

/** Camcorder-mic sound: cuts lows and highs and adds a faint hiss. Loud peaks saturate, never wrap. */
internal class LoFiAudioFilter(
    sampleRate: Int,
    lowCutHz: Float = 120f,
    highCutHz: Float = 8_000f,
    hissLevel: Float = 0.002f,
    private val random: Random = Random.Default,
) {
    private val highPass = Biquad.highPass(sampleRate, lowCutHz)
    private val lowPass = Biquad.lowPass(sampleRate, highCutHz)
    private val hissAmplitude = hissLevel * Short.MAX_VALUE

    /** Processes the first [count] 16-bit PCM samples in place. */
    fun process(samples: ShortArray, count: Int) {
        for (i in 0 until count) {
            val filtered = lowPass.process(highPass.process(samples[i].toFloat()))
            val hiss = (random.nextFloat() * 2f - 1f) * hissAmplitude
            samples[i] = (filtered + hiss).roundToInt().coerceIn(SHORT_RANGE).toShort()
        }
    }

    private companion object {
        val SHORT_RANGE = Short.MIN_VALUE.toInt()..Short.MAX_VALUE.toInt()
    }
}
