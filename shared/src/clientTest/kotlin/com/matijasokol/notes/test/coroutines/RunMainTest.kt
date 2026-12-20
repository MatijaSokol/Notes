package com.matijasokol.notes.test.coroutines

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestResult
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain

/**
 * [runTest] with [Dispatchers.Main] replaced by a [StandardTestDispatcher], so code running in `viewModelScope` can be
 * tested. `runTest` uses that dispatcher's scheduler, so `testScheduler` also controls `viewModelScope`.
 *
 * Main is reset only after `runTest` returns, because `runTest` still runs pending `viewModelScope` work (such as the
 * `stateIn` stop timeout) after [block] finishes. This relies on `runTest` blocking, which it does on every target the
 * project has (JVM, Android and native).
 */
fun runMainTest(block: suspend TestScope.() -> Unit): TestResult {
    Dispatchers.setMain(StandardTestDispatcher())
    return try {
        runTest { block() }
    } finally {
        Dispatchers.resetMain()
    }
}
