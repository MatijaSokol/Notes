package com.matijasokol.notes.list

import app.cash.turbine.test
import arrow.core.left
import arrow.core.right
import com.matijasokol.notes.NetworkError
import com.matijasokol.notes.domain.auth.AuthProvider
import com.matijasokol.notes.domain.notes.NotesRepository
import com.matijasokol.notes.domain.notes.model.Note
import com.matijasokol.notes.test.coroutines.MainDispatcherTest
import com.matijasokol.notes.test.fakes.DictionaryFake
import com.matijasokol.notes.test.fakes.UUIDProviderFake
import com.matijasokol.notes.test.models.note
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
import kotlinx.collections.immutable.toPersistentList
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import notes.shared.generated.resources.Res
import notes.shared.generated.resources.error_network
import notes.shared.generated.resources.list_empty
import kotlin.test.BeforeTest
import kotlin.test.Test

class NoteListViewModelTest : MainDispatcherTest() {

    private val uuidProvider = UUIDProviderFake()
    private val noteId = uuidProvider.generateValue()
    private val newNoteId = uuidProvider.generateValue()
    private val userId = uuidProvider.generateValue()

    private val userEmail = "user@example.com"

    private val note = note(id = noteId, userId = userId)
    private val localNotes = MutableStateFlow(listOf(note))
    private val unsyncedDataExists = MutableStateFlow(false)

    private val authProvider = mock<AuthProvider> {
        everySuspend { getCurrentUserEmail() } returns userEmail.right()
    }
    private val notesRepository = mock<NotesRepository> {
        every { observeLocalUserNotes() } returns localNotes
        every { unsyncedDataExists() } returns unsyncedDataExists
        everySuspend { getCurrentUserNotes() } returns Unit.right()
        everySuspend { syncNotes() } returns Unit
    }
    private val dictionary = DictionaryFake()

    private lateinit var sut: NoteListViewModel

    @BeforeTest
    fun setup() {
        sut = NoteListViewModel(
            authProvider = authProvider,
            notesRepository = notesRepository,
            noteListUiMapper = NoteListUiMapper(dictionary),
            errorMapper = ErrorMapper(dictionary),
        )
    }

    @Test
    fun `should SHOW USER EMAIL AND SYNCED NOTES when sync succeeds`() = runTest {
        sut.state.test {
            advanceUntilIdle()
            expectMostRecentItem().run {
                email shouldBe userEmail
                notes shouldBe persistentListOf(note.toNoteUi())
                syncStatus shouldBe SyncStatus.SYNCED
                emptyListMessage shouldBe Res.string.list_empty.key
                isLoading.shouldBeFalse()
            }
        }
        verifySuspend { notesRepository.syncNotes() }
    }

    @Test
    fun `should SHOW FAILED SYNC when notes cannot be downloaded`() = runTest {
        everySuspend { notesRepository.getCurrentUserNotes() } returns NetworkError.UnknownNetworkError.left()

        sut.state.test {
            advanceUntilIdle()
            expectMostRecentItem().syncStatus shouldBe SyncStatus.FAILED
        }
        verifySuspend(not) { notesRepository.syncNotes() }
    }

    @Test
    fun `should SHOW NEW NOTES when local notes change`() = runTest {
        val newNote = note.copy(id = newNoteId, title = "New")
        val updatedList = listOf(note, newNote)

        sut.state.test {
            localNotes.update { updatedList }
            advanceUntilIdle()
            expectMostRecentItem().notes shouldBe updatedList.map(Note::toNoteUi).toPersistentList()
        }
    }

    @Test
    fun `should NAVIGATE TO AUTH when logout succeeds`() = runTest {
        everySuspend { authProvider.logout() } returns Unit.right()

        sut.actions.test {
            sut.onEvent(NoteListEvent.OnLogoutClick)
            awaitItem() shouldBe NoteListAction.NavigateToAuth
        }
    }

    @Test
    fun `should SHOW MESSAGE when logout fails`() = runTest {
        everySuspend { authProvider.logout() } returns NetworkError.UnknownNetworkError.left()

        sut.actions.test {
            sut.onEvent(NoteListEvent.OnLogoutClick)
            awaitItem() shouldBe NoteListAction.ShowMessage(Res.string.error_network.key)
        }
    }

    @Test
    fun `should DOWNLOAD AND SYNC NOTES when sync is clicked`() = runTest {
        sut.onEvent(NoteListEvent.OnSyncClick)
        advanceUntilIdle()

        verifySuspend(exactly(1)) { notesRepository.getCurrentUserNotes() }
        verifySuspend(exactly(1)) { notesRepository.syncNotes() }
    }
}
