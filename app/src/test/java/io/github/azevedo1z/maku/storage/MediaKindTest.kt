package io.github.azevedo1z.maku.storage

import org.junit.Assert.assertEquals
import org.junit.Test

class MediaKindTest {

    @Test
    fun `relative path sits in the Maku album`() {
        assertEquals("Pictures/Maku", MediaKind.PHOTO.relativePath)
        assertEquals("Movies/Maku", MediaKind.VIDEO.relativePath)
    }
}
