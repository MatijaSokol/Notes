package com.matijasokol.notes.server.note.usecase

import arrow.core.left
import arrow.core.right
import com.matijasokol.notes.server.NoteEntity
import com.matijasokol.notes.server.NoteQueries
import com.matijasokol.notes.server.core.NoteError
import com.matijasokol.notes.test.coroutines.testAppDispatchers
import com.matijasokol.notes.test.fakes.UUIDProviderFake
import com.matijasokol.notes.test.mocks.executableQueryOf
import com.matijasokol.notes.test.models.nonEmpty
import com.matijasokol.notes.test.models.timestamp
import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test
import java.util.UUID
import kotlin.uuid.toJavaUuid

class UpdateNoteTest {

    private val uuidProvider = UUIDProviderFake()
    private val noteId = uuidProvider.generate()
    private val userId = uuidProvider.generate()

    private val noteQueries = mockk<NoteQueries>()
    private val sut = UpdateNote(noteQueries, testAppDispatchers)

    private val title = nonEmpty("Title")
    private val text = nonEmpty("Text")
    private val createdAt = timestamp()

    @Test
    fun `should RETURN UPDATED NOTE when note exists`() = runTest {
        every { noteQueries.update(title.value, text.value, noteId.toJavaUuid()) } returns
            executableQueryOf(noteId.toJavaUuid())

        sut(noteId, title, text, userId, createdAt) shouldBe NoteEntity(
            id = noteId.toJavaUuid(),
            title = title.value,
            text = text.value,
            userId = userId.toJavaUuid(),
            createdAt = createdAt.value,
        ).right()
    }

    @Test
    fun `should RETURN NoteNotFoundById when no note was updated`() = runTest {
        every { noteQueries.update(any(), any(), any()) } returns executableQueryOf<UUID>(null)

        sut(noteId, title, text, userId, createdAt) shouldBe
            NoteError.NoteNotFoundById(noteId.toString()).left()
    }
}
