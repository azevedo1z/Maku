package io.github.azevedo1z.maku.capture

import android.media.MediaCodec
import android.media.MediaFormat
import android.os.Handler
import io.github.azevedo1z.maku.cleanupOnFailure

/** Creates a configured async encoder whose callbacks run on [handler]; releases it if setup fails. */
internal fun createEncoder(format: MediaFormat, callback: MediaCodec.Callback, handler: Handler): MediaCodec {
    val codec = MediaCodec.createEncoderByType(checkNotNull(format.getString(MediaFormat.KEY_MIME)))
    return cleanupOnFailure(codec::release) {
        codec.setCallback(callback, handler)
        codec.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
        codec
    }
}
