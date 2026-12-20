package com.matijasokol.notes.auth

import app.cash.turbine.test
import arrow.core.left
import arrow.core.right
import com.matijasokol.notes.LoginError
import com.matijasokol.notes.NetworkError
import com.matijasokol.notes.data.api.models.UserDto
import com.matijasokol.notes.domain.auth.AuthProvider
import com.matijasokol.notes.domain.auth.AuthUser
import com.matijasokol.notes.domain.notes.NotesRepository
import com.matijasokol.notes.domain.user.RegisterUser
import com.matijasokol.notes.domain.user.UserRepository
import com.matijasokol.notes.test.coroutines.runMainTest
import com.matijasokol.notes.test.fakes.DictionaryFake
import com.matijasokol.notes.test.fakes.UUIDProviderFake
import com.matijasokol.notes.test.models.authUser
import com.matijasokol.notes.test.models.email
import com.matijasokol.notes.test.models.nonEmpty
import com.matijasokol.notes.ui.error.ErrorMapper
import dev.mokkery.answering.calls
import dev.mokkery.answering.returns
import dev.mokkery.everySuspend
import dev.mokkery.matcher.any
import dev.mokkery.mock
import dev.mokkery.verify.VerifyMode.Companion.not
import dev.mokkery.verifySuspend
import io.kotest.matchers.booleans.shouldBeFalse
import io.kotest.matchers.booleans.shouldBeTrue
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.test.advanceUntilIdle
import notes.shared.generated.resources.Res
import notes.shared.generated.resources.auth_google_error
import notes.shared.generated.resources.auth_login
import notes.shared.generated.resources.auth_register
import notes.shared.generated.resources.error_incorrect_input
import notes.shared.generated.resources.error_invalid_credentials
import notes.shared.generated.resources.error_network
import kotlin.test.Test

class AuthViewModelTest {

    private val uuidProvider = UUIDProviderFake()
    private val userId = uuidProvider.generateValue()

    private val authProvider = mock<AuthProvider>()
    private val userRepository = mock<UserRepository>()
    private val notesRepository = mock<NotesRepository> {
        everySuspend { deleteAllLocalNotes() } returns Unit
    }
    private val dictionary = DictionaryFake()

    private val email = email("user@example.com")
    private val password = nonEmpty("password")
    private val authUser = authUser(email.value)

    @Test
    fun `should SHOW LOGIN WITH DICTIONARY LABELS when screen opens`() = runMainTest {
        val sut = createSut()

        sut.state.test {
            advanceUntilIdle()
            val state = expectMostRecentItem()
            state.loginLabel shouldBe Res.string.auth_login.key
            state.registerLabel shouldBe Res.string.auth_register.key
            state.authType shouldBe AuthType.Login
        }
    }

    @Test
    fun `should KEEP LOGIN AND REGISTRATION INPUTS SEPARATE when auth type is toggled`() = runMainTest {
        val loginEmail = "login@example.com"
        val registrationEmail = "register@example.com"
        val sut = createSut()

        sut.state.test {
            sut.onEvent(AuthEvent.EmailChanged(AuthType.Login, loginEmail))
            sut.onEvent(AuthEvent.PasswordChanged(AuthType.Login, "login-password"))
            sut.onEvent(AuthEvent.EmailChanged(AuthType.Registration, registrationEmail))
            advanceUntilIdle()
            expectMostRecentItem().email shouldBe loginEmail

            sut.onEvent(AuthEvent.ToggleAuthType)
            advanceUntilIdle()
            val registrationState = expectMostRecentItem()
            registrationState.authType shouldBe AuthType.Registration
            registrationState.email shouldBe registrationEmail
            registrationState.password shouldBe ""
        }
    }

    @Test
    fun `should TOGGLE PASSWORD VISIBILITY when visibility is toggled`() = runMainTest {
        val sut = createSut()

        sut.state.test {
            sut.onEvent(AuthEvent.TogglePasswordVisibility)
            advanceUntilIdle()
            expectMostRecentItem().passwordVisible.shouldBeTrue()

            sut.onEvent(AuthEvent.TogglePasswordVisibility)
            advanceUntilIdle()
            expectMostRecentItem().passwordVisible.shouldBeFalse()
        }
    }

