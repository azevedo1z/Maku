package io.github.azevedo1z.maku.geometry

/** Size in pixels. Free of Android types so it can be unit-tested on the JVM. */
data class Resolution(val width: Int, val height: Int) {

    val pixelCount: Long get() = width.toLong() * height

    val aspectRatio: Float get() = width.toFloat() / height

    fun transposed() = Resolution(height, width)

    fun hasSameAspectAs(other: Resolution) = width.toLong() * other.height == height.toLong() * other.width

    fun covers(other: Resolution) = width >= other.width && height >= other.height
}
