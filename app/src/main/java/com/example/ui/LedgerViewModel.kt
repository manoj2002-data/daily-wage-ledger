package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.WorkEntryEntity
import com.example.data.cloud.CloudLedgerRepository
import com.example.data.cloud.CloudSqftEntry
import com.example.domain.DateUtils
import com.example.domain.WageCalculation
import com.example.domain.WageCalculator
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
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
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentHashMap

enum class FilterMode {
    ALL,
    MONTH,
    DATE,
}

data class FormSuggestions(
    val drivers: List<String> = emptyList(),
    val vehicleNumbers: List<String> = emptyList(),
    val loadingPlaces: List<String> = emptyList(),
    val shopNames: List<String> = emptyList(),
    val unloadingPlaces: List<String> = emptyList(),
    val materials: List<String> = emptyList(),
)

data class FormErrors(
    val sqft: Boolean = false,
    val place: Boolean = false,
    val people: Boolean = false,
)

data class WorkFormState(
    val editingEntryId: Long? = null,
    val editingCreatedAt: Long? = null,
    val date: String = DateUtils.todayIso(),
    val driverName: String = "",
    val vehicleNumber: String = "",
    val sqftInput: String = "",
    val loadingPlace: String = "",
    val shopName: String = "",
    val unloadingPlace: String = "",
    val peopleInput: String = "1",
    val errors: FormErrors = FormErrors(),
    val isExpanded: Boolean = true,
) {
    val isEditing: Boolean get() = editingEntryId != null

    val parsedSqft: Double
        get() = sqftInput.trim().toDoubleOrNull() ?: 0.0

    val parsedPeople: Int
        get() = peopleInput.trim().toIntOrNull() ?: 1

    val calculation: WageCalculation
        get() = WageCalculator.calculate(
            sqft = parsedSqft,
            loadingPlace = loadingPlace,
            unloadingPlace = unloadingPlace,
            numberOfPeople = parsedPeople,
        )
}

data class LedgerSummary(
    val totalEntries: Int = 0,
    val totalSqft: Double = 0.0,
    val totalAmount: Double = 0.0,
)

data class FilterState(
    val mode: FilterMode = FilterMode.ALL,
    val selectedMonth: String = DateUtils.currentMonthIso(),
    val selectedDate: String = DateUtils.todayIso(),
) {
    val label: String
        get() = when (mode) {
            FilterMode.ALL -> "All Entries"
            FilterMode.MONTH -> DateUtils.formatMonthDisplay(selectedMonth)
            FilterMode.DATE -> selectedDate
        }
}

sealed interface LedgerEvent {
    data object EntrySaved : LedgerEvent
    data object EntryUpdated : LedgerEvent
    data class EntryDeleted(val entry: WorkEntryEntity) : LedgerEvent
    data class SyncError(val message: String) : LedgerEvent
}

data class LedgerUiState(
    val form: WorkFormState = WorkFormState(),
    val filter: FilterState = FilterState(),
    val allEntries: List<WorkEntryEntity> = emptyList(),
    val allEntriesCount: Int = 0,
    val filteredEntries: List<WorkEntryEntity> = emptyList(),
    val createdByMap: Map<Long, String> = emptyMap(),
    val summary: LedgerSummary = LedgerSummary(),
    val pendingDelete: WorkEntryEntity? = null,
    val isLoading: Boolean = true,
    val syncError: String? = null,
)

internal fun stableRowId(docId: String): Long {
    var h = 1125899906842597L
    for (ch in docId) {
        h = 31L * h + ch.code
    }
    return (h and Long.MAX_VALUE).let { if (it == 0L) 1L else it }
}

private data class CloudSnapshotState<T>(
    val entries: List<T> = emptyList(),
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
)

