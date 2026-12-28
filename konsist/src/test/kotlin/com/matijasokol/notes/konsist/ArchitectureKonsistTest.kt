package com.matijasokol.notes.konsist

import com.lemonappdev.konsist.api.verify.assertFalse
import com.lemonappdev.konsist.api.verify.assertTrue
import org.junit.jupiter.api.Test

class ArchitectureKonsistTest {

    @Test
    fun `wildcard imports are not used`() {
        projectScope
            .imports
            .assertFalse { it.isWildcard }
    }

    @Test
    fun `package names are lowercase`() {
        productionScope
            .packages
            .assertTrue { it.name.matches(LOWERCASE_PACKAGE_REGEX) }
    }

    @Test
    fun `package declarations match file paths`() {
        productionScope
            .packages
            .assertTrue { it.hasMatchingPath }
    }
}

private val LOWERCASE_PACKAGE_REGEX = "^[a-z0-9.]+$".toRegex()
