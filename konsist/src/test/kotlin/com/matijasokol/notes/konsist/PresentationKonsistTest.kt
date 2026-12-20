package com.matijasokol.notes.konsist

import com.lemonappdev.konsist.api.verify.assertFalse
import com.lemonappdev.konsist.api.verify.assertTrue
import io.kotest.matchers.collections.shouldBeEmpty
import org.junit.jupiter.api.Test

class PresentationKonsistTest {

    @Test
    fun `only DictionaryImpl resolves string resources`() {
        productionScope.files
            .filter { file -> STRING_RESOURCE_CALLS.any(file.text::contains) }
            .assertTrue { file -> file.path.normalizedPath().endsWith(DICTIONARY_IMPL_PATH) }
    }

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

    @Test
    fun `state and list UI models use ImmutableList for exposed collections`() {
        productionClasses()
            .filter { uiModelPackageNames.any(it::resideInPackage) }
            .filter { uiModelSuffixes.any(it.name::endsWith) }
            .flatMap { uiModel -> uiModel.properties(includeNested = false) }
            .filter { property -> property.text.contains(PLAIN_LIST_TYPE_DECLARATION) }
            .assertTrue { property -> property.text.contains(IMMUTABLE_LIST_TYPE_DECLARATION) }
    }

    @Test
    fun `view models expose StateFlow state`() {
        viewModelClasses()
            .flatMap { viewModel -> viewModel.properties(includeNested = false) }
            .filter { property -> property.name == "state" }
            .assertTrue { property -> property.text.contains(STATE_FLOW_TYPE_DECLARATION) }
    }

    @Test
    fun `view models expose Flow actions`() {
        viewModelClasses()
            .flatMap { viewModel -> viewModel.properties(includeNested = false) }
            .filter { property -> property.name == "actions" }
            .assertTrue { property -> property.text.contains(FLOW_TYPE_DECLARATION) }
    }

    @Test
    fun `view models and mappers do not resolve Android resources`() {
        (viewModelClasses() + mapperClasses())
            .assertFalse { clazz ->
                forbiddenResourceImports.any(clazz.containingFile::hasImportWithName)
            }
    }

    @Test
    fun `view models have onEvent as their only public function`() {
        screenViewModels()
            .assertTrue { viewModel ->
                viewModel.hasFunction(includeNested = false, includeLocal = false) { function ->
                    function.name == "onEvent" &&
                        function.hasPublicOrDefaultModifier &&
                        function.parameters.size == 1 &&
                        function.parameters.first().type.name.endsWith("Event")
                } &&
                    viewModel.countFunctions(includeNested = false, includeLocal = false) { function ->
                        function.hasPublicOrDefaultModifier && function.name != "onEvent"
                    } == 0
            }
    }
}

private val uiModelPackageNames = listOf(
    "com.matijasokol.notes.auth..",
    "com.matijasokol.notes.details..",
    "com.matijasokol.notes.list..",
    "com.matijasokol.notes.splash..",
)

private val uiModelSuffixes = listOf("State", "Item", "Ui")

private const val PLAIN_LIST_TYPE_DECLARATION = ": List<"
private const val IMMUTABLE_LIST_TYPE_DECLARATION = ": ImmutableList<"
private const val STATE_FLOW_TYPE_DECLARATION = ": StateFlow<"
private const val FLOW_TYPE_DECLARATION = ": Flow<"

private val forbiddenResourceImports = listOf(
    "android.content.Context",
    "android.content.res.Resources",
    "org.jetbrains.compose.resources.getString",
    "org.jetbrains.compose.resources.stringResource",
)

/** Compose Multiplatform calls that turn a resource into text, imported or fully qualified. */
private val STRING_RESOURCE_CALLS = listOf("stringResource(", "compose.resources.getString(", "getString(resource")
private const val DICTIONARY_IMPL_PATH = "/notes/ui/dictionary/DictionaryImpl.kt"
private const val THEME_PATH = "/shared/src/clientMain/kotlin/com/matijasokol/notes/ui/theme/"

/** `Color(0x...)`, also with a named argument or line breaks: `Color(color = 0x...)`. */
private val HEX_COLOR_REGEX = "\\bColor\\(\\s*(?:\\w+\\s*=\\s*)?0[xX]".toRegex()
