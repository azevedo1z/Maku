package io.github.azevedo1z.maku.camera

import io.github.azevedo1z.maku.geometry.Resolution

/** What the app needs to know about the back camera, read once from its Camera2 characteristics. */
class CameraSpec(
    val id: String,
    val sensorOrientation: Int,
    val previewSizes: List<Resolution>,
    val fpsRanges: List<FpsRange>,
    val hasFlash: Boolean,
    val supportsContinuousVideoFocus: Boolean,
)
