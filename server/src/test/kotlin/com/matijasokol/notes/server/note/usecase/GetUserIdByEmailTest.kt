package com.matijasokol.notes.server.note.usecase

import arrow.core.left
import arrow.core.right
import com.matijasokol.notes.server.UserEntity
import com.matijasokol.notes.server.UserQueries
import com.matijasokol.notes.server.core.UserError
import com.matijasokol.notes.test.coroutines.testAppDispatchers
import com.matijasokol.notes.test.fakes.UUIDProviderFake
import com.matijasokol.notes.test.mocks.queryOf
import com.matijasokol.notes.test.models.email
import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test
import kotlin.uuid.toJavaUuid

class GetUserIdByEmailTest {

    private val uuidProvider = UUIDProviderFake()
    private val userId = uuidProvider.generate()

    private val userQueries = mockk<UserQueries>()
    private val sut = GetUserIdByEmail(userQueries, testAppDispatchers)

    private val email = email("user@example.com")

    @Test
    fun `should RETURN USER ID when user with email exists`() = runTest {
        every { userQueries.getByEmail(email.value) } returns queryOf(UserEntity(userId.toJavaUuid(), email.value))

        sut(email) shouldBe userId.right()
    }

    @Test
    fun `should RETURN UserNotFoundByEmail when no user has email`() = runTest {
        every { userQueries.getByEmail(email.value) } returns queryOf<UserEntity>(null)

        sut(email) shouldBe UserError.UserNotFoundByEmail(email.value).left()
    }
}
