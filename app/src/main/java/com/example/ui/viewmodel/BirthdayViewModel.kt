package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ai.AiParseResult
import com.example.data.ai.BirthdayAiProcessor
import com.example.data.ai.ClarificationOption
import com.example.data.ai.ExtractedBirthday
import com.example.data.ai.ExtractionState
import com.example.data.db.AppDatabase
import com.example.data.model.Birthday
import com.example.data.repository.BirthdayRepository
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

enum class BirthdaySortOrder(val displayName: String) {
    NEXT_UPCOMING("Next Upcoming"),
    NAME_ASC("Name (A to Z)"),
    NAME_DESC("Name (Z to A)"),
    MONTH_ORDER("Calendar (Jan-Dec)"),
    AGE_ORDER("Age / Year")
}

enum class BirthdayFilter(val displayName: String) {
    ALL("All"),
    UPCOMING_30("Next 30 Days"),
    THIS_MONTH("This Month"),
    REMINDERS_ON("Reminders On"),
    REMINDERS_OFF("Reminders Off")
}

data class DuplicateAlert(
    val candidate: Birthday,
    val existingMatch: Birthday
)

sealed class UiEvent {
    data class ShowSnackbar(val message: String, val actionLabel: String? = null, val action: (() -> Unit)? = null) : UiEvent()
    data class ShowToast(val message: String) : UiEvent()
}

class BirthdayViewModel(application: Application) : AndroidViewModel(application) {

    private val database = AppDatabase.getDatabase(application)
    private val repository = BirthdayRepository(database.birthdayDao())
    private val aiProcessor = BirthdayAiProcessor()

    val allActiveBirthdays: StateFlow<List<Birthday>> = repository.activeBirthdays
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recycleBinBirthdays: StateFlow<List<Birthday>> = repository.recycleBinBirthdays
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedFilter = MutableStateFlow(BirthdayFilter.ALL)
    val selectedFilter: StateFlow<BirthdayFilter> = _selectedFilter.asStateFlow()

    private val _selectedMonthFilter = MutableStateFlow<Int?>(null) // 1-12 or null
    val selectedMonthFilter: StateFlow<Int?> = _selectedMonthFilter.asStateFlow()

    private val _sortOrder = MutableStateFlow(BirthdaySortOrder.NEXT_UPCOMING)
    val sortOrder: StateFlow<BirthdaySortOrder> = _sortOrder.asStateFlow()

    // AI & Batch Extraction states
    private val _isAiProcessing = MutableStateFlow(false)
    val isAiProcessing: StateFlow<Boolean> = _isAiProcessing.asStateFlow()

    private val _activeParseResult = MutableStateFlow<AiParseResult?>(null)
    val activeParseResult: StateFlow<AiParseResult?> = _activeParseResult.asStateFlow()

    private val _activeClarificationItem = MutableStateFlow<ExtractedBirthday?>(null)
    val activeClarificationItem: StateFlow<ExtractedBirthday?> = _activeClarificationItem.asStateFlow()

    private val _duplicateAlert = MutableStateFlow<DuplicateAlert?>(null)
    val duplicateAlert: StateFlow<DuplicateAlert?> = _duplicateAlert.asStateFlow()

    private val _editingBirthday = MutableStateFlow<Birthday?>(null)
    val editingBirthday: StateFlow<Birthday?> = _editingBirthday.asStateFlow()

    private val _uiEvents = MutableSharedFlow<UiEvent>()
    val uiEvents: SharedFlow<UiEvent> = _uiEvents.asSharedFlow()

    private var recentlyDeletedBirthday: Birthday? = null

