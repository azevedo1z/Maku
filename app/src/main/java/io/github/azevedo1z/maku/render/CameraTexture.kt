package io.github.azevedo1z.maku.render

import android.graphics.SurfaceTexture
import android.opengl.GLES11Ext
import android.opengl.GLES20
import android.os.Handler

/** External (OES) texture that receives camera frames; reports each new frame on [handler]'s thread. */
internal class CameraTexture(handler: Handler, listener: SurfaceTexture.OnFrameAvailableListener) {

    val textureId: Int
    val surfaceTexture: SurfaceTexture

    init {
        val ids = IntArray(1)
        GLES20.glGenTextures(1, ids, 0)
        textureId = ids[0]
        GLES20.glBindTexture(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, textureId)
        setLinearClampParameters(GLES11Ext.GL_TEXTURE_EXTERNAL_OES)
        surfaceTexture = SurfaceTexture(textureId)
        surfaceTexture.setOnFrameAvailableListener(listener, handler)
    }

    /** Latches the newest camera frame into the texture and refreshes [transform] for it. */
    fun latchFrame(transform: TextureTransform) {
        surfaceTexture.updateTexImage()
        transform.update(surfaceTexture)
    }

    fun release() {
        surfaceTexture.setOnFrameAvailableListener(null)
        surfaceTexture.release()
        GLES20.glDeleteTextures(1, intArrayOf(textureId), 0)
    }
}
