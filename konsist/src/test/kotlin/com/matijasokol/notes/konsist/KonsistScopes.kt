package com.matijasokol.notes.konsist

import com.lemonappdev.konsist.api.Konsist
import com.lemonappdev.konsist.api.declaration.KoClassDeclaration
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

/** Matched by name or by parent, so a view model with a base class or without the suffix doesn't escape the rules. */
internal fun viewModelClasses(): List<KoClassDeclaration> = productionClasses()
    .filter { clazz ->
        clazz.name.endsWith(VIEW_MODEL_SUFFIX) ||
            (
                clazz.hasParent { parent -> parent.name == "ViewModel" } &&
                    clazz.containingFile.hasImportWithName(ANDROIDX_VIEW_MODEL_IMPORT)
            )
    }

/** View models of screens with UI input; see [viewModelsWithoutUiInput]. */
internal fun screenViewModelClasses(): List<KoClassDeclaration> = viewModelClasses()
    .filterNot { it.name in viewModelsWithoutUiInput }

internal fun mapperClasses(): List<KoClassDeclaration> = productionClasses()
    .filter { clazz -> clazz.name.endsWith(MAPPER_SUFFIX) }

/** The server's `usecase` packages and the client's domain classes with an `operator fun invoke` (`RegisterUser`). */
internal fun useCaseClasses(): List<KoClassDeclaration> = productionClasses()
    .filter { clazz ->
        clazz.resideInPackage(USE_CASE_PACKAGE) ||
            (clazz.resideInPackage("$DOMAIN_PACKAGE..") && clazz.hasInvokeOperator())
    }

/** One package per screen, taken from the view models, so the rules cover a new screen without listing it. */
internal fun featurePackages(): List<String> = viewModelClasses()
    .mapNotNull { it.packagee?.name }
    .distinct()

/** The feature packages, the shared UI components and navigation. */
internal fun uiPackages(): List<String> = featurePackages() + sharedUiPackages

internal fun String.normalizedPath(): String = replace('\\', '/')

/** The splash screen has no UI input: its view model only exposes whether the user is logged in. */
private val viewModelsWithoutUiInput = setOf("SplashViewModel")

private val sharedUiPackages = listOf(
    "com.matijasokol.notes.ui",
    "com.matijasokol.notes.navigation",
)

private const val DOMAIN_PACKAGE = "com.matijasokol.notes.domain"
private const val USE_CASE_PACKAGE = "..usecase.."
private const val ANDROIDX_VIEW_MODEL_IMPORT = "androidx.lifecycle.ViewModel"
private const val VIEW_MODEL_SUFFIX = "ViewModel"
private const val MAPPER_SUFFIX = "Mapper"
