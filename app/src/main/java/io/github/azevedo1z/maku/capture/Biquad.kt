package io.github.azevedo1z.maku.capture

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Biquad filter (R. Bristow-Johnson's "Audio EQ Cookbook" formulas), transposed direct form II. */
internal class Biquad private constructor(
    private val b0: Float,
    private val b1: Float,
    private val b2: Float,
    private val a1: Float,
    private val a2: Float,
) {
    private var z1 = 0f
    private var z2 = 0f

    fun process(input: Float): Float {
        val output = b0 * input + z1
        z1 = b1 * input - a1 * output + z2
        z2 = b2 * input - a2 * output
        return output
    }

    companion object {
        private const val BUTTERWORTH_Q = 0.70710677f

        fun lowPass(sampleRate: Int, cutoffHz: Float): Biquad {
            val c = Coefficients(sampleRate, cutoffHz)
            val side = (1f - c.cosOmega) / 2f
            return c.normalized(side, 1f - c.cosOmega, side)
        }

        fun highPass(sampleRate: Int, cutoffHz: Float): Biquad {
            val c = Coefficients(sampleRate, cutoffHz)
            val side = (1f + c.cosOmega) / 2f
            return c.normalized(side, -(1f + c.cosOmega), side)
        }
    }

    private class Coefficients(sampleRate: Int, cutoffHz: Float) {
        private val omega = 2.0 * PI * cutoffHz / sampleRate
        val cosOmega = cos(omega).toFloat()
        private val alpha = (sin(omega) / (2.0 * BUTTERWORTH_Q)).toFloat()

        fun normalized(b0: Float, b1: Float, b2: Float): Biquad {
            val a0 = 1f + alpha
            return Biquad(b0 / a0, b1 / a0, b2 / a0, -2f * cosOmega / a0, (1f - alpha) / a0)
        }
    }
}
