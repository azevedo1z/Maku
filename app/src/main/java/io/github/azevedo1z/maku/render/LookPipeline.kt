package io.github.azevedo1z.maku.render

import io.github.azevedo1z.maku.geometry.Resolution

/** Row order of [LookPipeline.output] in memory. */
internal enum class RowOrder(val flipY: Float) {
    /** OpenGL's native order; right for textures sampled on the GPU. */
    BOTTOM_FIRST(1f),

    /** Top row first, so glReadPixels hands back an image ready for a Bitmap. */
    TOP_FIRST(-1f),
}

/** Filter passes 1 to 6 at a fixed resolution; [output] holds the final frame. */
internal class LookPipeline(
    resolution: Resolution,
    private val rowOrder: RowOrder,
    private val passes: LookPasses,
) {
    private val graded = OffscreenTarget(resolution)
    private val bloomSize = Resolution(resolution.width / BLOOM_DOWNSCALE, resolution.height / BLOOM_DOWNSCALE)
    private val bloomA = OffscreenTarget(bloomSize)
    private val bloomB = OffscreenTarget(bloomSize)
    private val texelX = 1f / bloomSize.width
    private val texelY = 1f / bloomSize.height
    val output = OffscreenTarget(resolution)

    fun render(cameraTexture: Int, texMatrix: FloatArray, effects: FrameEffects) {
        passes.grade.draw(cameraTexture, texMatrix, graded)
        // Two blur rounds (the second at double step) give the wide halo of the reference frames.
        passes.bloomExtract.draw(graded.texture, texelX, 0f, bloomA)
        passes.blur.draw(bloomA.texture, 0f, texelY, bloomB)
        passes.blur.draw(bloomB.texture, 2f * texelX, 0f, bloomA)
        passes.blur.draw(bloomA.texture, 0f, 2f * texelY, bloomB)
        passes.composite.draw(graded.texture, bloomB.texture, effects, rowOrder.flipY, output)
    }

    fun release() {
        graded.release()
        bloomA.release()
        bloomB.release()
        output.release()
    }

    private companion object {
        const val BLOOM_DOWNSCALE = 4
    }
}
