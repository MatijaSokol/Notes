package com.matijasokol.notes.core.models

import io.kotest.matchers.booleans.shouldBeTrue
import io.kotest.matchers.shouldBe
import kotlin.test.Test

class EmailTest {

    @Test
    fun `should TRIM EMAIL when email is valid`() {
        Email(" user@example.com ").getOrNull()?.value shouldBe "user@example.com"
    }

    @Test
    fun `should RETURN ERROR when email has no at sign`() {
        Email("user.example.com").isLeft().shouldBeTrue()
    }
}
