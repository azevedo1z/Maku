package io.github.azevedo1z.maku.render

import org.junit.Assert.assertEquals
import org.junit.Test

class ShaderSourceTest {

    private val files = mapOf(
        "main.frag" to "precision mediump float;\n#include \"common.glsl\"\nvoid main() {}\n",
        "plain.vert" to "void main() {}\n",
        "common.glsl" to "const float ONE = 1.0;\n",
    )

    private val source = ShaderSource(defines = "#define X 1.00000\n") { name -> files.getValue(name) }

    @Test
    fun `prepends the defines`() {
        assertEquals("#define X 1.00000\nvoid main() {}\n", source.assemble("plain.vert"))
    }

    @Test
    fun `replaces an include line with the included file`() {
        val expected = "#define X 1.00000\nprecision mediump float;\nconst float ONE = 1.0;\n\nvoid main() {}\n"

        assertEquals(expected, source.assemble("main.frag"))
    }

    @Test
    fun `include in a comment is left alone`() {
        val commented = ShaderSource(defines = "") { "// see #include \"common.glsl\"\n" }

        assertEquals("// see #include \"common.glsl\"\n", commented.assemble("any.frag"))
    }
}