@OptIn(ExperimentalCoroutinesApi::class)
class LedgerViewModel(
    private val cloudRepository: CloudLedgerRepository,
    private val teamCodeFlow: StateFlow<String>,
) : ViewModel() {

    private val _form = MutableStateFlow(WorkFormState())
    private val _filter = MutableStateFlow(FilterState())
    private val _pendingDelete = MutableStateFlow<WorkEntryEntity?>(null)

    private val rowIdToDocId = ConcurrentHashMap<Long, String>()

    private val _events = MutableSharedFlow<LedgerEvent>(extraBufferCapacity = 4)
    val events: SharedFlow<LedgerEvent> = _events.asSharedFlow()

    private val cloudEntriesFlow = teamCodeFlow.flatMapLatest { teamCode ->
        rowIdToDocId.clear()
        cloudRepository.observeSqftEntries(teamCode)
            .map<List<CloudSqftEntry>, CloudSnapshotState<CloudSqftEntry>> { list ->
                CloudSnapshotState(entries = list, isLoading = false, errorMessage = null)
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                emit(
                    CloudSnapshotState(
                        entries = emptyList(),
                        isLoading = false,
                        errorMessage = rootError.message ?: "Failed to sync Sq.ft sheet",
                    )
                )
            }
    }

    val uiState: StateFlow<LedgerUiState> = combine(
        cloudEntriesFlow,
        _form,
        _filter,
        _pendingDelete,
    ) { snapshot, form, filter, pendingDelete ->
        val createdByMap = LinkedHashMap<Long, String>()
        val allEntries = snapshot.entries.map { cloud ->
            val rowId = stableRowId(cloud.id)
            rowIdToDocId[rowId] = cloud.id
            if (cloud.createdBy.isNotBlank()) {
                createdByMap[rowId] = cloud.createdBy
            }
            cloud.toLocalEntity(rowId)
        }

        val filtered = when (filter.mode) {
            FilterMode.ALL -> allEntries
            FilterMode.MONTH -> allEntries.filter { it.date.startsWith(filter.selectedMonth) }
            FilterMode.DATE -> allEntries.filter { it.date == filter.selectedDate }
        }

        val summary = LedgerSummary(
            totalEntries = filtered.size,
            totalSqft = filtered.sumOf { it.sqftLoad },
            totalAmount = filtered.sumOf { it.totalAmount },
        )

        LedgerUiState(
            form = form,
            filter = filter,
            allEntries = allEntries,
            allEntriesCount = allEntries.size,
            filteredEntries = filtered,
            createdByMap = createdByMap,
            summary = summary,
            pendingDelete = pendingDelete,
            isLoading = snapshot.isLoading,
            syncError = snapshot.errorMessage,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = LedgerUiState(),
    )

    fun toggleFormExpanded() {
        _form.update { it.copy(isExpanded = !it.isExpanded) }
    }

    fun startEdit(entry: WorkEntryEntity) {
        _form.value = WorkFormState(
            editingEntryId = entry.id,
            editingCreatedAt = entry.createdAt,
            date = entry.date,
            driverName = entry.driverName,
            vehicleNumber = entry.vehicleNumber,
            sqftInput = WageCalculator.formatPlainDecimal(entry.sqftLoad),
            loadingPlace = entry.loadingPlace,
            shopName = entry.shopName,
            unloadingPlace = entry.unloadingPlace,
            peopleInput = entry.numberOfPeople.toString(),
            isExpanded = true,
        )
    }

    fun cancelEdit() {
        _form.update { current ->
            WorkFormState(
                date = DateUtils.todayIso(),
                isExpanded = current.isExpanded,
            )
        }
    }

    fun onDateChange(isoDate: String) {
        _form.update { it.copy(date = isoDate) }
    }

    fun onDriverNameChange(value: String) {
        _form.update { it.copy(driverName = value) }
    }

    fun onVehicleNumberChange(value: String) {
        _form.update { it.copy(vehicleNumber = value.uppercase().take(40)) }
    }

    fun onSqftChange(value: String) {
        val cleaned = filterDecimalInput(value)
        _form.update { it.copy(sqftInput = cleaned, errors = it.errors.copy(sqft = false)) }
    }

    fun onLoadingPlaceChange(value: String) {
        _form.update { it.copy(loadingPlace = value, errors = it.errors.copy(place = false)) }
    }

    fun onShopNameChange(value: String) {
        _form.update { it.copy(shopName = value) }
    }

    fun onUnloadingPlaceChange(value: String) {
        _form.update { it.copy(unloadingPlace = value, errors = it.errors.copy(place = false)) }
    }

    fun onPeopleChange(value: String) {
        val digits = value.filter { it.isDigit() }.take(3)
        _form.update { it.copy(peopleInput = digits, errors = it.errors.copy(people = false)) }
    }

    fun incrementPeople() {
        _form.update { state ->
            val next = (state.peopleInput.toIntOrNull() ?: 0) + 1
            state.copy(
                peopleInput = next.coerceIn(1, 999).toString(),
                errors = state.errors.copy(people = false),
            )
        }
    }

    fun decrementPeople() {
        _form.update { state ->
            val current = state.peopleInput.toIntOrNull() ?: 1
            val next = (current - 1).coerceAtLeast(1)
            state.copy(
                peopleInput = next.toString(),
                errors = state.errors.copy(people = false),
            )
        }
    }

    fun clearForm() {
        _form.update { current ->
            WorkFormState(
                date = current.date,
                isExpanded = current.isExpanded,
            )
        }
    }

    fun saveEntry() {
        val state = _form.value
        val sqft = state.sqftInput.trim().toDoubleOrNull() ?: 0.0
        val hasLoading = state.loadingPlace.trim().isNotEmpty()
        val hasUnloading = state.unloadingPlace.trim().isNotEmpty()
        val people = state.peopleInput.trim().toIntOrNull() ?: 0

        val sqftInvalid = !sqft.isFinite() || sqft <= 0.0
        val placeInvalid = !hasLoading && !hasUnloading
        val peopleInvalid = people < 1

        if (sqftInvalid || placeInvalid || peopleInvalid) {
            _form.update {
                it.copy(
                    errors = FormErrors(
                        sqft = sqftInvalid,
                        place = placeInvalid,
                        people = peopleInvalid,
                    )
                )
            }
            return
        }

        val calc = WageCalculator.calculate(
            sqft = sqft,
            loadingPlace = state.loadingPlace,
            unloadingPlace = state.unloadingPlace,
            numberOfPeople = people,
        )

        val editingId = state.editingEntryId
        val isUpdating = editingId != null
        val entity = WorkEntryEntity(
            id = editingId ?: 0L,
            date = state.date,
            driverName = state.driverName.trim(),
            vehicleNumber = state.vehicleNumber.trim().uppercase().take(40),
            sqftLoad = sqft,
            loadingPlace = state.loadingPlace.trim(),
            shopName = state.shopName.trim(),
            unloadingPlace = state.unloadingPlace.trim(),
            ratePerSqft = calc.ratePerSqft,
            totalAmount = calc.totalAmount,
            numberOfPeople = people,
            perPersonWage = calc.perPersonWage,
            createdAt = state.editingCreatedAt ?: System.currentTimeMillis(),
        )

        val teamCode = teamCodeFlow.value
        viewModelScope.launch {
            val result = if (isUpdating) {
                val docId = rowIdToDocId[editingId]
                if (docId.isNullOrBlank()) {
                    Result.failure(IllegalStateException("Entry no longer exists in cloud"))
                } else {
                    cloudRepository.updateSqftEntry(teamCode, docId, entity)
                }
            } else {
                cloudRepository.addSqftEntry(teamCode, entity)
            }

            result.onSuccess {
                _form.update {
                    WorkFormState(
                        date = if (isUpdating) DateUtils.todayIso() else state.date,
                        isExpanded = it.isExpanded,
                    )
                }
                _events.tryEmit(if (isUpdating) LedgerEvent.EntryUpdated else LedgerEvent.EntrySaved)
            }.onFailure { err ->
                _events.tryEmit(LedgerEvent.SyncError(err.localizedMessage ?: "Failed to save entry"))
            }
        }
    }

    fun restoreEntries(entries: List<WorkEntryEntity>) {
        if (entries.isEmpty()) return
        val teamCode = teamCodeFlow.value
        viewModelScope.launch {
            cloudRepository.uploadLocalEntriesBatch(
                teamCode = teamCode,
                sqftEntries = entries,
                tonEntries = emptyList(),
                slabEntries = emptyList(),
            ).onFailure { err ->
                _events.tryEmit(LedgerEvent.SyncError(err.localizedMessage ?: "Restore failed"))
            }
        }
    }

    fun requestDelete(entry: WorkEntryEntity) {
        _pendingDelete.value = entry
    }

    fun cancelDelete() {
        _pendingDelete.value = null
    }

    fun confirmDelete() {
        val entry = _pendingDelete.value ?: return
        _pendingDelete.value = null
        val docId = rowIdToDocId[entry.id] ?: return
        val teamCode = teamCodeFlow.value
        viewModelScope.launch {
            cloudRepository.deleteSqftEntry(teamCode, docId)
                .onSuccess {
                    if (_form.value.editingEntryId == entry.id) {
                        cancelEdit()
                    }
                    _events.tryEmit(LedgerEvent.EntryDeleted(entry))
                }
                .onFailure { err ->
                    _events.tryEmit(LedgerEvent.SyncError(err.localizedMessage ?: "Delete failed"))
                }
        }
    }

    fun undoDelete(entry: WorkEntryEntity) {
        val teamCode = teamCodeFlow.value
        viewModelScope.launch {
            cloudRepository.addSqftEntry(teamCode, entry)
                .onFailure { err ->
                    _events.tryEmit(LedgerEvent.SyncError(err.localizedMessage ?: "Undo failed"))
                }
        }
    }

    fun setFilterMode(mode: FilterMode) {
        _filter.update { it.copy(mode = mode) }
    }

    fun setFilterMonth(isoMonth: String) {
        _filter.update { it.copy(mode = FilterMode.MONTH, selectedMonth = isoMonth) }
    }

    fun shiftFilterMonth(delta: Int) {
        _filter.update {
            it.copy(
                mode = FilterMode.MONTH,
                selectedMonth = DateUtils.shiftIsoMonth(it.selectedMonth, delta),
            )
        }
    }

    fun setFilterDate(isoDate: String) {
        _filter.update { it.copy(mode = FilterMode.DATE, selectedDate = isoDate) }
    }

    fun shiftFilterDate(delta: Int) {
        _filter.update {
            it.copy(
                mode = FilterMode.DATE,
                selectedDate = DateUtils.shiftIsoDate(it.selectedDate, delta),
            )
        }
    }

    fun clearFilter() {
        _filter.update { it.copy(mode = FilterMode.ALL) }
    }

    private fun filterDecimalInput(input: String): String {
        val filtered = input.filter { it.isDigit() || it == '.' }
        val firstDot = filtered.indexOf('.')
        if (firstDot == -1) return filtered.take(10)
        val intPart = filtered.substring(0, firstDot).take(8)
        val decPart = filtered.substring(firstDot + 1).replace(".", "").take(2)
        return "$intPart.$decPart"
    }
}

class LedgerViewModelFactory(
    private val cloudRepository: CloudLedgerRepository,
    private val teamCodeFlow: StateFlow<String>,
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(LedgerViewModel::class.java)) {
            return LedgerViewModel(cloudRepository, teamCodeFlow) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}
