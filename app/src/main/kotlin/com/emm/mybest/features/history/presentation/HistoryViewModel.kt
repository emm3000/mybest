package com.emm.mybest.features.history.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.emm.mybest.core.datetime.AppDayClock
import com.emm.mybest.core.datetime.YearMonthValue
import com.emm.mybest.core.flow.SUBSCRIPTION_TIMEOUT_MS
import com.emm.mybest.core.flow.effectFlow
import com.emm.mybest.domain.usecase.history.GetHistoryUseCase
import com.emm.mybest.domain.usecase.history.GetLogbookUseCase
import com.emm.mybest.domain.usecase.weight.DeleteWeightByDateUseCase
import com.emm.mybest.features.history.presentation.calendar.toMarks
import com.emm.mybest.features.history.presentation.daydetail.PhotoEditor
import com.emm.mybest.features.history.presentation.daydetail.toDayDetailState
import com.emm.mybest.features.history.presentation.logbook.noteTextOf
import com.emm.mybest.features.history.presentation.logbook.toState
import com.emm.mybest.features.history.presentation.notes.NoteEditor
import kotlinx.collections.immutable.toImmutableList
import kotlinx.collections.immutable.toImmutableMap
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
class HistoryViewModel(
    private val getHistoryUseCase: GetHistoryUseCase,
    private val getLogbookUseCase: GetLogbookUseCase,
    private val deleteWeightByDate: DeleteWeightByDateUseCase,
    private val photoEditor: PhotoEditor,
    private val noteEditor: NoteEditor,
    appDayClock: AppDayClock,
) : ViewModel() {

    private val baseState = initialHistoryState(appDayClock.today())

    private val _selectedMonth = MutableStateFlow(baseState.currentMonth)
    private val _selectedDate = MutableStateFlow<LocalDate?>(null)
    private val _selectedView = MutableStateFlow(HistoryView.CALENDAR)

    private val _effect: MutableSharedFlow<HistoryEffect> = effectFlow()
    val effect: SharedFlow<HistoryEffect> = _effect.asSharedFlow()

    val state: StateFlow<HistoryState> = combine(
        _selectedMonth,
        _selectedDate,
    ) { month, selectedDate ->
        Pair(month, selectedDate)
    }.flatMapLatest { (month, _) ->
        combine(
            getHistoryUseCase(month),
            getLogbookUseCase(month),
            _selectedDate,
            _selectedView,
            noteEditor.draft,
        ) { result, logbook, date, view, noteDraft ->
            baseState.copy(
                selectedMonth = month,
                monthNavigationLabel = month.toNavigationLabel(),
                selectedDate = date,
                monthWeightCount = result.monthWeightCount,
                monthPhotoCount = result.monthPhotoCount,
                monthOutingCount = result.monthOutingCount,
                monthWonNightCount = result.monthWonNightCount,
                dayMarks = result.monthlyData.mapValues { it.value.toMarks() }.toImmutableMap(),
                dayDetail = date?.let { toDayDetailState(it, result.monthlyData[it], baseState.today) },
                selectedView = view,
                logbookDays = logbook.map { it.toState(baseState.today) }.toImmutableList(),
                noteEditor = noteDraft,
                isLoading = false,
            )
        }
    }.catch {
        emit(
            baseState.copy(
                selectedMonth = _selectedMonth.value,
                selectedDate = _selectedDate.value,
                selectedView = _selectedView.value,
                isLoading = false,
                hasLoadFailed = true,
            ),
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(SUBSCRIPTION_TIMEOUT_MS),
        initialValue = baseState.copy(isLoading = true),
    )

    fun onIntent(intent: HistoryIntent) {
        when (intent) {
            is HistoryIntent.OnMonthChange -> _selectedMonth.value = intent.newMonth
            HistoryIntent.OnDateDismiss -> _selectedDate.value = null
            is HistoryIntent.OnViewSelected -> _selectedView.value = intent.view
            is HistoryIntent.LogbookIntent -> onLogbookIntent(intent)
            is HistoryIntent.NoteIntent -> viewModelScope.launch {
                _effect.announce(noteEditor.applyIntent(intent))
            }
            is HistoryIntent.OnDeleteWeight -> viewModelScope.launch {
                deleteWeightByDate(intent.date)
            }
            is HistoryIntent.PhotoIntent -> viewModelScope.launch {
                _effect.announce(photoEditor.applyIntent(intent))
            }
        }
    }

    private fun onLogbookIntent(intent: HistoryIntent.LogbookIntent) {
        when (intent) {
            is HistoryIntent.OnDateSelected -> _selectedDate.value = intent.date
            HistoryIntent.OnWriteNoteClick -> noteEditor.openNewNote()
            is HistoryIntent.OnNoteClick -> openNote(intent.noteId)
        }
    }

    private fun openNote(noteId: Long) {
        val text = state.value.logbookDays.noteTextOf(noteId) ?: return
        noteEditor.openSavedNote(noteId, text)
    }
}

private fun initialHistoryState(today: LocalDate): HistoryState {
    val month = YearMonthValue.from(today)
    return HistoryState(
        today = today,
        currentMonth = month,
        selectedMonth = month,
        monthNavigationLabel = month.toNavigationLabel(),
    )
}

private suspend fun MutableSharedFlow<HistoryEffect>.announce(effect: HistoryEffect?) {
    if (effect != null) emit(effect)
}
