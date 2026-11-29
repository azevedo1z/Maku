package io.github.azevedo1z.maku.storage

import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.TimeZone

class CaptureFileNamesTest {

    private val utc = TimeZone.getTimeZone("UTC")

    /** 2026-11-29 15:30:12.123 UTC */
    private val takenAt = 1_795_966_212_123L

    @Test
    fun `photo uses date, time with milliseconds and jpg`() {
        assertEquals("MAKU_20261129_153012_123.jpg", CaptureFileNames.create(MediaKind.PHOTO, takenAt, utc))
    }

    @Test
    fun `video uses mp4`() {
        assertEquals("MAKU_20261129_153012_123.mp4", CaptureFileNames.create(MediaKind.VIDEO, takenAt, utc))
    }

    @Test
    fun `respects the given time zone`() {
        val saoPaulo = TimeZone.getTimeZone("America/Sao_Paulo")

        assertEquals("MAKU_20261129_123012_123.jpg", CaptureFileNames.create(MediaKind.PHOTO, takenAt, saoPaulo))
    }

    @Test
    fun `relative path sits in the Maku album`() {
        assertEquals("Pictures/Maku", MediaKind.PHOTO.relativePath)
        assertEquals("Movies/Maku", MediaKind.VIDEO.relativePath)
    }
}
