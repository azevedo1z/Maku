package io.github.azevedo1z.maku.render

/** Filter passes, compiled once and shared by the viewfinder and photo pipelines. */
internal class LookPasses(shaders: ShaderLibrary, quad: FullScreenQuad) {

    val grade = GradePass(shaders, quad)
    val bloomExtract = BlurPass(shaders, "bloom_extract.frag", quad)
    val blur = BlurPass(shaders, "blur.frag", quad)
    val composite = CompositePass(shaders, quad)

    fun release() {
        grade.release()
        bloomExtract.release()
        blur.release()
        composite.release()
    }
}
