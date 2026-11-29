package io.github.azevedo1z.maku.geometry

import org.junit.Assert.assertEquals
import org.junit.Test

class AspectFitTest {

    private val fourByThree = Resolution(4, 3)

    @Test
    fun `wide screen centers the 4x3 image with side bars`() {
        val viewport = AspectFit.fitInside(Resolution(1520, 720), fourByThree)

        assertEquals(ViewportRect(x = 280, y = 0, width = 960, height = 720), viewport)
    }

    @Test
    fun `screen taller than 4x3 centers the image with top and bottom bars`() {
        val viewport = AspectFit.fitInside(Resolution(800, 800), fourByThree)

        assertEquals(ViewportRect(x = 0, y = 100, width = 800, height = 600), viewport)
    }

    @Test
    fun `exact 4x3 screen is filled`() {
        val viewport = AspectFit.fitInside(Resolution(1280, 960), fourByThree)

        assertEquals(ViewportRect(0, 0, 1280, 960), viewport)
    }

    @Test
    fun `square screen keeps whole pixels and centers vertically`() {
        val viewport = AspectFit.fitInside(Resolution(1000, 1000), fourByThree)

        assertEquals(ViewportRect(x = 0, y = 125, width = 1000, height = 750), viewport)
    }

    @Test
    fun `odd leftover width rounds the left bar down`() {
        val viewport = AspectFit.fitInside(Resolution(1001, 720), fourByThree)

        assertEquals(ViewportRect(x = 20, y = 0, width = 960, height = 720), viewport)
    }

    @Test
    fun `16x9 source is cropped on the sides to become 4x3`() {
        val scale = AspectFit.centerCropScale(Resolution(1920, 1080), fourByThree)

        assertEquals(0.75f, scale.x, DELTA)
        assertEquals(1f, scale.y, DELTA)
    }

    @Test
    fun `portrait source is cropped top and bottom to become 4x3`() {
        val scale = AspectFit.centerCropScale(Resolution(960, 1280), fourByThree)

        assertEquals(1f, scale.x, DELTA)
        assertEquals(0.5625f, scale.y, DELTA)
    }

    @Test
    fun `4x3 source is not cropped`() {
        val scale = AspectFit.centerCropScale(Resolution(1280, 960), fourByThree)

        assertEquals(Scale(1f, 1f), scale)
    }

    private companion object {
        const val DELTA = 0.0001f
    }
}
