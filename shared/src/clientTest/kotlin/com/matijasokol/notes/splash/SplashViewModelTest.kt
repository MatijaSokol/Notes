package com.matijasokol.notes.splash

import app.cash.turbine.test
import arrow.core.left
import arrow.core.right
import com.matijasokol.notes.AuthError
import com.matijasokol.notes.domain.auth.AuthProvider
import com.matijasokol.notes.test.coroutines.MainDispatcherTest
import dev.mokkery.answering.returns
import dev.mokkery.everySuspend
import dev.mokkery.mock
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.test.runTest
import kotlin.test.BeforeTest
import kotlin.test.Test

class SplashViewModelTest : MainDispatcherTest() {

    private val authProvider = mock<AuthProvider>()

    private lateinit var sut: SplashViewModel

    @BeforeTest
    fun setup() {
        sut = SplashViewModel(authProvider)
    }

    @Test
    fun `should EMIT TRUE when user is logged in`() = runTest {
        everySuspend { authProvider.userLoggedIn() } returns true.right()

        sut.loggedIn.test {
            awaitItem().shouldBeNull()
            awaitItem() shouldBe true
        }
    }

    @Test
    fun `should EMIT FALSE when login check fails`() = runTest {
        everySuspend { authProvider.userLoggedIn() } returns AuthError.TokenNotAvailable.left()

        sut.loggedIn.test {
            awaitItem().shouldBeNull()
            awaitItem() shouldBe false
        }
    }
}
