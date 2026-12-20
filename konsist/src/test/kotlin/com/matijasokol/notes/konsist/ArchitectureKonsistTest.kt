package com.matijasokol.notes.konsist

import com.lemonappdev.konsist.api.verify.assertFalse
import org.junit.jupiter.api.Test

class ArchitectureKonsistTest {

    @Test
    fun `domain does not depend on data or UI packages`() {
        productionScope
            .files
            .filter { file -> file.packagee?.name.orEmpty().startsWith(DOMAIN_PACKAGE) }
            .assertFalse(
                additionalMessage = "Domain code must not import data or UI packages. Define the contract in " +
                    "domain and implement it in data.",
            ) { file ->
                val allowedImports = knownDomainViolations.entries
                    .firstOrNull { (fileSuffix, _) -> file.path.normalizedPath().endsWith(fileSuffix) }
                    ?.value
                    .orEmpty()

                file.imports
                    .filterNot { import -> import.name in allowedImports }
                    .any { import -> forbiddenDomainImports.any { import.name.startsWith("$it.") } }
            }
    }

    @Test
    fun `kotlinx Dispatchers are used only where dispatchers are provided`() {
        productionScope
            .files
            .filterNot { file -> dispatchersAllowedFiles.any(file.path.normalizedPath()::endsWith) }
            .assertFalse(
                additionalMessage = "Don't use kotlinx.coroutines.Dispatchers directly; inject AppDispatchers " +
                    "(shared commonMain) and use its main, io or default dispatcher.",
            ) { file ->
                file.imports.any { import ->
                    import.name == DISPATCHERS_IMPORT || import.name.startsWith("$DISPATCHERS_IMPORT.")
                }
            }
    }
}

private const val DOMAIN_PACKAGE = "com.matijasokol.notes.domain"

private val forbiddenDomainImports = listOf(
    // data layer, including the SQLDelight-generated client database
    "com.matijasokol.notes.data",
    "com.matijasokol.notes.client",
    // UI: shared components and the feature screens
    "com.matijasokol.notes.ui",
    "com.matijasokol.notes.auth",
    "com.matijasokol.notes.details",
    "com.matijasokol.notes.list",
    "com.matijasokol.notes.navigation",
    "com.matijasokol.notes.splash",
)

/**
 * Domain files that already depended on data types when this rule was added, with the imports they may keep. Move
 * these mappings and DTOs out of domain instead of adding entries.
 */
private val knownDomainViolations = mapOf(
    "/domain/notes/model/Note.kt" to setOf(
        "com.matijasokol.notes.client.NoteEntity",
        "com.matijasokol.notes.data.api.models.NoteDto",
    ),
    "/domain/user/UserRepository.kt" to setOf("com.matijasokol.notes.data.api.models.UserDto"),
    "/domain/user/RegisterUser.kt" to setOf("com.matijasokol.notes.data.api.models.UserDto"),
)

private const val DISPATCHERS_IMPORT = "kotlinx.coroutines.Dispatchers"

private val dispatchersAllowedFiles = listOf(
    // Provides the dispatchers of the clients and the server.
    "/shared/src/commonMain/kotlin/com/matijasokol/notes/AppDispatchers.kt",
)
