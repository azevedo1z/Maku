package io.github.azevedo1z.maku.render

import io.github.azevedo1z.maku.OutputFormat
import java.util.Locale

/** Additive RGB color used for the shadow and highlight tints. */
data class Tint(val red: Float, val green: Float, val blue: Float)

/**
 * Every tunable number of the look, calibrated against the reference frames. Shader values become
 * #defines at compile time: tuning the look never touches the pipeline and costs nothing per frame.
 */
data class LookParameters(
    val exposure: Float = 1.10f,
    val blackLift: Float = 0.07f,
    val contrast: Float = 0.88f,
    val shadowTint: Tint = Tint(-0.03f, 0.02f, 0.07f),
    val highlightTint: Tint = Tint(0.05f, 0.03f, -0.04f),
    val saturation: Float = 0.88f,
    val blueBoost: Float = 0.6f,
    val chromaBleedPixels: Float = 2.5f,
    val bloomThreshold: Float = 0.68f,
    val bloomIntensity: Float = 0.55f,
    val grainStrength: Float = 0.045f,
    val scanlineStrength: Float = 0.035f,
    val vignetteStrength: Float = 0.22f,
    val glitchBands: Float = 24f,
    val glitchTearChance: Float = 0.35f,
    val glitchShift: Float = 0.03f,
    val glitchSplit: Float = 0.006f,
    val surroundGray: Float = 0.10f,
    val surroundNoise: Float = 0.025f,
    val surroundGrainPixels: Float = 2f,
    val cornerRadius: Float = 0.025f,
    val edgeWidth: Float = 0.006f,
    val glitchesPerMinute: Float = 3f,
    val glitchMaxFrames: Int = 3,
    val glitchMinIntensity: Float = 0.4f,
) {

    fun toShaderDefines(): String = buildString {
        define("BASE_WIDTH", OutputFormat.VIDEO.width.toFloat())
        define("BASE_HEIGHT", OutputFormat.VIDEO.height.toFloat())
        define("EXPOSURE", exposure)
        define("BLACK_LIFT", blackLift)
        define("CONTRAST", contrast)
        define("SHADOW_TINT", shadowTint)
        define("HIGHLIGHT_TINT", highlightTint)
        define("SATURATION", saturation)
        define("BLUE_BOOST", blueBoost)
        define("CHROMA_BLEED_PX", chromaBleedPixels)
        define("BLOOM_THRESHOLD", bloomThreshold)
        define("BLOOM_INTENSITY", bloomIntensity)
        define("GRAIN_STRENGTH", grainStrength)
        define("SCANLINE_STRENGTH", scanlineStrength)
        define("VIGNETTE_STRENGTH", vignetteStrength)
        define("GLITCH_BANDS", glitchBands)
        define("GLITCH_TEAR_CHANCE", glitchTearChance)
        define("GLITCH_SHIFT", glitchShift)
        define("GLITCH_SPLIT", glitchSplit)
        define("SURROUND_GRAY", surroundGray)
        define("SURROUND_NOISE", surroundNoise)
        define("SURROUND_GRAIN_PX", surroundGrainPixels)
        define("CORNER_RADIUS", cornerRadius)
        define("EDGE_WIDTH", edgeWidth)
    }

    private fun StringBuilder.define(name: String, value: Float) {
        append("#define ").append(name).append(' ').append(glslFloat(value)).append('\n')
    }

    private fun StringBuilder.define(name: String, tint: Tint) {
        append("#define ").append(name)
            .append(" vec3(").append(glslFloat(tint.red)).append(", ")
            .append(glslFloat(tint.green)).append(", ")
            .append(glslFloat(tint.blue)).append(")\n")
    }

    /** Always with a decimal point: GLSL ES 1.0 does not convert int to float. */
    private fun glslFloat(value: Float) = String.format(Locale.US, "%.5f", value)
}
