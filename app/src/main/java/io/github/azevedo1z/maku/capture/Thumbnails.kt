package io.github.azevedo1z.maku.capture

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import io.github.azevedo1z.maku.OutputFormat

internal object Thumbnails {

    /** A new thumbnail-sized copy; [source] stays owned by the caller (never the same instance). */
    fun scale(source: Bitmap): Bitmap {
        val size = OutputFormat.THUMBNAIL
        val scaled = Bitmap.createScaledBitmap(source, size.width, size.height, true)
        return if (scaled === source) source.copy(source.config ?: Bitmap.Config.ARGB_8888, false) else scaled
    }

    /** First frame of the video at thumbnail size; null if the file cannot be read. */
    fun fromVideo(context: Context, uri: Uri): Bitmap? {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(context, uri)
            retriever.getFrameAtTime(0)?.let { frame -> scale(frame).also { frame.recycle() } }
        } catch (error: RuntimeException) {
            // setDataSource throws a generic RuntimeException for unreadable files; the thumbnail is optional.
            null
        } finally {
            retriever.release()
        }
    }
}
