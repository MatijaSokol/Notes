package com.matijasokol.notes.konsist

import io.kotest.matchers.collections.shouldBeEmpty
import org.junit.jupiter.api.Test

class MviKonsistTest {

    @Test
    fun `feature packages with view models declare MVI companions`() {
        featurePackagesWithViewModels()
            .flatMap { packageName ->
                val declarationNames = productionScope.files
                    .filter { it.packagee?.name == packageName }
                    .flatMap { file -> file.classesAndInterfacesAndObjects(includeNested = false).map { it.name } }

                mviSuffixes
                    .filterNot { suffix -> declarationNames.any { it.endsWith(suffix) } }
                    .map { suffix -> "$packageName has no *$suffix" }
            }
            .shouldBeEmpty()
    }

    private fun featurePackagesWithViewModels(): List<String> = screenViewModels()
        .mapNotNull { it.packagee?.name }
        .distinct()
}

private val mviSuffixes = listOf("State", "Event", "Action", "UiMapper")
