package com.matijasokol.notes.konsist

import com.lemonappdev.konsist.api.declaration.KoClassDeclaration
import com.lemonappdev.konsist.api.declaration.KoParameterDeclaration

/**
 * True when a `<ClassName>Test` class exists in a test source set and declares a class-level [SUT_PROPERTY_NAME]
 * property holding an instance of this class.
 */
internal fun KoClassDeclaration.hasMatchingTestClassWithSut(): Boolean =
    testClasses(testPropertyName = SUT_PROPERTY_NAME).any { testClass ->
        testClass.name == "$name$TEST_CLASS_SUFFIX" &&
            testClass.hasProperty(includeNested = false) { property -> property.name == SUT_PROPERTY_NAME }
    }

/**
 * True when a `<ClassName>Test` class exists in a test source set. View model tests create their [SUT_PROPERTY_NAME]
 * inside `runMainTest`, so it isn't a class-level property.
 */
internal fun KoClassDeclaration.hasMatchingTestClass(): Boolean =
    projectScope.classes().any { testClass ->
        testClass.name == "$name$TEST_CLASS_SUFFIX" && testClass.path.normalizedPath().contains(TEST_SOURCE_SET_REGEX)
    }

/**
 * True when the parameter is named after its type, e.g. `notesRepository: NotesRepository`. Case is ignored, so
 * acronyms keep their usual spelling: `uuidProvider: UUIDProvider`.
 */
internal fun KoParameterDeclaration.hasNameDerivedFromType(): Boolean =
    name.equals(type.sourceType, ignoreCase = true)

/** Test source sets: `src/test` and every KMP source set ending in `Test` (commonTest, clientTest, jvmTest, ...). */
internal val TEST_SOURCE_SET_REGEX = "/src/(test|[a-z][A-Za-z]*Test)/".toRegex()

private const val SUT_PROPERTY_NAME = "sut"
private const val TEST_CLASS_SUFFIX = "Test"
