package com.matijasokol.notes.konsist

import com.lemonappdev.konsist.api.verify.assertFalse
import org.junit.jupiter.api.Test

class GeneralKonsistTest {

    @Test
    fun `wildcard imports are not used`() {
        projectScope
            .imports
            .assertFalse { it.isWildcard }
    }

    @Test
    fun `no empty files allowed`() {
        projectScope
            .files
            .assertFalse { file -> file.text.isBlank() }
    }
}
