package com.matijasokol.notes.konsist

import com.lemonappdev.konsist.api.verify.assertFalse
import org.junit.jupiter.api.Test

class GeneralKonsistTest {

    @Test
    fun `no property should have 'm' prefix`() {
        projectScope
            .properties(includeNested = true)
            .assertFalse { property -> property.name.matches(HUNGARIAN_FIELD_REGEX) }
    }

    @Test
    fun `kotlinx Dispatchers are imported only in AppDispatchers`() {
        productionScope
            .files
            .filterNot { file -> file.path.normalizedPath().endsWith(DISPATCHERS_ALLOWED_FILE) }
            .assertFalse(
                additionalMessage = "kotlinx.coroutines.Dispatchers is not used directly; " +
                    "shared's commonMain AppDispatchers provides main, io and default to the clients and the " +
                    "server. Inject AppDispatchers instead.",
            ) { file ->
                file.imports.any { import ->
                    import.name == DISPATCHERS_IMPORT || import.name.startsWith("$DISPATCHERS_IMPORT.")
                }
            }
    }

    @Test
    fun `no empty files allowed`() {
        projectScope
            .files
            .assertFalse { file -> file.text.isBlank() }
    }
}

private val HUNGARIAN_FIELD_REGEX = "^m[A-Z].*".toRegex()
private const val DISPATCHERS_IMPORT = "kotlinx.coroutines.Dispatchers"
private const val DISPATCHERS_ALLOWED_FILE = "/shared/src/commonMain/kotlin/com/matijasokol/notes/AppDispatchers.kt"
