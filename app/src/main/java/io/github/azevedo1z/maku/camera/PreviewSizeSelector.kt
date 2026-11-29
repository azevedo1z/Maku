package io.github.azevedo1z.maku.camera

import io.github.azevedo1z.maku.geometry.Resolution

object PreviewSizeSelector {

    /**
     * Smallest size with the wanted aspect ratio that covers [minimum]. Without one, the smallest
     * size that covers [minimum] (the center crop fixes the aspect). Without either, the largest size.
     */
    fun select(available: List<Resolution>, minimum: Resolution, aspect: Resolution): Resolution {
        require(available.isNotEmpty()) { "The camera reported no preview sizes" }
        val largeEnough = available.filter { it.covers(minimum) }
        return largeEnough.filter { it.hasSameAspectAs(aspect) }.minByOrNull { it.pixelCount }
            ?: largeEnough.minByOrNull { it.pixelCount }
            ?: available.maxBy { it.pixelCount }
    }
}
