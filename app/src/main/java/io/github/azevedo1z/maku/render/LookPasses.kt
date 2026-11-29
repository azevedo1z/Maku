package io.github.azevedo1z.maku.render

/** Filter programs, compiled once and shared by the viewfinder and photo pipelines. */
internal class LookPasses(shaders: ShaderLibrary, quad: FullScreenQuad) {

    private val gradeProgram = shaders.program("grade.vert", "grade.frag")
    private val extractProgram = shaders.program("blur.vert", "bloom_extract.frag")
    private val blurProgram = shaders.program("blur.vert", "blur.frag")
    private val compositeProgram = shaders.program("quad.vert", "composite.frag")

    val grade = GradePass(gradeProgram, quad)
    val bloomExtract = BlurPass(extractProgram, quad)
    val blur = BlurPass(blurProgram, quad)
    val composite = CompositePass(compositeProgram, quad)

    fun release() {
        gradeProgram.release()
        extractProgram.release()
        blurProgram.release()
        compositeProgram.release()
    }
}
