package io.github.azevedo1z.maku.storage

import android.content.Context
import android.media.MediaMuxer
import android.net.Uri
import android.os.Build
import java.io.OutputStream

/**
 * Gallery destination for one capture. Lifecycle: write (stream or muxer), then [publish] to show
 * it in the gallery or [discard] to delete it. Background threads only.
 */
interface MediaOutput {

    fun openOutputStream(): OutputStream

    fun createMuxer(): MediaMuxer

    /** Makes the file visible in the gallery. Returns its content Uri, or null if the system does not report one. */
    fun publish(): Uri?

    fun discard()

    companion object {
        fun create(context: Context, kind: MediaKind, takenAtMillis: Long): MediaOutput {
            val displayName = CaptureFileNames.create(kind, takenAtMillis)
            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ScopedMediaOutput(context.contentResolver, kind, displayName, takenAtMillis)
            } else {
                LegacyMediaOutput(context.applicationContext, kind, displayName)
            }
        }
    }
}
