package com.matijasokol.notes.server.note.usecase

import app.cash.sqldelight.db.QueryResult
import arrow.core.left
import arrow.core.right
import com.matijasokol.notes.server.NoteQueries
import com.matijasokol.notes.server.core.DatabaseError
import com.matijasokol.notes.test.coroutines.testAppDispatchers
import com.matijasokol.notes.test.fakes.UUIDProviderFake
import com.matijasokol.notes.test.mocks.uniqueViolation
import com.matijasokol.notes.test.models.nonEmpty
import com.matijasokol.notes.test.models.noteEntity
import com.matijasokol.notes.test.models.timestamp
import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test
import kotlin.uuid.toJavaUuid

class CreateNoteTest {

    private val uuidProvider = UUIDProviderFake()
    private val noteId = uuidProvider.generate()
    private val userId = uuidProvider.generate()
    private val givenId = uuidProvider.generate()

    private val noteQueries = mockk<NoteQueries>()
    private val sut = CreateNote(noteQueries, UUIDProviderFake(), testAppDispatchers)

    private val title = nonEmpty("Title")
    private val text = nonEmpty("Text")
    private val createdAt = timestamp()
    private val expectedNote = noteEntity(id = noteId, userId = userId)

    @Test
    fun `should INSERT NOTE WITH GENERATED ID when no id is given`() = runTest {
        every { noteQueries.insert(any(), any(), any(), any(), any()) } returns QueryResult.Value(1L)

        sut(title, text, userId, createdAt) shouldBe expectedNote.right()
        verify {
            noteQueries.insert(noteId.toJavaUuid(), title.value, text.value, userId.toJavaUuid(), createdAt.value)
        }
    }

    @Test
    fun `should INSERT NOTE WITH GIVEN ID when id is given`() = runTest {
        every { noteQueries.insert(any(), any(), any(), any(), any()) } returns QueryResult.Value(1L)

        sut(title, text, userId, createdAt, id = givenId) shouldBe
            expectedNote.copy(id = givenId.toJavaUuid()).right()
        verify {
            noteQueries.insert(givenId.toJavaUuid(), title.value, text.value, userId.toJavaUuid(), createdAt.value)
        }
    }

    @Test
    fun `should RETURN RecordAlreadyExists when id is taken`() = runTest {
        val detail = "Detail: Key (id)=($noteId) already exists."
        every {
            noteQueries.insert(any(), any(), any(), any(), any())
        } throws uniqueViolation(detail)

        sut(title, text, userId, createdAt) shouldBe
            DatabaseError.RecordAlreadyExists(detail).left()
    }
}
