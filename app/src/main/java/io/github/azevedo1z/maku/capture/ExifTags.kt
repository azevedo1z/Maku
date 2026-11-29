package io.github.azevedo1z.maku.capture

import android.annotation.SuppressLint
import android.media.ExifInterface
import android.os.Build
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Photo metadata: date, device and orientation. No GPS, so the app needs no location permission. */
internal object ExifTags {

    /**
     * The framework ExifInterface's security bugs are in parsing third-party files; here it only
     * writes into a JPEG the app has just produced, so the AndroidX dependency is not worth it.
     */
    @SuppressLint("ExifInterface")
    fun write(jpeg: File, takenAtMillis: Long) {
        val timestamp = SimpleDateFormat("yyyy:MM:dd HH:mm:ss", Locale.US).format(Date(takenAtMillis))
        ExifInterface(jpeg.absolutePath).apply {
            setAttribute(ExifInterface.TAG_DATETIME, timestamp)
            setAttribute(ExifInterface.TAG_DATETIME_ORIGINAL, timestamp)
            setAttribute(ExifInterface.TAG_MAKE, Build.MANUFACTURER)
            setAttribute(ExifInterface.TAG_MODEL, Build.MODEL)
            setAttribute(ExifInterface.TAG_SOFTWARE, SOFTWARE)
            setAttribute(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL.toString())
            saveAttributes()
        }
    }

    private const val SOFTWARE = "Maku"
}
