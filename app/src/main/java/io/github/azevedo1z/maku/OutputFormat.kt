package io.github.azevedo1z.maku

import io.github.azevedo1z.maku.geometry.Resolution

/** Fixed capture formats shared by the camera, the filter and the encoders. */
object OutputFormat {
    val ASPECT = Resolution(4, 3)
    val VIDEO = Resolution(640, 480)
    val PHOTO = Resolution(1280, 960)
    const val FRAME_RATE = 30

    const val JPEG_QUALITY = 90
    const val VIDEO_BIT_RATE = 2_500_000
    const val KEY_FRAME_INTERVAL_SECONDS = 1

    /** 44.1 kHz is the only sample rate Android guarantees on every device. */
    const val AUDIO_SAMPLE_RATE = 44_100
    const val AUDIO_BIT_RATE = 96_000

    val THUMBNAIL = Resolution(160, 120)
}
