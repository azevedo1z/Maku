package io.github.azevedo1z.maku.capture

/** Called on the encoder's thread. */
internal interface EncoderListener {
    fun onEncoderFinished()
    fun onEncoderFailed()
}
