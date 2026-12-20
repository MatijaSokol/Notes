package com.matijasokol.notes.test.models

import arrow.core.getOrElse
import com.matijasokol.notes.core.models.Email
import com.matijasokol.notes.core.models.NonEmptyString
import com.matijasokol.notes.core.models.Timestamp

fun email(value: String): Email = Email(value).getOrElse { error("Invalid test email '$value': $it") }

fun nonEmpty(value: String): NonEmptyString =
    NonEmptyString(value).getOrElse { error("Invalid test string '$value': $it") }

fun timestamp(value: Long = 1_700_000_000_000L): Timestamp =
    Timestamp(value).getOrElse { error("Invalid test timestamp $value: $it") }
