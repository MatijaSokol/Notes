package com.matijasokol.notes.konsist

import com.lemonappdev.konsist.api.verify.assertTrue
import org.junit.jupiter.api.Test

class NamingKonsistTest {

    @Test
    fun `view models use ViewModel suffix`() {
        viewModelClasses()
            .assertTrue { viewModel -> viewModel.name.endsWith("ViewModel") }
    }

    @Test
    fun `events and actions are sealed interfaces or classes`() {
        listOf(productionClasses(), productionInterfaces())
            .flatten()
            .filter { it.name.endsWith("Event") || it.name.endsWith("Action") }
            .assertTrue { it.hasSealedModifier }
    }

    @Test
    fun `DTOs use Dto suffix and Serializable annotation`() {
        productionClasses()
            .filter { it.resideInPackage(DTO_PACKAGE) }
            .assertTrue { dto -> dto.name.endsWith("Dto") && dto.hasAnnotationWithName("Serializable") }
    }
}

private const val DTO_PACKAGE = "com.matijasokol.notes.data.api.models.."
