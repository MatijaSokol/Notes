package com.matijasokol.notes.konsist

import com.lemonappdev.konsist.api.verify.assertFalse
import com.lemonappdev.konsist.api.verify.assertTrue
import org.junit.jupiter.api.Test

class DataKonsistTest {

    @Test
    fun `data implementations implement matching contracts`() {
        dataClasses()
            .filter { it.name.endsWith(IMPL_SUFFIX) }
            .assertTrue { implementation ->
                implementation.hasParent { parent -> parent.name == implementation.name.removeSuffix(IMPL_SUFFIX) }
            }
    }

    @Test
    fun `data classes do not import UI packages`() {
        dataFiles()
            .assertFalse { file ->
                file.imports.any { import ->
                    forbiddenDataImports.any { forbiddenImport ->
                        import.name.startsWith("$forbiddenImport.")
                    }
                }
            }
    }

    @Test
    fun `DTOs use Dto suffix and Serializable annotation`() {
        dataClasses()
            .filter { it.resideInPackage(DTO_PACKAGE) }
            .assertTrue { dto ->
                dto.name.endsWith("Dto") && dto.hasAnnotationWithName("Serializable")
            }
    }
}

private val forbiddenDataImports = listOf(
    "com.matijasokol.notes.ui",
    "com.matijasokol.notes.auth",
    "com.matijasokol.notes.details",
    "com.matijasokol.notes.list",
    "com.matijasokol.notes.navigation",
    "com.matijasokol.notes.splash",
)

private const val IMPL_SUFFIX = "Impl"
private const val DTO_PACKAGE = "com.matijasokol.notes.data.api.models.."
