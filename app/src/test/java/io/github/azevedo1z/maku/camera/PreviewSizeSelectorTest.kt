package io.github.azevedo1z.maku.camera

import io.github.azevedo1z.maku.geometry.Resolution
import org.junit.Assert.assertEquals
import org.junit.Test

class PreviewSizeSelectorTest {

    private val minimum = Resolution(1280, 960)
    private val aspect = Resolution(4, 3)

    private fun select(vararg sizes: Resolution) = PreviewSizeSelector.select(sizes.toList(), minimum, aspect)

    @Test
    fun `picks the smallest 4x3 size that covers the minimum`() {
        val chosen = select(Resolution(1920, 1080), Resolution(1440, 1080), Resolution(1280, 960), Resolution(640, 480))

        assertEquals(Resolution(1280, 960), chosen)
    }

    @Test
    fun `without a large enough 4x3 size picks the smallest that covers the minimum`() {
        val chosen = select(Resolution(2560, 1440), Resolution(1920, 1080), Resolution(640, 480))

        assertEquals(Resolution(1920, 1080), chosen)
    }

    @Test
    fun `when nothing covers the minimum picks the largest`() {
        val chosen = select(Resolution(800, 600), Resolution(640, 480))

        assertEquals(Resolution(800, 600), chosen)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `empty list is an error`() {
        select()
    }
}
