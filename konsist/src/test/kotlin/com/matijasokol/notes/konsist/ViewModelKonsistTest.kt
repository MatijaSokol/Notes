package com.matijasokol.notes.konsist

import com.lemonappdev.konsist.api.verify.assertTrue
import org.junit.jupiter.api.Test

class ViewModelKonsistTest {

    @Test
    fun `every view model constructor parameter has name derived from parameter type`() {
        viewModelClasses()
            .flatMap { viewModel -> viewModel.primaryConstructor?.parameters.orEmpty() }
            // Navigation routes (e.g. `destination: Destination.Details`) keep their natural names.
            .filterNot { parameter -> parameter.type.sourceType.startsWith(DESTINATION_TYPE) }
            .assertTrue { parameter -> parameter.hasNameDerivedFromType() }
    }
}

private const val DESTINATION_TYPE = "Destination."
