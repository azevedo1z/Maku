package io.github.azevedo1z.maku.storage

import android.content.Context
import android.media.MediaMuxer
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.ConditionVariable
import android.os.Environment
import android.util.Log
import io.github.azevedo1z.maku.LOG_TAG
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.io.OutputStream

/** Android 7 to 9: a file straight in the public folder (needs WRITE_EXTERNAL_STORAGE) plus a media scan. */
internal class LegacyMediaOutput(
    private val context: Context,
    private val kind: MediaKind,
    displayName: String,
) : MediaOutput {

    private val file: File

    init {
        @Suppress("DEPRECATION") // replaced by MediaStore only from API 29, where this class is not used
        val publicDirectory = Environment.getExternalStoragePublicDirectory(kind.directory)
        val album = File(publicDirectory, MediaKind.ALBUM)
        if (!album.isDirectory && !album.mkdirs()) throw IOException("Could not create $album")
        file = File(album, displayName)
    }

    override fun openOutputStream(): OutputStream = FileOutputStream(file)

    override fun createMuxer() = MediaMuxer(file.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)

    override fun publish(): Uri? {
        var scanned: Uri? = null
        val done = ConditionVariable()
        MediaScannerConnection.scanFile(context, arrayOf(file.absolutePath), arrayOf(kind.mimeType)) { _, uri ->
            scanned = uri
            done.open()
        }
        done.block(SCAN_TIMEOUT_MILLIS)
        return scanned
    }

    override fun discard() {
        if (file.exists() && !file.delete()) Log.w(LOG_TAG, "Could not delete $file")
    }

    private companion object {
        const val SCAN_TIMEOUT_MILLIS = 5_000L
    }
}
