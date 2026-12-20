package com.matijasokol.notes.list

import app.cash.turbine.test
import arrow.core.left
import arrow.core.right
import com.matijasokol.notes.NetworkError
import com.matijasokol.notes.domain.auth.AuthProvider
import com.matijasokol.notes.domain.notes.NotesRepository
import com.matijasokol.notes.domain.notes.model.Note
import com.matijasokol.notes.test.coroutines.runMainTest
import com.matijasokol.notes.test.fakes.DictionaryFake
import com.matijasokol.notes.test.fakes.UUIDProviderFake
import com.matijasokol.notes.ui.error.ErrorMapper
import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.everySuspend
import dev.mokkery.mock
import dev.mokkery.verify.VerifyMode.Companion.exactly
import dev.mokkery.verify.VerifyMode.Companion.not
import dev.mokkery.verifySuspend
import io.kotest.matchers.booleans.shouldBeFalse
import io.kotest.matchers.shouldBe
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.advanceUntilIdle
import notes.shared.generated.resources.Res
import notes.shared.generated.resources.error_network
import notes.shared.generated.resources.list_empty
import kotlin.test.Test

class NoteListViewModelTest {

    private val uuidProvider = UUIDProviderFake()
    private val noteId = uuidProvider.generateValue()
    private val newNoteId = uuidProvider.generateValue()
    private val userId = uuidProvider.generateValue()

    private val email = "user@example.com"

    private val note = Note(
        id = noteId,
        title = "Title",
        text = "Text",
        userId = userId,
        createdAt = 0L,
        waitingForDelete = false,
        waitingForUpload = false,
    )
    private val localNotes = MutableStateFlow(listOf(note))
    private val unsyncedDataExists = MutableStateFlow(false)

    private val authProvider = mock<AuthProvider> {
        everySuspend { getCurrentUserEmail() } returns email.right()
    }
    private val notesRepository = mock<NotesRepository> {
        every { observeLocalUserNotes() } returns localNotes
        every { unsyncedDataExists() } returns unsyncedDataExists
        everySuspend { getCurrentUserNotes() } returns Unit.right()
        everySuspend { syncNotes() } returns Unit
    }
    private val dictionary = DictionaryFake()

    @Test
    fun `should SHOW USER EMAIL AND SYNCED NOTES when sync succeeds`() = runMainTest {
        val sut = createSut()

        sut.state.test {
            advanceUntilIdle()
            val state = expectMostRecentItem()
            state.email shouldBe email
            state.notes shouldBe persistentListOf(note.toNoteUi())
            state.syncStatus shouldBe SyncStatus.SYNCED
            state.emptyListMessage shouldBe Res.string.list_empty.key
            state.isLoading.shouldBeFalse()
        }
        verifySuspend { notesRepository.syncNotes() }
    }

    @Test
    fun `should SHOW FAILED SYNC when notes cannot be downloaded`() = runMainTest {
        everySuspend { notesRepository.getCurrentUserNotes() } returns NetworkError.UnknownNetworkError.left()
        val sut = createSut()

        sut.state.test {
            advanceUntilIdle()
            expectMostRecentItem().syncStatus shouldBe SyncStatus.FAILED
        }
        verifySuspend(not) { notesRepository.syncNotes() }
    }

    @Test
    fun `should SHOW FAILED SYNC when unsynced data exists`() = runMainTest {
        unsyncedDataExists.value = true
        val sut = createSut()

        sut.state.test {
            advanceUntilIdle()
            expectMostRecentItem().syncStatus shouldBe SyncStatus.FAILED
        }
    }

    @Test
    fun `should SHOW NEW NOTES when local notes change`() = runMainTest {
        val sut = createSut()
        val newNote = note.copy(id = newNoteId, title = "New")

        sut.state.test {
            localNotes.value = listOf(note, newNote)
            advanceUntilIdle()
            expectMostRecentItem().notes shouldBe persistentListOf(note.toNoteUi(), newNote.toNoteUi())
        }
    }

    @Test
    fun `should NAVIGATE TO EMPTY DETAILS when FAB is clicked`() = runMainTest {
        val sut = createSut()

        sut.actions.test {
            sut.onEvent(NoteListEvent.OnFabClick)
            awaitItem() shouldBe NoteListAction.NavigateToDetails(noteId = null, title = null, text = null)
        }
    }

    @Test
    fun `should NAVIGATE TO NOTE DETAILS when note is clicked`() = runMainTest {
        val sut = createSut()

        sut.actions.test {
            sut.onEvent(NoteListEvent.OnNoteClick(note.toNoteUi()))
            awaitItem() shouldBe
                NoteListAction.NavigateToDetails(noteId = note.id, title = note.title, text = note.text)
        }
    }

    @Test
    fun `should DELETE NOTE when note is deleted`() = runMainTest {
        everySuspend { notesRepository.delete(note.id) } returns Unit.right()
        val sut = createSut()

        sut.onEvent(NoteListEvent.OnNoteDelete(note.toNoteUi()))
        advanceUntilIdle()

        verifySuspend { notesRepository.delete(note.id) }
    }

    @Test
    fun `should NAVIGATE TO AUTH when logout succeeds`() = runMainTest {
        everySuspend { authProvider.logout() } returns Unit.right()
        val sut = createSut()

        sut.actions.test {
            sut.onEvent(NoteListEvent.OnLogoutClick)
            awaitItem() shouldBe NoteListAction.NavigateToAuth
        }
    }

    @Test
    fun `should SHOW MESSAGE when logout fails`() = runMainTest {
        everySuspend { authProvider.logout() } returns NetworkError.UnknownNetworkError.left()
        val sut = createSut()

        sut.actions.test {
            sut.onEvent(NoteListEvent.OnLogoutClick)
            awaitItem() shouldBe NoteListAction.ShowMessage(Res.string.error_network.key)
        }
    }

    @Test
    fun `should DOWNLOAD AND SYNC NOTES when sync is clicked`() = runMainTest {
        val sut = createSut()

        sut.onEvent(NoteListEvent.OnSyncClick)
        advanceUntilIdle()

        verifySuspend(exactly(1)) { notesRepository.getCurrentUserNotes() }
        verifySuspend(exactly(1)) { notesRepository.syncNotes() }
    }

    private fun createSut() = NoteListViewModel(
        authProvider = authProvider,
        notesRepository = notesRepository,
        noteListUiMapper = NoteListUiMapper(dictionary),
        errorMapper = ErrorMapper(dictionary),
    )
}
