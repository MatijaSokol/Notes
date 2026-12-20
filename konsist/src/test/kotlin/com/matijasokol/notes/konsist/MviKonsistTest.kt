package com.matijasokol.notes.konsist

import com.lemonappdev.konsist.api.verify.assertTrue
import io.kotest.matchers.collections.shouldBeEmpty
import org.junit.jupiter.api.Test

class MviKonsistTest {

    @Test
    fun `view models expose StateFlow state`() {
        screenViewModels()
            .assertTrue { viewModel ->
                viewModel.hasProperty(includeNested = false) { property ->
                    property.name == "state" && property.hasPublicOrDefaultModifier
                }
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

    @Test
    fun `feature packages with view models declare State, Event, Action and UiMapper`() {
        screenViewModels()
            .mapNotNull { it.packagee?.name }
            .distinct()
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

    /** View models of screens with UI input; see [viewModelsWithoutUiInput]. */
    private fun screenViewModels() = viewModelClasses().filterNot { it.name in viewModelsWithoutUiInput }
}

private val mviSuffixes = listOf("State", "Event", "Action", "UiMapper")

/** The splash screen has no UI input; its view model only exposes whether the user is logged in. */
private val viewModelsWithoutUiInput = setOf("SplashViewModel")
