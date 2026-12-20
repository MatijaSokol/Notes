package com.matijasokol.notes.test.models

import com.matijasokol.notes.server.NoteEntity
import kotlin.uuid.Uuid
import kotlin.uuid.toJavaUuid

fun noteEntity(
    id: Uuid,
    userId: Uuid,
    title: String = "Title",
    text: String = "Text",
    createdAt: Long = timestamp().value,
): NoteEntity = NoteEntity(
    id = id.toJavaUuid(),
    title = title,
    text = text,
    userId = userId.toJavaUuid(),
    createdAt = createdAt,
)
