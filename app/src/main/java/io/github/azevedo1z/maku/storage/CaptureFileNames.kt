package io.github.azevedo1z.maku.storage

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

object CaptureFileNames {

    /** E.g. MAKU_20261129_153012_123.jpg. The milliseconds avoid collisions between rapid shots. */
    fun create(kind: MediaKind, epochMillis: Long, timeZone: TimeZone = TimeZone.getDefault()): String {
        val format = SimpleDateFormat("yyyyMMdd_HHmmss_SSS", Locale.US).apply { this.timeZone = timeZone }
        return "MAKU_${format.format(Date(epochMillis))}.${kind.extension}"
    }
}
