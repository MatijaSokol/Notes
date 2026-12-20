package com.matijasokol.notes.server.note.usecase

import arrow.core.left
import arrow.core.right
import com.matijasokol.notes.server.NoteQueries
import com.matijasokol.notes.server.core.NoteError
import com.matijasokol.notes.test.coroutines.testAppDispatchers
import com.matijasokol.notes.test.fakes.UUIDProviderFake
import com.matijasokol.notes.test.mocks.executableQueryOf
import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test
import java.util.UUID
import kotlin.uuid.toJavaUuid

class DeleteNoteTest {

    private val uuidProvider = UUIDProviderFake()
    private val noteId = uuidProvider.generate()

    private val noteQueries = mockk<NoteQueries>()
    private val sut = DeleteNote(noteQueries, testAppDispatchers)

    @Test
    fun `should DELETE NOTE when note exists`() = runTest {
        every { noteQueries.delete(noteId.toJavaUuid()) } returns executableQueryOf(noteId.toJavaUuid())

        sut(noteId) shouldBe Unit.right()
    }

    @Test
    fun `should RETURN NoteNotFoundById when nothing was deleted`() = runTest {
        every { noteQueries.delete(noteId.toJavaUuid()) } returns executableQueryOf<UUID>(null)

        sut(noteId) shouldBe NoteError.NoteNotFoundById(noteId.toString()).left()
    }
}
