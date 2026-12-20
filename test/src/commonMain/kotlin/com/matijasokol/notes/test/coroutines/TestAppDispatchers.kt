package com.matijasokol.notes.test.coroutines

import com.matijasokol.notes.AppDispatchers
import kotlinx.coroutines.test.TestDispatcher
import kotlin.coroutines.EmptyCoroutineContext

/** Keeps all work on the calling coroutine's dispatcher, which is `runTest`'s test dispatcher. */
val testAppDispatchers = AppDispatchers(
    main = EmptyCoroutineContext,
    io = EmptyCoroutineContext,
    default = EmptyCoroutineContext,
)

/** Runs all of the app's work on this dispatcher, e.g. `StandardTestDispatcher(testScheduler).asAppDispatchers()`. */
fun TestDispatcher.asAppDispatchers(): AppDispatchers = AppDispatchers(
    main = this,
    io = this,
    default = this,
)
