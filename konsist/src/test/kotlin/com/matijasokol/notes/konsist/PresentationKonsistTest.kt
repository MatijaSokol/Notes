package com.matijasokol.notes.konsist

import com.lemonappdev.konsist.api.declaration.KoClassDeclaration
import com.lemonappdev.konsist.api.declaration.KoFunctionDeclaration
import com.lemonappdev.konsist.api.verify.assertFalse
import com.lemonappdev.konsist.api.verify.assertTrue
import io.kotest.matchers.collections.shouldBeEmpty
import org.junit.jupiter.api.Test

class PresentationKonsistTest {

    @Test
    fun `hex color literals are declared only in ui theme`() {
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

    @Test
    fun `state and list UI models use ImmutableList for exposed collections`() {
        val featurePackages = featurePackages()

        productionScope
            .classesAndInterfaces(includeNested = true)
            .filter { uiModel -> uiModel.resideInAnyOf(featurePackages) }
            .filter { uiModel -> uiModelSuffixes.any(uiModel.name::endsWith) }
            // Nested properties are those of a sealed state's variants.
            .flatMap { uiModel -> uiModel.properties(includeNested = true) }
            .distinct()
            .assertFalse { property -> property.text.contains(PLAIN_LIST_TYPE_REGEX) }
    }

    @Test
    fun `view models expose StateFlow state`() {
        screenViewModelClasses()
            .assertTrue { viewModel -> viewModel.exposes(property = "state", type = "StateFlow") }
    }

    @Test
    fun `view models expose Flow actions`() {
        screenViewModelClasses()
            .assertTrue { viewModel -> viewModel.exposes(property = "actions", type = "Flow") }
    }

    @Test
    fun `view models and mappers do not resolve Android or Compose resources`() {
        (viewModelClasses() + mapperClasses())
            .assertFalse { clazz ->
                clazz.containingFile.imports.any { import -> import.isFromAnyOf(forbiddenResourceImports) }
            }
    }

    @Test
    fun `view models have onEvent event as only public event entry point`() {
        screenViewModelClasses()
            .assertTrue { viewModel ->
                viewModel.hasFunction(includeNested = false, includeLocal = false) { function ->
                    function.name == "onEvent" &&
                        function.hasPublicOrDefaultModifier &&
                        function.parameters.size == 1 &&
                        function.parameters.first().type.name.endsWith("Event")
                } &&
                    viewModel.countFunctions(includeNested = false, includeLocal = false) { function ->
                        function.hasPublicOrDefaultModifier &&
                            function.name != "onEvent" &&
                            !function.isProtectedOnClearedOverride()
                    } == 0
            }
    }
}

/** True when the class has a public [property] with a declared `[type]<...>` type. */
private fun KoClassDeclaration.exposes(property: String, type: String): Boolean =
    hasProperty(includeNested = false) {
        it.name == property && it.hasPublicOrDefaultModifier && it.type?.text.orEmpty().startsWith("$type<")
    }

/** `override fun onCleared()` has no visibility modifier, but it stays `protected`, as `ViewModel` declares it. */
private fun KoFunctionDeclaration.isProtectedOnClearedOverride(): Boolean =
    name == "onCleared" && hasOverrideModifier && !hasPublicModifier

private val uiModelSuffixes = listOf("State", "Item", "Ui")

/** `List<...>` and `MutableList<...>` property types, but not `ImmutableList<...>` or `PersistentList<...>`. */
private val PLAIN_LIST_TYPE_REGEX = ":\\s*(?:Mutable)?List<".toRegex()

private val forbiddenResourceImports = listOf(
    "android",
    "androidx.compose.ui.res",
    "org.jetbrains.compose.resources",
)

private const val THEME_PATH = "/shared/src/clientMain/kotlin/com/matijasokol/notes/ui/theme/"

/** `Color(0x...)`, also with a named argument or line breaks: `Color(color = 0x...)`. */
private val HEX_COLOR_REGEX = "\\bColor\\(\\s*(?:\\w+\\s*=\\s*)?0[xX]".toRegex()