    @Test
    fun `should DELETE LOCAL NOTES AND SEND LoginSuccess when login succeeds`() = runMainTest {
        everySuspend { authProvider.loginWithEmailAndPassword(email, password) } returns authUser.right()
        val sut = createSut()

        sut.actions.test {
            sut.onEvent(AuthEvent.LoginClicked(email.value, password.value))
            awaitItem() shouldBe AuthAction.LoginSuccess
        }
        verifySuspend { notesRepository.deleteAllLocalNotes() }
    }

    @Test
    fun `should SHOW LOADING when login is in progress`() = runMainTest {
        val loginResult = CompletableDeferred<AuthUser>()
        everySuspend { authProvider.loginWithEmailAndPassword(email, password) } calls { loginResult.await().right() }
        val sut = createSut()

        sut.state.test {
            sut.onEvent(AuthEvent.LoginClicked(email.value, password.value))
            advanceUntilIdle()
            expectMostRecentItem().isLoading.shouldBeTrue()

            loginResult.complete(authUser)
            advanceUntilIdle()
            expectMostRecentItem().isLoading.shouldBeFalse()
        }
    }

    @Test
    fun `should SHOW ERROR without calling auth provider when login email is invalid`() = runMainTest {
        val sut = createSut()

        sut.actions.test {
            sut.onEvent(AuthEvent.LoginClicked("not-an-email", password.value))
            awaitItem() shouldBe AuthAction.LoginError(Res.string.error_incorrect_input.key)
        }
        verifySuspend(not) { authProvider.loginWithEmailAndPassword(any(), any()) }
    }

    @Test
    fun `should SHOW ERROR AND KEEP LOCAL NOTES when login fails`() = runMainTest {
        everySuspend {
            authProvider.loginWithEmailAndPassword(email, password)
        } returns LoginError.InvalidCredentials.left()
        val sut = createSut()

        sut.actions.test {
            sut.onEvent(AuthEvent.LoginClicked(email.value, password.value))
            awaitItem() shouldBe AuthAction.LoginError(Res.string.error_invalid_credentials.key)
        }
        verifySuspend(not) { notesRepository.deleteAllLocalNotes() }
    }

    @Test
    fun `should CREATE USER AND SEND RegistrationSuccess when registration succeeds`() = runMainTest {
        val user = UserDto(id = userId, email = email.value)
        everySuspend { authProvider.registerWithEmailAndPassword(email, password) } returns authUser.right()
        everySuspend { userRepository.createUser(user) } returns user.right()
        val sut = createSut()

        sut.actions.test {
            sut.onEvent(AuthEvent.RegistrationClicked(email.value, password.value))
            awaitItem() shouldBe AuthAction.RegistrationSuccess
        }
        verifySuspend { userRepository.createUser(user) }
        verifySuspend { notesRepository.deleteAllLocalNotes() }
    }

    @Test
    fun `should SHOW ERROR when registration fails`() = runMainTest {
        everySuspend { authProvider.registerWithEmailAndPassword(email, password) } returns authUser.right()
        everySuspend { userRepository.createUser(any()) } returns NetworkError.UnknownNetworkError.left()
        val sut = createSut()

        sut.actions.test {
            sut.onEvent(AuthEvent.RegistrationClicked(email.value, password.value))
            awaitItem() shouldBe AuthAction.RegistrationError(Res.string.error_network.key)
        }
        verifySuspend(not) { notesRepository.deleteAllLocalNotes() }
    }

    @Test
    fun `should SHOW NOT SUPPORTED ERROR when Google sign in is clicked`() = runMainTest {
        val sut = createSut()

        sut.actions.test {
            sut.onEvent(AuthEvent.GoogleSignInClicked)
            awaitItem() shouldBe AuthAction.LoginError(Res.string.auth_google_error.key)
        }
    }

    private fun createSut() = AuthViewModel(
        registerUser = RegisterUser(userRepository, authProvider, UUIDProviderFake()),
        authProvider = authProvider,
        errorMapper = ErrorMapper(dictionary),
        authUiMapper = AuthUiMapper(dictionary),
        dictionary = dictionary,
        notesRepository = notesRepository,
    )
}
