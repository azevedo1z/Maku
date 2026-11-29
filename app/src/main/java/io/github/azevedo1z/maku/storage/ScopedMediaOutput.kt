package io.github.azevedo1z.maku.storage

import android.annotation.TargetApi
import android.content.ContentResolver
import android.content.ContentValues
import android.media.MediaMuxer
import android.net.Uri
import android.os.Build
import android.os.ParcelFileDescriptor
import android.provider.MediaStore
import java.io.IOException
import java.io.OutputStream

/** Android 10+: a "pending" MediaStore entry, no storage permission needed. */
@TargetApi(Build.VERSION_CODES.Q)
internal class ScopedMediaOutput(
    private val resolver: ContentResolver,
    kind: MediaKind,
    displayName: String,
    takenAtMillis: Long,
) : MediaOutput {

    private val uri: Uri
    private var muxerDescriptor: ParcelFileDescriptor? = null

    init {
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, displayName)
            put(MediaStore.MediaColumns.MIME_TYPE, kind.mimeType)
            put(MediaStore.MediaColumns.RELATIVE_PATH, kind.relativePath)
            put(MediaStore.MediaColumns.DATE_TAKEN, takenAtMillis)
            put(MediaStore.MediaColumns.IS_PENDING, 1)
        }
        uri = resolver.insert(collectionFor(kind), values) ?: throw IOException("MediaStore refused $displayName")
    }

    override fun openOutputStream(): OutputStream =
        resolver.openOutputStream(uri) ?: throw IOException("No output stream for $uri")

    override fun createMuxer(): MediaMuxer {
        val descriptor = resolver.openFileDescriptor(uri, "rw") ?: throw IOException("No file descriptor for $uri")
        muxerDescriptor = descriptor
        return MediaMuxer(descriptor.fileDescriptor, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
    }

    override fun publish(): Uri {
        closeMuxerDescriptor()
        val values = ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) }
        resolver.update(uri, values, null, null)
        return uri
    }

    override fun discard() {
        closeMuxerDescriptor()
        resolver.delete(uri, null, null)
    }

    private fun closeMuxerDescriptor() {
        muxerDescriptor?.close()
        muxerDescriptor = null
    }

    private fun collectionFor(kind: MediaKind): Uri = when (kind) {
        MediaKind.PHOTO -> MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        MediaKind.VIDEO -> MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
    }
}
