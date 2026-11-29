package io.github.azevedo1z.maku.camera

data class FpsRange(val lower: Int, val upper: Int)

object FpsRangeSelector {

    /**
     * Range ending at [target] with the highest floor, ideally fixed ([target], [target]). A fixed
     * rate keeps the viewfinder from stuttering when auto exposure darkens the scene.
     */
    fun select(available: List<FpsRange>, target: Int): FpsRange? =
        available.filter { it.upper == target }.maxByOrNull { it.lower }
}
