package com.matijasokol.notes.konsist

import com.lemonappdev.konsist.api.Konsist
import com.lemonappdev.konsist.api.declaration.KoClassDeclaration
import com.lemonappdev.konsist.api.declaration.KoInterfaceDeclaration

/**
 * Production sources only: every source set whose name doesn't contain "test" (commonMain, clientMain, androidMain,
 * iosMain, serverMain, server's main, ...).
 */
internal val productionScope = Konsist.scopeFromProduction()

/** All Kotlin sources, production and test; only build output (build/, .gradle/) is skipped. */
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

internal fun String.normalizedPath(): String = replace('\\', '/')

private const val ANDROIDX_VIEW_MODEL_IMPORT = "androidx.lifecycle.ViewModel"
