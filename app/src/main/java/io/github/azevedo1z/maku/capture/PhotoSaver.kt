package io.github.azevedo1z.maku.capture

import android.content.Context
import android.graphics.Bitmap
import android.os.Handler
import android.os.Looper
import android.util.Log
import io.github.azevedo1z.maku.LOG_TAG
import io.github.azevedo1z.maku.OutputFormat
import io.github.azevedo1z.maku.PhotoFrame
import io.github.azevedo1z.maku.cleanupOnFailure
import io.github.azevedo1z.maku.storage.MediaKind
import io.github.azevedo1z.maku.storage.MediaOutput
import java.io.File
import java.io.FileOutputStream
import java.io.IOException

/**
 * Turns a filtered frame into a JPEG with EXIF and saves it to the gallery on [CaptureExecutor];
 * callbacks come back on the main thread. The JPEG goes through a temp file because the framework
 * ExifInterface only writes to files.
 */
class PhotoSaver(context: Context) {

    interface Listener {
        fun onPhotoSaved(capture: SavedCapture)
        fun onPhotoFailed()
    }

    private val context = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())

    fun save(frame: PhotoFrame, takenAtMillis: Long, listener: Listener) {
        CaptureExecutor.execute {
            val saved = try {
                saveBlocking(frame, takenAtMillis)
            } catch (error: Exception) {
                // Thread boundary: storage, MediaStore and EXIF throw a mix of checked and runtime errors.
                Log.w(LOG_TAG, "Could not save photo", error)
                null
            }
            mainHandler.post { if (saved != null) listener.onPhotoSaved(saved) else listener.onPhotoFailed() }
        }
    }

    private fun saveBlocking(frame: PhotoFrame, takenAtMillis: Long): SavedCapture {
        val size = frame.resolution
        val bitmap = Bitmap.createBitmap(size.width, size.height, Bitmap.Config.ARGB_8888)
        try {
            bitmap.copyPixelsFromBuffer(frame.pixels)
            val uri = writeJpeg(bitmap, takenAtMillis)
            return SavedCapture(uri, MediaKind.PHOTO, Thumbnails.scale(bitmap))
        } finally {
            bitmap.recycle()
        }
    }

    private fun writeJpeg(bitmap: Bitmap, takenAtMillis: Long) = withTempFile { temp ->
        val encoded = FileOutputStream(temp).use {
            bitmap.compress(Bitmap.CompressFormat.JPEG, OutputFormat.JPEG_QUALITY, it)
        }
        if (!encoded) throw IOException("JPEG encoding failed")
        ExifTags.write(temp, takenAtMillis)
        val output = MediaOutput.create(context, MediaKind.PHOTO, takenAtMillis)
        cleanupOnFailure(output::discard) {
            output.openOutputStream().use { destination -> temp.inputStream().use { it.copyTo(destination) } }
            output.publish()
        }
    }

    private inline fun <T> withTempFile(block: (File) -> T): T {
        val temp = File.createTempFile("maku", ".jpg", context.cacheDir)
        try {
            return block(temp)
        } finally {
            if (!temp.delete()) Log.w(LOG_TAG, "Could not delete temp file $temp")
        }
    }
}
