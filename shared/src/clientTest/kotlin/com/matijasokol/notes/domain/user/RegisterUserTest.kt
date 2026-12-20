package com.matijasokol.notes.domain.user

import arrow.core.left
import arrow.core.right
import com.matijasokol.notes.LoginError
import com.matijasokol.notes.NetworkError
import com.matijasokol.notes.RegistrationError
import com.matijasokol.notes.data.api.models.UserDto
import com.matijasokol.notes.domain.auth.AuthProvider
import com.matijasokol.notes.test.fakes.UUIDProviderFake
import com.matijasokol.notes.test.models.authUser
import com.matijasokol.notes.test.models.email
import com.matijasokol.notes.test.models.nonEmpty
import dev.mokkery.answering.returns
import dev.mokkery.everySuspend
import dev.mokkery.matcher.any
import dev.mokkery.mock
import dev.mokkery.verify.VerifyMode.Companion.not
import dev.mokkery.verifySuspend
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.test.runTest
import kotlin.test.Test

class RegisterUserTest {

    private val uuidProvider = UUIDProviderFake()
    private val userId = uuidProvider.generateValue()

    private val userRepository = mock<UserRepository>()
    private val authProvider = mock<AuthProvider>()
    private val sut = RegisterUser(userRepository, authProvider, UUIDProviderFake())

    private val email = email("user@example.com")
    private val password = nonEmpty("password")
    private val expectedUser = UserDto(id = userId, email = email.value)

    @Test
    fun `should CREATE USER WITH REGISTERED EMAIL when registration succeeds`() = runTest {
        everySuspend {
            authProvider.registerWithEmailAndPassword(email, password)
        } returns authUser(email.value).right()
        everySuspend { userRepository.createUser(expectedUser) } returns expectedUser.right()

        sut(email, password) shouldBe expectedUser.right()
    }

    @Test
    fun `should RETURN RegistrationFailed when registered user has no email`() = runTest {
        everySuspend { authProvider.registerWithEmailAndPassword(email, password) } returns authUser(null).right()

        sut(email, password) shouldBe RegistrationError.RegistrationFailed.left()
        verifySuspend(not) { userRepository.createUser(any()) }
    }

    @Test
    fun `should RETURN AUTH ERROR without creating user when registration fails`() = runTest {
        everySuspend {
            authProvider.registerWithEmailAndPassword(email, password)
        } returns LoginError.InvalidCredentials.left()

        sut(email, password) shouldBe LoginError.InvalidCredentials.left()
        verifySuspend(not) { userRepository.createUser(any()) }
    }

    @Test
    fun `should RETURN ERROR when creating user fails`() = runTest {
        everySuspend {
            authProvider.registerWithEmailAndPassword(email, password)
        } returns authUser(email.value).right()
        everySuspend { userRepository.createUser(expectedUser) } returns NetworkError.UnknownNetworkError.left()

        sut(email, password) shouldBe NetworkError.UnknownNetworkError.left()
    }
}
