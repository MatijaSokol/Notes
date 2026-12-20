package com.matijasokol.notes.server.user.usecase

import app.cash.sqldelight.db.QueryResult
import arrow.core.left
import arrow.core.right
import com.matijasokol.notes.server.UserEntity
import com.matijasokol.notes.server.UserQueries
import com.matijasokol.notes.server.core.DatabaseError
import com.matijasokol.notes.test.coroutines.testAppDispatchers
import com.matijasokol.notes.test.fakes.UUIDProviderFake
import com.matijasokol.notes.test.mocks.uniqueViolation
import com.matijasokol.notes.test.models.email
import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test
import kotlin.uuid.toJavaUuid

class CreateUserTest {

    private val uuidProvider = UUIDProviderFake()
    private val userId = uuidProvider.generate()

    private val userQueries = mockk<UserQueries>()
    private val sut = CreateUser(userQueries, UUIDProviderFake(), testAppDispatchers)

    private val email = email("user@example.com")

    @Test
    fun `should INSERT USER WITH GENERATED ID when email is free`() = runTest {
        every { userQueries.insert(userId.toJavaUuid(), email.value) } returns QueryResult.Value(1L)

        sut(email) shouldBe UserEntity(userId.toJavaUuid(), email.value).right()
        verify { userQueries.insert(userId.toJavaUuid(), email.value) }
    }

    @Test
    fun `should RETURN RecordAlreadyExists when email is taken`() = runTest {
        val detail = "Detail: Key (email)=(${email.value}) already exists."
        every { userQueries.insert(any(), any()) } throws uniqueViolation(detail)

        sut(email) shouldBe DatabaseError.RecordAlreadyExists(detail).left()
    }
}
