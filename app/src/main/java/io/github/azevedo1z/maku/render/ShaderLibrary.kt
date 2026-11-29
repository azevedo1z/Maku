package io.github.azevedo1z.maku.render

import android.content.res.AssetManager

/**
 * Loads shaders from assets/shaders, prepends the look #defines and expands `#include "file"`
 * lines (GLSL ES 1.0 has no include, so shared code is spliced in before compiling).
 */
internal class ShaderLibrary(private val assets: AssetManager, private val defines: String) {

    fun program(vertexName: String, fragmentName: String) = GlProgram(load(vertexName), load(fragmentName))

    private fun load(name: String): String = defines + INCLUDE.replace(read(name)) { read(it.groupValues[1]) }

    private fun read(name: String): String =
        assets.open("$DIRECTORY/$name").bufferedReader().use { it.readText() }

    private companion object {
        const val DIRECTORY = "shaders"
        val INCLUDE = Regex("""^#include "([^"]+)"\s*$""", RegexOption.MULTILINE)
    }
}
