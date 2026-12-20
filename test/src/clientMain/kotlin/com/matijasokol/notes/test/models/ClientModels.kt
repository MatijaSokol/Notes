package com.matijasokol.notes.test.models

import com.matijasokol.notes.domain.auth.AuthUser
import com.matijasokol.notes.domain.notes.model.Note

fun authUser(email: String?): AuthUser = AuthUser(uid = "uid", displayName = null, email = email, photoURL = null)

fun note(
    id: String,
    userId: String,
    title: String = "Title",
    text: String = "Text",
): Note = Note(
    id = id,
    title = title,
    text = text,
    userId = userId,
    createdAt = 0L,
    waitingForDelete = false,
    waitingForUpload = false,
)
