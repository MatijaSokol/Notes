package com.matijasokol.notes.splash

import app.cash.turbine.test
import arrow.core.left
import arrow.core.right
import com.matijasokol.notes.AuthError
import com.matijasokol.notes.domain.auth.AuthProvider
import com.matijasokol.notes.test.coroutines.runMainTest
import dev.mokkery.answering.returns
import dev.mokkery.everySuspend
import dev.mokkery.mock
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import kotlin.test.Test

class SplashViewModelTest {

    private val authProvider = mock<AuthProvider>()

    @Test
    fun `should EMIT TRUE when user is logged in`() = runMainTest {
        everySuspend { authProvider.userLoggedIn() } returns true.right()
        val sut = SplashViewModel(authProvider)

        sut.loggedIn.test {
            awaitItem().shouldBeNull()
            awaitItem() shouldBe true
        }
    }

    @Test
    fun `should EMIT FALSE when user is logged out`() = runMainTest {
        everySuspend { authProvider.userLoggedIn() } returns false.right()
        val sut = SplashViewModel(authProvider)

        sut.loggedIn.test {
            awaitItem().shouldBeNull()
            awaitItem() shouldBe false
        }
    }

    @Test
    fun `should EMIT FALSE when login check fails`() = runMainTest {
        everySuspend { authProvider.userLoggedIn() } returns AuthError.TokenNotAvailable.left()
        val sut = SplashViewModel(authProvider)

        sut.loggedIn.test {
            awaitItem().shouldBeNull()
            awaitItem() shouldBe false
        }
    }
}
