package com.matijasokol.notes.details

import app.cash.turbine.test
import arrow.core.left
import arrow.core.right
import com.matijasokol.notes.DatabaseError
import com.matijasokol.notes.domain.notes.NotesRepository
import com.matijasokol.notes.navigation.Destination
import com.matijasokol.notes.test.coroutines.MainDispatcherTest
import com.matijasokol.notes.test.fakes.DictionaryFake
import com.matijasokol.notes.test.fakes.UUIDProviderFake
import com.matijasokol.notes.test.models.note
import com.matijasokol.notes.ui.error.ErrorMapper
import dev.mokkery.answering.returns
import dev.mokkery.everySuspend
import dev.mokkery.matcher.any
import dev.mokkery.matcher.matches
import dev.mokkery.mock
import dev.mokkery.verify.VerifyMode.Companion.not
import dev.mokkery.verifySuspend
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import notes.shared.generated.resources.Res
import notes.shared.generated.resources.details_title_label
import notes.shared.generated.resources.error_generic
import notes.shared.generated.resources.error_incorrect_input
import kotlin.test.BeforeTest
import kotlin.test.Test

class NoteDetailsViewModelTest : MainDispatcherTest() {

    private val uuidProvider = UUIDProviderFake()
    private val newNoteId = uuidProvider.generateValue()
    private val existingNoteId = uuidProvider.generateValue()
    private val userId = uuidProvider.generateValue()

    private val existingNote = note(id = existingNoteId, userId = userId)

    private val notesRepository = mock<NotesRepository>()
    private val dictionary = DictionaryFake()

    private lateinit var sut: NoteDetailsViewModel

    @BeforeTest
    fun setup() {
        sut = createSut()
    }

    @Test
    fun `should START WITH NOTE FROM ROUTE when screen opens`() = runTest {
        val sut = createSut(noteId = existingNote.id, title = existingNote.title, text = existingNote.text)

        sut.state.test {
            advanceUntilIdle()
            expectMostRecentItem() shouldBe NoteDetailsState(
                noteId = existingNote.id,
                title = existingNote.title,
                text = existingNote.text,
                saveActive = false,
                titleLabel = Res.string.details_title_label.key,
            )
        }
    }

    @Test
    fun `should CREATE NOTE AND NAVIGATE TO LIST when new note is saved`() = runTest {
        everySuspend { notesRepository.create(any()) } returns existingNote.right()

        sut.actions.test {
            sut.onEvent(NoteDetailsEvent.OnSaveClick(title = existingNote.title, text = existingNote.text))
            awaitItem() shouldBe NoteDetailsAction.NavigateToList
        }
        verifySuspend {
            notesRepository.create(
                matches { note ->
                    note.id == newNoteId &&
                        note.title == existingNote.title &&
                        note.text == existingNote.text
                },
            )
        }
    }

    @Test
    fun `should UPDATE NOTE AND NAVIGATE TO LIST when existing note is saved`() = runTest {
        val updatedNote = existingNote.copy(title = "New title", text = "New text")
        everySuspend { notesRepository.getNoteById(existingNote.id) } returns existingNote.right()
        everySuspend { notesRepository.update(updatedNote) } returns updatedNote.right()
        val sut = createSut(noteId = existingNote.id, title = existingNote.title, text = existingNote.text)

        sut.actions.test {
            sut.onEvent(NoteDetailsEvent.OnSaveClick(title = updatedNote.title, text = updatedNote.text))
            awaitItem() shouldBe NoteDetailsAction.NavigateToList
        }
        verifySuspend { notesRepository.update(updatedNote) }
    }

    @Test
    fun `should SHOW ERROR without saving when title is empty`() = runTest {
        sut.actions.test {
            sut.onEvent(NoteDetailsEvent.OnSaveClick(title = "", text = existingNote.text))
            awaitItem() shouldBe NoteDetailsAction.ShowMessage(Res.string.error_incorrect_input.key)
        }
        verifySuspend(not) { notesRepository.create(any()) }
    }

    @Test
    fun `should SHOW ERROR when saving fails`() = runTest {
        everySuspend { notesRepository.create(any()) } returns DatabaseError.GenericError.left()

        sut.actions.test {
            sut.onEvent(NoteDetailsEvent.OnSaveClick(title = existingNote.title, text = existingNote.text))
            awaitItem() shouldBe NoteDetailsAction.ShowMessage(Res.string.error_generic.key)
        }
    }

    private fun createSut(
        noteId: String? = null,
        title: String? = null,
        text: String? = null,
    ) = NoteDetailsViewModel(
        destination = Destination.Details(title = title, noteId = noteId, text = text),
        noteDetailsUiMapper = NoteDetailsUiMapper(dictionary),
        notesRepository = notesRepository,
        uuidProvider = UUIDProviderFake(),
        errorMapper = ErrorMapper(dictionary),
    )
}
