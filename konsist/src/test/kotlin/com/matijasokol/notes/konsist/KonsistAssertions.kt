package com.matijasokol.notes.konsist

import com.lemonappdev.konsist.api.declaration.KoClassDeclaration
import com.lemonappdev.konsist.api.declaration.KoImportDeclaration
import com.lemonappdev.konsist.api.declaration.KoParameterDeclaration
import com.lemonappdev.konsist.api.provider.KoResideInPackageProvider

/** True when the class declares a public `operator fun invoke`. */
internal fun KoClassDeclaration.hasInvokeOperator(): Boolean =
    hasFunction(includeNested = false, includeLocal = false) { function ->
        function.name == "invoke" && function.hasPublicOrDefaultModifier && function.hasOperatorModifier
    }

/**
 * True when the parameter is named after its type, e.g. `notesRepository: NotesRepository`. Case is ignored, so
 * acronyms keep their usual spelling: `uuidProvider: UUIDProvider`. Nullability and type arguments are ignored too.
 */
internal fun KoParameterDeclaration.hasNameDerivedFromType(): Boolean =
    name.equals(type.bareSourceType, ignoreCase = true)

/** True when the import comes from one of the [packages] or their subpackages. */
internal fun KoImportDeclaration.isFromAnyOf(packages: List<String>): Boolean =
    packages.any { packageName -> name.startsWith("$packageName.") }

/** True when the declaration is in one of the [packages] or their subpackages. */
internal fun KoResideInPackageProvider.resideInAnyOf(packages: List<String>): Boolean =
    packages.any { packageName -> resideInPackage("$packageName..") }