    // Filtered and sorted birthday list
    val displayedBirthdays: StateFlow<List<Birthday>> = combine(
        allActiveBirthdays,
        _searchQuery,
        _selectedFilter,
        _selectedMonthFilter,
        _sortOrder
    ) { birthdays, query, filter, monthFilter, sort ->
        val today = LocalDate.now()

        val filtered = birthdays.filter { b ->
            val matchesQuery = query.isBlank() ||
                    b.name.contains(query, ignoreCase = true) ||
                    b.relationship.contains(query, ignoreCase = true) ||
                    b.notes.contains(query, ignoreCase = true)

            val matchesFilter = when (filter) {
                BirthdayFilter.ALL -> true
                BirthdayFilter.UPCOMING_30 -> b.daysUntilBirthday(today) <= 30
                BirthdayFilter.THIS_MONTH -> b.birthMonth == today.monthValue
                BirthdayFilter.REMINDERS_ON -> b.isReminderEnabled
                BirthdayFilter.REMINDERS_OFF -> !b.isReminderEnabled
            }

            val matchesMonth = monthFilter == null || b.birthMonth == monthFilter

            matchesQuery && matchesFilter && matchesMonth
        }

        when (sort) {
            BirthdaySortOrder.NEXT_UPCOMING -> filtered.sortedBy { it.daysUntilBirthday(today) }
            BirthdaySortOrder.NAME_ASC -> filtered.sortedBy { it.name.lowercase() }
            BirthdaySortOrder.NAME_DESC -> filtered.sortedByDescending { it.name.lowercase() }
            BirthdaySortOrder.MONTH_ORDER -> filtered.sortedWith(compareBy({ it.birthMonth }, { it.birthDay }))
            BirthdaySortOrder.AGE_ORDER -> filtered.sortedByDescending { it.birthYear ?: 0 }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setFilter(filter: BirthdayFilter) {
        _selectedFilter.value = filter
    }

    fun setMonthFilter(month: Int?) {
        _selectedMonthFilter.value = month
    }

    fun setSortOrder(order: BirthdaySortOrder) {
        _sortOrder.value = order
    }

    fun setEditingBirthday(birthday: Birthday?) {
        _editingBirthday.value = birthday
    }

    fun clearDuplicateAlert() {
        _duplicateAlert.value = null
    }

    fun clearParseResult() {
        _activeParseResult.value = null
        _activeClarificationItem.value = null
    }

    fun openClarificationForItem(item: ExtractedBirthday) {
        _activeClarificationItem.value = item
    }

    fun dismissClarification() {
        _activeClarificationItem.value = null
    }

    /**
     * AI natural language parser trigger (handles large messy lists & single inputs)
     */
    fun processNaturalLanguageInput(prompt: String) {
        viewModelScope.launch {
            _isAiProcessing.value = true
            val result = aiProcessor.processInput(prompt, allActiveBirthdays.value)
            _isAiProcessing.value = false

            if (result.error != null) {
                _uiEvents.emit(UiEvent.ShowSnackbar(result.error))
                return@launch
            }

            if (result.items.isEmpty()) {
                _uiEvents.emit(UiEvent.ShowSnackbar("Could not detect any birthdays. Please check your text format."))
                return@launch
            }

            _activeParseResult.value = result
        }
    }

    /**
     * Unified Clarification Resolver
     */
    fun resolveClarification(
        resolvedName: String,
        chosenOption: ClarificationOption?,
        customMonth: Int?,
        customDay: Int?,
        customYear: Int?
    ) {
        val currentItem = _activeClarificationItem.value ?: return
        val currentResult = _activeParseResult.value ?: return

        val resolvedItem = aiProcessor.resolveUnifiedClarification(
            extracted = currentItem,
            resolvedName = resolvedName,
            chosenOption = chosenOption,
            customMonth = customMonth,
            customDay = customDay,
            customYear = customYear
        )

        val updatedItems = currentResult.items.map {
            if (it.tempId == currentItem.tempId) resolvedItem else it
        }

        // Re-check duplicates after resolving
        aiProcessor.checkDuplicates(updatedItems, allActiveBirthdays.value)

        _activeParseResult.value = currentResult.copy(items = updatedItems)
        _activeClarificationItem.value = null

        viewModelScope.launch {
            _uiEvents.emit(UiEvent.ShowSnackbar("Clarified entry for ${resolvedItem.name}."))
        }
    }

    fun removeExtractedCandidate(item: ExtractedBirthday) {
        val currentResult = _activeParseResult.value ?: return
        val updated = currentResult.items.filter { it.tempId != item.tempId }
        _activeParseResult.value = currentResult.copy(items = updated)
    }

    /**
     * Saves only the ready & unambiguous entries from the batch import.
     * Does NOT block valid records when others need clarification.
     */
    fun saveReadyEntries() {
        val currentResult = _activeParseResult.value ?: return
        val readyItems = currentResult.items.filter { it.state == ExtractionState.READY && !it.needsClarification }

        if (readyItems.isEmpty()) {
            viewModelScope.launch {
                _uiEvents.emit(UiEvent.ShowSnackbar("No ready entries to save. Please resolve clarifications first."))
            }
            return
        }

        viewModelScope.launch {
            val toInsert = readyItems.map { it.toBirthday() }
            repository.insertAll(toInsert)
            val count = toInsert.size

            // Retain unready items in the review session
            val remaining = currentResult.items.filterNot { item -> readyItems.any { it.tempId == item.tempId } }

            if (remaining.isEmpty()) {
                clearParseResult()
                _uiEvents.emit(UiEvent.ShowSnackbar("All $count birthdays saved successfully!"))
            } else {
                _activeParseResult.value = currentResult.copy(items = remaining)
                _uiEvents.emit(UiEvent.ShowSnackbar("$count ready birthdays saved! ${remaining.size} remaining for review."))
            }
        }
    }

    /**
     * Add or update a single birthday with duplicate check
     */
    fun saveBirthday(birthday: Birthday, forceDuplicate: Boolean = false) {
        viewModelScope.launch {
            if (!forceDuplicate && birthday.id == 0L) {
                val existing = allActiveBirthdays.value.firstOrNull {
                    it.name.equals(birthday.name, ignoreCase = true) &&
                            it.birthMonth == birthday.birthMonth &&
                            it.birthDay == birthday.birthDay
                }
                if (existing != null) {
                    _duplicateAlert.value = DuplicateAlert(candidate = birthday, existingMatch = existing)
                    return@launch
                }
            }

            if (birthday.id == 0L) {
                repository.insertBirthday(birthday)
                _uiEvents.emit(UiEvent.ShowSnackbar("${birthday.name}'s birthday added!"))
            } else {
                repository.updateBirthday(birthday)
                _uiEvents.emit(UiEvent.ShowSnackbar("${birthday.name}'s birthday updated!"))
            }
            _editingBirthday.value = null
            _duplicateAlert.value = null
        }
    }

    fun toggleReminder(id: Long, isEnabled: Boolean) {
        viewModelScope.launch {
            repository.setReminderEnabled(id, isEnabled)
        }
    }

    fun moveToRecycleBin(birthday: Birthday) {
        viewModelScope.launch {
            recentlyDeletedBirthday = birthday
            repository.moveToRecycleBin(birthday.id)
            _uiEvents.emit(
                UiEvent.ShowSnackbar(
                    message = "${birthday.name} moved to Recycle Bin",
                    actionLabel = "Undo",
                    action = { undoDelete() }
                )
            )
        }
    }

    fun undoDelete() {
        val lastDeleted = recentlyDeletedBirthday ?: return
        viewModelScope.launch {
            repository.restoreFromRecycleBin(lastDeleted.id)
            recentlyDeletedBirthday = null
            _uiEvents.emit(UiEvent.ShowSnackbar("${lastDeleted.name} restored!"))
        }
    }

    fun moveAllToRecycleBin() {
        viewModelScope.launch {
            val count = allActiveBirthdays.value.size
            repository.moveAllToRecycleBin()
            _uiEvents.emit(UiEvent.ShowSnackbar("$count birthdays moved to Recycle Bin."))
        }
    }

    fun restoreFromRecycleBin(id: Long) {
        viewModelScope.launch {
            repository.restoreFromRecycleBin(id)
            _uiEvents.emit(UiEvent.ShowSnackbar("Birthday restored!"))
        }
    }

    fun restoreMultiple(ids: List<Long>) {
        viewModelScope.launch {
            repository.restoreMultiple(ids)
            _uiEvents.emit(UiEvent.ShowSnackbar("${ids.size} birthdays restored!"))
        }
    }

    fun deletePermanently(id: Long) {
        viewModelScope.launch {
            repository.deletePermanently(id)
            _uiEvents.emit(UiEvent.ShowSnackbar("Permanently deleted."))
        }
    }

    fun deleteMultiplePermanently(ids: List<Long>) {
        viewModelScope.launch {
            repository.deleteMultiplePermanently(ids)
            _uiEvents.emit(UiEvent.ShowSnackbar("${ids.size} birthdays permanently deleted."))
        }
    }

    fun emptyRecycleBin() {
        viewModelScope.launch {
            repository.emptyRecycleBin()
            _uiEvents.emit(UiEvent.ShowSnackbar("Recycle Bin emptied."))
        }
    }

    fun importBirthdays(birthdays: List<Birthday>) {
        viewModelScope.launch {
            repository.insertAll(birthdays)
            _uiEvents.emit(UiEvent.ShowSnackbar("Successfully imported ${birthdays.size} birthdays!"))
        }
    }
}
