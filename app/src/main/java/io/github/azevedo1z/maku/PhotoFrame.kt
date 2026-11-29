package io.github.azevedo1z.maku

import io.github.azevedo1z.maku.geometry.Resolution
import java.nio.ByteBuffer

/** Filtered photo pixels, RGBA 8 bits per channel, top row first. */
class PhotoFrame(val pixels: ByteBuffer, val resolution: Resolution)
