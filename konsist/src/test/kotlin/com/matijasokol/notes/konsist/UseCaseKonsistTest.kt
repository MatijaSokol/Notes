package com.matijasokol.notes.konsist

import com.lemonappdev.konsist.api.verify.assertTrue
import org.junit.jupiter.api.Test

class UseCaseKonsistTest {

    @Test
    fun `every use case constructor parameter has name derived from parameter type`() {
        useCaseClasses()
            .flatMap { useCase -> useCase.primaryConstructor?.parameters.orEmpty() }
            .assertTrue { parameter -> parameter.hasNameDerivedFromType() }
    }

    @Test
    fun `use cases expose operator invoke as their only public declaration`() {
        useCaseClasses()
            .assertTrue { useCase ->
                useCase.hasInvokeOperator() &&
                    // Not nested: the members of a private companion object have no modifier of their own.
                    useCase.numPublicOrDefaultDeclarations(includeNested = false, includeLocal = false) == 1
            }
    }
}
