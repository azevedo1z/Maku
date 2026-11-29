package io.github.azevedo1z.maku.render

/**
 * Assembles shader source: the look #defines first, then the file with every `#include "name"`
 * line replaced by that file (GLSL ES 1.0 has no include). One level deep, which is all the
 * shaders use. Free of Android so it can be unit-tested.
 */
internal class ShaderSource(private val defines: String, private val read: (String) -> String) {

    fun assemble(name: String): String = defines + INCLUDE.replace(read(name)) { read(it.groupValues[1]) }

    private companion object {
        val INCLUDE = Regex("""^#include "([^"]+)"\s*$""", RegexOption.MULTILINE)
    }
}
