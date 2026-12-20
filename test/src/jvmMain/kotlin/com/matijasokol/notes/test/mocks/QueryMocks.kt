package com.matijasokol.notes.test.mocks

import app.cash.sqldelight.ExecutableQuery
import app.cash.sqldelight.Query
import io.mockk.every
import io.mockk.mockk
import org.postgresql.util.PSQLException
import org.postgresql.util.PSQLState

/** A query whose `executeAsOneOrNull()` returns [value]. */
inline fun <reified T : Any> queryOf(value: T?): Query<T> = mockk { every { executeAsOneOrNull() } returns value }

/** A query whose `executeAsList()` returns [values]. */
inline fun <reified T : Any> queryOfList(values: List<T>): Query<T> = mockk { every { executeAsList() } returns values }

/** An executable query (e.g. `DELETE ... RETURNING id`) whose `executeAsOneOrNull()` returns [value]. */
inline fun <reified T : Any> executableQueryOf(value: T?): ExecutableQuery<T> =
    mockk { every { executeAsOneOrNull() } returns value }

fun uniqueViolation(detail: String) = PSQLException(
    "ERROR: duplicate key value violates unique constraint\n  $detail",
    PSQLState.UNIQUE_VIOLATION,
)
