package io.github.azevedo1z.maku.render

import android.content.res.AssetManager

/** Compiles programs from the shaders in assets/shaders, assembled by [ShaderSource]. */
internal class ShaderLibrary(assets: AssetManager, defines: String) {

    private val source = ShaderSource(defines) { name ->
        assets.open("$DIRECTORY/$name").bufferedReader().use { it.readText() }
    }

    fun program(vertexName: String, fragmentName: String) =
        GlProgram(source.assemble(vertexName), source.assemble(fragmentName))

    private companion object {
        const val DIRECTORY = "shaders"
    }
}
