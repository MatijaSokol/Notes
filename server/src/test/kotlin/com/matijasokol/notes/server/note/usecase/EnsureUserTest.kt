package com.matijasokol.notes.server.note.usecase

import arrow.core.left
import arrow.core.right
import com.matijasokol.notes.core.models.InvalidField
import com.matijasokol.notes.server.NoteEntity
import com.matijasokol.notes.server.core.NoteError
import com.matijasokol.notes.server.core.UserError
import com.matijasokol.notes.server.core.ValidationError
import com.matijasokol.notes.server.note.model.Note
import com.matijasokol.notes.test.fakes.UUIDProviderFake
import com.matijasokol.notes.test.models.email
import com.matijasokol.notes.test.models.nonEmpty
import com.matijasokol.notes.test.models.timestamp
import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test
import kotlin.uuid.toJavaUuid

class EnsureUserTest {

    private val uuidProvider = UUIDProviderFake()
    private val noteId = uuidProvider.generate()
    private val ownerId = uuidProvider.generate()
    private val otherUserId = uuidProvider.generate()

    private val getNoteById = mockk<GetNoteById>()
    private val getUserIdByEmail = mockk<GetUserIdByEmail>()
    private val sut = EnsureUser(getNoteById, getUserIdByEmail)

    private val email = email("owner@example.com")
    private val title = nonEmpty("Title")
    private val text = nonEmpty("Text")
    private val createdAt = timestamp()
    private val noteEntity = NoteEntity(
        id = noteId.toJavaUuid(),
        title = title.value,
        text = text.value,
        userId = ownerId.toJavaUuid(),
        createdAt = createdAt.value,
    )

    @Test
    fun `should RETURN NOTE when user owns it`() = runTest {
        coEvery { getNoteById(noteId) } returns noteEntity.right()
        coEvery { getUserIdByEmail(email) } returns ownerId.right()

        sut(email, noteId) shouldBe Note(
            id = noteId,
            title = title,
            text = text,
            userId = ownerId,
            createdAt = createdAt,
        ).right()
    }

    @Test
    fun `should RETURN IncorrectInput when another user owns note`() = runTest {
        coEvery { getNoteById(noteId) } returns noteEntity.right()
        coEvery { getUserIdByEmail(email) } returns otherUserId.right()

        sut(email, noteId) shouldBe ValidationError.IncorrectInput(
            InvalidField(field = "UserId", message = "User does not have permission to access this note"),
        ).left()
    }

    @Test
    fun `should RETURN NoteNotFoundById without looking up user when note does not exist`() = runTest {
        coEvery { getNoteById(noteId) } returns NoteError.NoteNotFoundById(noteId.toString()).left()

        sut(email, noteId) shouldBe NoteError.NoteNotFoundById(noteId.toString()).left()
        coVerify(exactly = 0) { getUserIdByEmail(any()) }
    }

    @Test
    fun `should RETURN USER LOOKUP ERROR when user lookup fails`() = runTest {
        coEvery { getNoteById(noteId) } returns noteEntity.right()
        coEvery { getUserIdByEmail(email) } returns UserError.UserNotFoundByEmail(email.value).left()

        sut(email, noteId) shouldBe UserError.UserNotFoundByEmail(email.value).left()
    }
}
