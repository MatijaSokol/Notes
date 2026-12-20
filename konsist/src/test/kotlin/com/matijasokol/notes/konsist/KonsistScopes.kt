package com.matijasokol.notes.konsist

import com.lemonappdev.konsist.api.Konsist
import com.lemonappdev.konsist.api.declaration.KoClassDeclaration
import com.lemonappdev.konsist.api.declaration.KoFileDeclaration
import com.lemonappdev.konsist.api.declaration.KoInterfaceDeclaration

/**
 * Production sources only: every source set whose name doesn't contain "test" (commonMain, clientMain, androidMain,
 * iosMain, serverMain, server's main, ...).
 */
internal val productionScope = Konsist.scopeFromProduction()

/**
 * All Kotlin sources, production and test; only build output (build/, .gradle/) is skipped.
 */
internal val projectScope = Konsist.scopeFromProject()

internal fun productionClasses(): List<KoClassDeclaration> = productionScope
    .classes(includeNested = false, includeLocal = false)

internal fun productionInterfaces(): List<KoInterfaceDeclaration> = productionScope
    .interfaces(includeNested = false)

internal fun viewModelClasses(): List<KoClassDeclaration> = productionClasses()
    .filter { clazz ->
        clazz.hasParent { parent -> parent.name == "ViewModel" } &&
            clazz.containingFile.hasImportWithName(ANDROIDX_VIEW_MODEL_IMPORT)
    }

/** View models of screens with UI input; see [viewModelsWithoutUiInput]. */
internal fun screenViewModels(): List<KoClassDeclaration> = viewModelClasses()
    .filterNot { it.name in viewModelsWithoutUiInput }

internal fun mapperClasses(): List<KoClassDeclaration> = productionClasses()
    .filter { clazz -> clazz.name.endsWith(MAPPER_SUFFIX) }

/** The server's `usecase` packages and the client's domain classes that use `operator fun invoke` (`RegisterUser`). */
internal fun useCaseClasses(): List<KoClassDeclaration> = productionClasses()
    .filter { clazz ->
        clazz.resideInPackage(USE_CASE_PACKAGE) ||
            (
                clazz.resideInPackage(DOMAIN_PACKAGE) &&
                    clazz.hasFunction(includeNested = false, includeLocal = false) { function ->
                        function.name == "invoke" && function.hasOperatorModifier
                    }
            )
    }

internal fun dataFiles(): List<KoFileDeclaration> = productionScope
    .files
    .filter { it.packagee?.name.orEmpty().startsWith(DATA_PACKAGE) }

internal fun dataClasses(): List<KoClassDeclaration> = productionClasses()
    .filter { it.resideInPackage("$DATA_PACKAGE..") }

internal fun String.normalizedPath(): String = replace('\\', '/')

/** The splash screen has no UI input; its view model only exposes whether the user is logged in. */
private val viewModelsWithoutUiInput = setOf("SplashViewModel")

private const val USE_CASE_PACKAGE = "..usecase.."
private const val DOMAIN_PACKAGE = "com.matijasokol.notes.domain.."
private const val DATA_PACKAGE = "com.matijasokol.notes.data"
private const val ANDROIDX_VIEW_MODEL_IMPORT = "androidx.lifecycle.ViewModel"
private const val MAPPER_SUFFIX = "Mapper"
