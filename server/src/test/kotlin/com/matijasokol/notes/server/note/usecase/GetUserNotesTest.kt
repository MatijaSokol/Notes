package com.matijasokol.notes.server.note.usecase

import arrow.core.left
import arrow.core.right
import com.matijasokol.notes.server.NoteEntity
import com.matijasokol.notes.server.NoteQueries
import com.matijasokol.notes.server.core.UserError
import com.matijasokol.notes.test.coroutines.testAppDispatchers
import com.matijasokol.notes.test.fakes.UUIDProviderFake
import com.matijasokol.notes.test.mocks.queryOfList
import com.matijasokol.notes.test.models.email
import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test
import kotlin.uuid.toJavaUuid

class GetUserNotesTest {

    private val uuidProvider = UUIDProviderFake()
    private val noteId = uuidProvider.generate()
    private val userId = uuidProvider.generate()

    private val noteQueries = mockk<NoteQueries>()
    private val getUserIdByEmail = mockk<GetUserIdByEmail>()
    private val sut = GetUserNotes(noteQueries, getUserIdByEmail, testAppDispatchers)

    private val email = email("user@example.com")
    private val note = NoteEntity(
        id = noteId.toJavaUuid(),
        title = "Title",
        text = "Text",
        userId = userId.toJavaUuid(),
        createdAt = 1_700_000_000_000L,
    )

    @Test
    fun `should RETURN USER NOTES when user exists`() = runTest {
        coEvery { getUserIdByEmail(email) } returns userId.right()
        every { noteQueries.getAllByUserId(userId.toJavaUuid()) } returns queryOfList(listOf(note))

        sut(email) shouldBe listOf(note).right()
    }

    @Test
    fun `should RETURN USER LOOKUP ERROR without querying notes when user lookup fails`() = runTest {
        coEvery { getUserIdByEmail(email) } returns UserError.UserNotFoundByEmail(email.value).left()

        sut(email) shouldBe UserError.UserNotFoundByEmail(email.value).left()
        verify(exactly = 0) { noteQueries.getAllByUserId(any()) }
    }
}
