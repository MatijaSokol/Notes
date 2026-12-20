package com.matijasokol.notes.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import arrow.core.Either
import arrow.core.raise.either
import com.matijasokol.notes.auth.AuthType.Login
import com.matijasokol.notes.auth.AuthType.Registration
import com.matijasokol.notes.core.models.Email
import com.matijasokol.notes.core.models.NonEmptyString
import com.matijasokol.notes.domain.auth.AuthProvider
import com.matijasokol.notes.domain.notes.NotesRepository
import com.matijasokol.notes.domain.user.RegisterUser
import com.matijasokol.notes.errorAsIncorrectInput
import com.matijasokol.notes.ui.dictionary.Dictionary
import com.matijasokol.notes.ui.error.ErrorMapper
import com.matijasokol.notes.ui.viewmodel.STOP_TIMEOUT_MILLIS
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import notes.shared.generated.resources.Res
import notes.shared.generated.resources.auth_google_error

class AuthViewModel(
    private val registerUser: RegisterUser,
    private val authProvider: AuthProvider,
    private val errorMapper: ErrorMapper,
    private val authUiMapper: AuthUiMapper,
    private val dictionary: Dictionary,
    private val notesRepository: NotesRepository,
) : ViewModel() {

    private val _actions = Channel<AuthAction>(Channel.BUFFERED)
    val actions: Flow<AuthAction> = _actions.receiveAsFlow()

    private val loginEmail = MutableStateFlow("")
    private val loginPassword = MutableStateFlow("")
    private val registrationEmail = MutableStateFlow("")
    private val registrationPassword = MutableStateFlow("")

    private val isLoading = MutableStateFlow(false)
    private val passwordVisible = MutableStateFlow(false)
    private val authType = MutableStateFlow(Login)

    private val email = authType.flatMapLatest { type ->
        when (type) {
            Login -> loginEmail
            Registration -> registrationEmail
        }
    }
    private val password = authType.flatMapLatest { type ->
        when (type) {
            Login -> loginPassword
            Registration -> registrationPassword
        }
    }

    val state: StateFlow<AuthState> = combine(
        email,
        password,
        passwordVisible,
        isLoading,
        authType,
        authUiMapper::toUiState,
    ).stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = AuthState(),
    )

    fun onEvent(event: AuthEvent) {
        when (event) {
            is AuthEvent.EmailChanged -> when (event.authType) {
                Login -> loginEmail.update { event.email }
                Registration -> registrationEmail.update { event.email }
            }
            is AuthEvent.PasswordChanged -> when (event.authType) {
                Login -> loginPassword.update { event.password }
                Registration -> registrationPassword.update { event.password }
            }
            AuthEvent.TogglePasswordVisibility -> passwordVisible.update { !it }
            is AuthEvent.LoginClicked -> viewModelScope.launch { handleLogin(event.email, event.password) }
            AuthEvent.GoogleSignInClicked -> viewModelScope.launch {
                _actions.send(AuthAction.LoginError(dictionary.getString(Res.string.auth_google_error.key)))
            }
            AuthEvent.ToggleAuthType -> authType.update { it.toggle() }
            is AuthEvent.RegistrationClicked -> viewModelScope.launch {
                handleRegistration(event.email, event.password)
            }
        }
    }

    private suspend fun handleRegistration(email: String, password: String) {
        isLoading.update { true }

        val result = either {
            registerUser(
                Email(value = email, field = "Email").errorAsIncorrectInput().bind(),
                NonEmptyString(value = password, field = "Password").errorAsIncorrectInput().bind(),
            ).bind()
        }

        when (result) {
            is Either.Left -> _actions.send(AuthAction.RegistrationError(errorMapper.map(result.value)))
            is Either.Right -> {
                notesRepository.deleteAllLocalNotes()
                _actions.send(AuthAction.RegistrationSuccess)
            }
        }

        isLoading.update { false }
    }

    private suspend fun handleLogin(
        email: String,
        password: String,
    ) {
        isLoading.update { true }

        val result = either {
            authProvider.loginWithEmailAndPassword(
                Email(value = email, field = "Email").errorAsIncorrectInput().bind(),
                NonEmptyString(value = password, field = "Password").errorAsIncorrectInput().bind(),
            ).bind()
        }

        when (result) {
            is Either.Left -> _actions.send(AuthAction.LoginError(errorMapper.map(result.value)))
            is Either.Right -> {
                notesRepository.deleteAllLocalNotes()
                _actions.send(AuthAction.LoginSuccess)
            }
        }

        isLoading.update { false }
    }
}
