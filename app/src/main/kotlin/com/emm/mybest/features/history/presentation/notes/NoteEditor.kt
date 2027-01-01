package com.emm.mybest.features.history.presentation.notes

import com.emm.mybest.core.coroutines.attempt
import com.emm.mybest.domain.usecase.note.AddNoteUseCase
import com.emm.mybest.domain.usecase.note.DeleteNoteUseCase
import com.emm.mybest.domain.usecase.note.UpdateNoteUseCase
import com.emm.mybest.domain.validation.NoteValidationError
import com.emm.mybest.features.history.presentation.HistoryEffect
import com.emm.mybest.features.history.presentation.HistoryIntent
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex

class NoteEditor(
    private val addNoteUseCase: AddNoteUseCase,
    private val updateNoteUseCase: UpdateNoteUseCase,
    private val deleteNoteUseCase: DeleteNoteUseCase,
) {
    private val _draft = MutableStateFlow<NoteEditorState?>(null)
    val draft: StateFlow<NoteEditorState?> = _draft.asStateFlow()
    private val writeLock = Mutex()

    fun openNewNote() {
        _draft.value = NoteEditorState()
    }

    fun openSavedNote(noteId: Long, text: String) {
        _draft.value = NoteEditorState(noteId = noteId, text = text)
    }

    suspend fun applyIntent(intent: HistoryIntent.NoteIntent): HistoryEffect? = when (intent) {
        is HistoryIntent.OnNoteTextChange -> {
            _draft.update { it?.copy(text = intent.text, error = null) }
            null
        }
        HistoryIntent.OnNoteDismiss -> {
            _draft.value = null
            null
        }
        HistoryIntent.OnNoteDeleteClick -> {
            setConfirmingDelete(isConfirming = true)
            null
        }
        HistoryIntent.OnNoteDeleteDismiss -> {
            setConfirmingDelete(isConfirming = false)
            null
        }
        HistoryIntent.OnNoteSave -> writeUnlessBusy(::saveDraft)
        HistoryIntent.OnNoteDeleteConfirm -> writeUnlessBusy(::deleteNote)
    }

    private fun setConfirmingDelete(isConfirming: Boolean) {
        if (_draft.value?.isEditing != true) return
        _draft.update { it?.copy(isConfirmingDelete = isConfirming) }
    }

    private suspend fun writeUnlessBusy(write: suspend () -> HistoryEffect?): HistoryEffect? {
        if (!writeLock.tryLock()) return null
        return try {
            write()
        } finally {
            writeLock.unlock()
        }
    }

    private suspend fun saveDraft(): HistoryEffect? {
        val typed = _draft.value ?: return null
        return attempt { saveNote(typed) }.fold(
            onSuccess = { error ->
                closeUnlessRejected(error)
                null
            },
            onFailure = { HistoryEffect.NoteActionFailed },
        )
    }

    private suspend fun saveNote(typed: NoteEditorState): NoteValidationError? {
        val noteId = typed.noteId ?: return addNoteUseCase(typed.text)
        return updateNoteUseCase(noteId, typed.text)
    }

    private fun closeUnlessRejected(error: NoteValidationError?) {
        _draft.update { draft -> if (error == null) null else draft?.copy(error = error) }
    }

    private suspend fun deleteNote(): HistoryEffect? {
        val noteId = _draft.value?.noteId ?: return null
        return attempt { deleteNoteUseCase(noteId) }.fold(
            onSuccess = {
                _draft.value = null
                null
            },
            onFailure = {
                setConfirmingDelete(isConfirming = false)
                HistoryEffect.NoteActionFailed
            },
        )
    }
}
