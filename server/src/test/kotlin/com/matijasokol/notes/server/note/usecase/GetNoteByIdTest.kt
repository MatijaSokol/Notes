package com.matijasokol.notes.server.note.usecase

import arrow.core.left
import arrow.core.right
import com.matijasokol.notes.server.NoteEntity
import com.matijasokol.notes.server.NoteQueries
import com.matijasokol.notes.server.core.NoteError
import com.matijasokol.notes.test.coroutines.testAppDispatchers
import com.matijasokol.notes.test.fakes.UUIDProviderFake
import com.matijasokol.notes.test.mocks.queryOf
import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test
import kotlin.uuid.toJavaUuid

class GetNoteByIdTest {

    private val uuidProvider = UUIDProviderFake()
    private val noteId = uuidProvider.generate()
    private val userId = uuidProvider.generate()

    private val noteQueries = mockk<NoteQueries>()
    private val sut = GetNoteById(noteQueries, testAppDispatchers)

    private val note = NoteEntity(
        id = noteId.toJavaUuid(),
        title = "Title",
        text = "Text",
        userId = userId.toJavaUuid(),
        createdAt = 1_700_000_000_000L,
    )

    @Test
    fun `should RETURN NOTE when note exists`() = runTest {
        every { noteQueries.getById(noteId.toJavaUuid()) } returns queryOf(note)

        sut(noteId) shouldBe note.right()
    }

    @Test
    fun `should RETURN NoteNotFoundById when note does not exist`() = runTest {
        every { noteQueries.getById(noteId.toJavaUuid()) } returns queryOf<NoteEntity>(null)

        sut(noteId) shouldBe NoteError.NoteNotFoundById(noteId.toString()).left()
    }
}
