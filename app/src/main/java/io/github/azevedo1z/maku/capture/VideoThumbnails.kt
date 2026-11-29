package io.github.azevedo1z.maku.capture

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import io.github.azevedo1z.maku.OutputFormat

internal object VideoThumbnails {

    /** First frame of the video at thumbnail size; null if the file cannot be read. */
    fun firstFrame(context: Context, uri: Uri): Bitmap? {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(context, uri)
            retriever.getFrameAtTime(0)?.let { frame ->
                Bitmap.createScaledBitmap(frame, OutputFormat.THUMBNAIL.width, OutputFormat.THUMBNAIL.height, true)
                    .also { if (it !== frame) frame.recycle() }
            }
        } catch (error: RuntimeException) {
            // setDataSource throws a generic RuntimeException for unreadable files; the thumbnail is optional.
            null
        } finally {
            retriever.release()
        }
    }
}
