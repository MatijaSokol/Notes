package com.matijasokol.notes.konsist

import com.lemonappdev.konsist.api.verify.assertFalse
import com.lemonappdev.konsist.api.verify.assertTrue
import org.junit.jupiter.api.Test

class NamingKonsistTest {

    @Test
    fun `view models use ViewModel suffix`() {
        viewModelClasses()
            .assertTrue { viewModel -> viewModel.name.endsWith("ViewModel") }
    }

    @Test
    fun `view models have a single constructor`() {
        viewModelClasses()
            // A class without a declared constructor has one too: the implicit one.
            .assertTrue { viewModel -> viewModel.constructors.size <= 1 }
    }

    @Test
    fun `view models do not depend on navigator`() {
        viewModelClasses()
            .assertFalse(
                additionalMessage = "View models send an action, and the screen's navigation entry navigates.",
            ) { viewModel ->
                viewModel.containingFile.imports.any { import -> import.name.startsWith(NAVIGATOR_IMPORT) }
            }
    }

    @Test
    fun `events and actions are sealed interfaces or classes`() {
        val uiPackages = uiPackages()

        listOf(productionClasses(), productionInterfaces())
            .flatten()
            .filter { it.resideInAnyOf(uiPackages) }
            .filter { it.name.endsWith("Event") || it.name.endsWith("Action") }
            .assertTrue { it.hasSealedModifier }
    }

    @Test
    fun `state declarations are data classes or sealed state hierarchies`() {
        val uiPackages = uiPackages()

        productionClasses()
            .filter { it.resideInAnyOf(uiPackages) }
            .filter { it.name.endsWith("State") }
            .assertTrue { state -> state.hasDataModifier || state.hasSealedModifier }
    }

    @Test
    fun `data classes use only val properties`() {
        productionScope
            // Events, actions and destinations are data classes nested in a sealed type.
            .classes(includeNested = true)
            .filter { it.hasDataModifier }
            .assertTrue { dataClass ->
                dataClass.hasAllProperties(includeNested = false) { property -> property.isVal }
            }
    }
}

/** Also matches `NavigatorImpl`, but not `NavigationEvent` or `Destination`. */
private const val NAVIGATOR_IMPORT = "com.matijasokol.notes.navigation.Navigator"
