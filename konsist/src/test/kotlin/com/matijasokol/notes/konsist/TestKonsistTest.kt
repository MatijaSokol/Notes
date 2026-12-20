package com.matijasokol.notes.konsist

import com.lemonappdev.konsist.api.verify.assertFalse
import org.junit.jupiter.api.Test

class TestKonsistTest {

    @Test
    fun `unit tests don't use JUnit4 Test annotation`() {
        // shared's tests use kotlin.test's @Test, the JVM modules JUnit 6's.
        projectScope
            .functions()
            .filter { function -> function.path.normalizedPath().contains(TEST_SOURCE_SET_REGEX) }
            .assertFalse { function ->
                function.hasAnnotation { annotation ->
                    annotation.fullyQualifiedName == JUNIT4_TEST_ANNOTATION ||
                        annotation.text.startsWith("@$JUNIT4_TEST_ANNOTATION")
                }
            }
    }
}

private const val JUNIT4_TEST_ANNOTATION = "org.junit.Test"
