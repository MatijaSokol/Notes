package com.matijasokol.notes.test.coroutines

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancelChildren
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest

/**
 * Replaces [Dispatchers.Main] with a [TestDispatcher] for each test, so code running in `viewModelScope` (bound to
 * `Dispatchers.Main`) can be tested. `runTest` uses the same scheduler, so `advanceUntilIdle()` also runs
 * `viewModelScope` work. Subclasses create the ViewModel in their own `@BeforeTest`, which runs after this one.
 */
abstract class MainDispatcherTest(private val dispatcher: TestDispatcher = StandardTestDispatcher()) {

    @BeforeTest
    fun setMainDispatcher() {
        Dispatchers.setMain(dispatcher)
    }

    @AfterTest
    fun resetMainDispatcher() {
        Dispatchers.resetMain()
        dispatcher.cancelChildren()
    }
}
