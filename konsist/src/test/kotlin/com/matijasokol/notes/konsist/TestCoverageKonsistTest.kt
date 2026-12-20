package com.matijasokol.notes.konsist

import com.lemonappdev.konsist.api.verify.assertTrue
import org.junit.jupiter.api.Test

class TestCoverageKonsistTest {

    @Test
    fun `every view model has test`() {
        viewModelClasses()
            .assertTrue { viewModel -> viewModel.hasMatchingTestClass() }
    }

    @Test
    fun `every use case class has test`() {
        useCaseClasses()
            .assertTrue { useCase -> useCase.hasMatchingTestClassWithSut() }
    }
}
