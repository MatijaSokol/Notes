package com.matijasokol.notes.konsist

import com.lemonappdev.konsist.api.verify.assertFalse
import io.kotest.matchers.collections.shouldBeEmpty
import org.junit.jupiter.api.Test

class PresentationKonsistTest {

    @Test
    fun `hex color literals are declared only in the theme`() {
        // Production code only, including @Preview functions; tests may use hard-coded colors.
        productionScope.files
            .filterNot { file -> file.path.normalizedPath().contains(THEME_PATH) }
            .assertFalse(
                additionalMessage = "Color(0x...) is allowed only in shared's ui/theme package. " +
                    "Use a MaterialTheme.colorScheme role, or add the color to the theme.",
            ) { file -> file.text.contains(HEX_COLOR_REGEX) }
    }

    @Test
    fun `hex color regex matches only hex color literals`() {
        listOf(
            "Color(0xFF000000)",
            "Color(color = 0xFF000000)",
            "Color(\n    0XFF000000,\n)",
        ).filterNot { code -> code.contains(HEX_COLOR_REGEX) }.shouldBeEmpty()

        listOf(
            "Color.Red",
            "Color.Transparent",
            "MaterialTheme.colorScheme.primary",
        ).filter { code -> code.contains(HEX_COLOR_REGEX) }.shouldBeEmpty()
    }
}

private const val THEME_PATH = "/shared/src/clientMain/kotlin/com/matijasokol/notes/ui/theme/"

/** `Color(0x...)`, also with a named argument or line breaks: `Color(color = 0x...)`. */
private val HEX_COLOR_REGEX = "\\bColor\\(\\s*(?:\\w+\\s*=\\s*)?0[xX]".toRegex()
