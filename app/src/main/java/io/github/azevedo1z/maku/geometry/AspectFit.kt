package io.github.azevedo1z.maku.geometry

data class ViewportRect(val x: Int, val y: Int, val width: Int, val height: Int)

data class Scale(val x: Float, val y: Float)

object AspectFit {

    /** Largest rectangle with the aspect ratio of [content], centered inside [container] (letterbox). */
    fun fitInside(container: Resolution, content: Resolution): ViewportRect {
        val limitedByWidth = container.width.toLong() * content.height <= container.height.toLong() * content.width
        val width = if (limitedByWidth) container.width else container.height * content.width / content.height
        val height = if (limitedByWidth) container.width * content.height / content.width else container.height
        return ViewportRect((container.width - width) / 2, (container.height - height) / 2, width, height)
    }

    /**
     * Texture-coordinate scale that center-crops [source] to the aspect ratio of [target].
     * Values below 1 drop the edges on that axis.
     */
    fun centerCropScale(source: Resolution, target: Resolution): Scale {
        val ratio = target.aspectRatio / source.aspectRatio
        return if (ratio < 1f) Scale(ratio, 1f) else Scale(1f, 1f / ratio)
    }
}
