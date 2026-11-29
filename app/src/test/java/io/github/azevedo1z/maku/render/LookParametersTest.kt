package io.github.azevedo1z.maku.render

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.util.Locale

class LookParametersTest {

    /** Unit tests run with the module directory as the working directory. */
    private val shaderDirectory = File("src/main/assets/shaders")

    @Test
    fun `defines every constant the shaders use but do not declare`() {
        val defines = LookParameters().toShaderDefines()

        val missing = constantsUsedByShaders().filterNot { defines.contains("#define $it ") }

        assertTrue("missing defines: $missing", missing.isEmpty())
    }

    @Test
    fun `numbers use a decimal point even in a comma locale`() {
        val original = Locale.getDefault()
        Locale.setDefault(Locale.forLanguageTag("pt-BR"))
        try {
            val defines = LookParameters(exposure = 1.5f).toShaderDefines()

            assertTrue(defines.contains("#define EXPOSURE 1.50000\n"))
            assertTrue(defines.contains("#define BASE_WIDTH 640.00000\n"))
        } finally {
            Locale.setDefault(original)
        }
    }

    @Test
    fun `tint becomes a vec3`() {
        val defines = LookParameters(shadowTint = Tint(-0.1f, 0f, 0.2f)).toShaderDefines()

        assertTrue(defines.contains("#define SHADOW_TINT vec3(-0.10000, 0.00000, 0.20000)\n"))
    }

    /** Upper-case identifiers in shader code, minus GL built-ins and constants the shaders declare. */
    private fun constantsUsedByShaders(): Set<String> {
        val sources = shaderDirectory.listFiles().orEmpty().map { file -> file.readText().replace(LINE_COMMENT, "") }
        check(sources.isNotEmpty()) { "No shaders found in ${shaderDirectory.absolutePath}" }
        val declared = sources.flatMap { source -> DECLARED_CONSTANT.findAll(source).map { it.groupValues[1] } }.toSet()
        val used = sources.flatMap { source -> CONSTANT.findAll(source).map { it.value } }.toSet()
        return used.filterNot { it.startsWith("GL_") || it in declared }.toSet()
    }

    private companion object {
        val LINE_COMMENT = Regex("//.*")
        val CONSTANT = Regex("""\b[A-Z][A-Z0-9_]{2,}\b""")
        val DECLARED_CONSTANT = Regex("""\bconst\s+\w+\s+([A-Z][A-Z0-9_]*)""")
    }
}
