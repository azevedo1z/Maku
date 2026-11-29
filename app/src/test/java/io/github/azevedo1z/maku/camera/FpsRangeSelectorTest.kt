package io.github.azevedo1z.maku.camera

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FpsRangeSelectorTest {

    private val target = 30

    @Test
    fun `prefers a fixed 30 fps range`() {
        val chosen = FpsRangeSelector.select(listOf(FpsRange(15, 30), FpsRange(30, 30), FpsRange(24, 24)), target)

        assertEquals(FpsRange(30, 30), chosen)
    }

    @Test
    fun `without a fixed range picks the range ending at 30 with the highest floor`() {
        val chosen = FpsRangeSelector.select(listOf(FpsRange(7, 30), FpsRange(15, 30), FpsRange(15, 15)), target)

        assertEquals(FpsRange(15, 30), chosen)
    }

    @Test
    fun `camera without fps ranges gets none`() {
        assertNull(FpsRangeSelector.select(emptyList(), target))
    }

    @Test
    fun `no range ends at 30`() {
        assertNull(FpsRangeSelector.select(listOf(FpsRange(15, 15), FpsRange(24, 24)), target))
    }
}
