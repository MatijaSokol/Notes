package com.matijasokol.notes.test.models

import com.matijasokol.notes.core.models.Email
import com.matijasokol.notes.core.models.NonEmptyString
import com.matijasokol.notes.core.models.Timestamp

fun email(value: String): Email = Email(value).getOrNull()!!

fun nonEmpty(value: String): NonEmptyString = NonEmptyString(value).getOrNull()!!

fun timestamp(value: Long = 1_700_000_000_000L): Timestamp = Timestamp(value).getOrNull()!!
