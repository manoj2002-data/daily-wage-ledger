package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.TonEntryEntity
import com.example.data.cloud.CloudLedgerRepository
import com.example.data.cloud.CloudTonEntry
import com.example.domain.DateUtils
import com.example.domain.TonWageCalculation
import com.example.domain.TonWageCalculator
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

data class TonFormErrors(
    val weight: Boolean = false,
    val rate: Boolean = false,
    val people: Boolean = false,
)

data class TonFormState(
    val editingEntryId: Long? = null,
    val editingCreatedAt: Long? = null,
    val date: String = DateUtils.todayIso(),
    val driverName: String = "",
    val vehicleNumber: String = "",
    val weightInput: String = "",
    val rateInput: String = "",
    val loadingPlace: String = "",
    val shopName: String = "",
    val unloadingPlace: String = "",
    val peopleInput: String = "1",
    val errors: TonFormErrors = TonFormErrors(),
    val isExpanded: Boolean = true,
) {
    val isEditing: Boolean get() = editingEntryId != null

    val parsedWeight: Double
        get() = weightInput.trim().toDoubleOrNull() ?: 0.0

    val parsedRate: Double
        get() = rateInput.trim().toDoubleOrNull() ?: 0.0

    val parsedPeople: Int
        get() = peopleInput.trim().toIntOrNull() ?: 1

    val calculation: TonWageCalculation
        get() = TonWageCalculator.calculate(
            weightTons = parsedWeight,
            ratePerTon = parsedRate,
            numberOfPeople = parsedPeople,
        )
}

data class TonLedgerSummary(
    val totalEntries: Int = 0,
    val totalTons: Double = 0.0,
    val totalAmount: Double = 0.0,
)

sealed interface TonLedgerEvent {
    data object EntrySaved : TonLedgerEvent
    data object EntryUpdated : TonLedgerEvent
    data class EntryDeleted(val entry: TonEntryEntity) : TonLedgerEvent
    data class SyncError(val message: String) : TonLedgerEvent
}

data class TonLedgerUiState(
    val form: TonFormState = TonFormState(),
    val filter: FilterState = FilterState(),
    val allEntries: List<TonEntryEntity> = emptyList(),
    val allEntriesCount: Int = 0,
    val filteredEntries: List<TonEntryEntity> = emptyList(),
    val createdByMap: Map<Long, String> = emptyMap(),
    val summary: TonLedgerSummary = TonLedgerSummary(),
    val pendingDelete: TonEntryEntity? = null,
    val isLoading: Boolean = true,
    val syncError: String? = null,
)

private data class TonCloudState(
    val entries: List<CloudTonEntry> = emptyList(),
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
)

@OptIn(ExperimentalCoroutinesApi::class)
class TonLedgerViewModel(
    private val cloudRepository: CloudLedgerRepository,
    private val teamCodeFlow: StateFlow<String>,
) : ViewModel() {

    private val _form = MutableStateFlow(TonFormState())
    private val _filter = MutableStateFlow(FilterState())
    private val _pendingDelete = MutableStateFlow<TonEntryEntity?>(null)

    private val rowIdToDocId = ConcurrentHashMap<Long, String>()

    private val _events = MutableSharedFlow<TonLedgerEvent>(extraBufferCapacity = 4)
    val events: SharedFlow<TonLedgerEvent> = _events.asSharedFlow()

    private val cloudEntriesFlow = teamCodeFlow.flatMapLatest { teamCode ->
        rowIdToDocId.clear()
        cloudRepository.observeTonEntries(teamCode)
            .map<List<CloudTonEntry>, TonCloudState> { list ->
                TonCloudState(entries = list, isLoading = false, errorMessage = null)
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                emit(
                    TonCloudState(
                        entries = emptyList(),
                        isLoading = false,
                        errorMessage = rootError.message ?: "Failed to sync Ton sheet",
                    )
                )
            }
    }

    val uiState: StateFlow<TonLedgerUiState> = combine(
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

        val summary = TonLedgerSummary(
            totalEntries = filtered.size,
            totalTons = filtered.sumOf { it.weightTons },
            totalAmount = filtered.sumOf { it.totalAmount },
        )

        TonLedgerUiState(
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
        initialValue = TonLedgerUiState(),
    )

    fun toggleFormExpanded() {
        _form.update { it.copy(isExpanded = !it.isExpanded) }
    }

    fun startEdit(entry: TonEntryEntity) {
        _form.value = TonFormState(
            editingEntryId = entry.id,
            editingCreatedAt = entry.createdAt,
            date = entry.date,
            driverName = entry.driverName,
            vehicleNumber = entry.vehicleNumber,
            weightInput = TonWageCalculator.formatTons(entry.weightTons).replace(",", ""),
            rateInput = WageCalculator.formatPlainDecimal(entry.ratePerTon),
            loadingPlace = entry.loadingPlace,
            shopName = entry.shopName,
            unloadingPlace = entry.unloadingPlace,
            peopleInput = entry.numberOfPeople.toString(),
            isExpanded = true,
        )
    }

    fun cancelEdit() {
        _form.update { current ->
            TonFormState(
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

    fun onWeightChange(value: String) {
        val cleaned = filterDecimalInput(value, maxDecimals = 3)
        _form.update { it.copy(weightInput = cleaned, errors = it.errors.copy(weight = false)) }
    }

    fun onRateChange(value: String) {
        val cleaned = filterDecimalInput(value, maxDecimals = 2)
        _form.update { it.copy(rateInput = cleaned, errors = it.errors.copy(rate = false)) }
    }

    fun onLoadingPlaceChange(value: String) {
        _form.update { it.copy(loadingPlace = value) }
    }

    fun onShopNameChange(value: String) {
        _form.update { it.copy(shopName = value) }
    }

    fun onUnloadingPlaceChange(value: String) {
        _form.update { it.copy(unloadingPlace = value) }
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
            TonFormState(
                date = current.date,
                isExpanded = current.isExpanded,
            )
        }
    }

    fun saveEntry() {
        val state = _form.value
        val weight = state.weightInput.trim().toDoubleOrNull() ?: 0.0
        val rate = state.rateInput.trim().toDoubleOrNull() ?: 0.0
        val people = state.peopleInput.trim().toIntOrNull() ?: 0

        val weightInvalid = !weight.isFinite() || weight <= 0.0
        val rateInvalid = !rate.isFinite() || rate <= 0.0
        val peopleInvalid = people < 1

        if (weightInvalid || rateInvalid || peopleInvalid) {
            _form.update {
                it.copy(
                    errors = TonFormErrors(
                        weight = weightInvalid,
                        rate = rateInvalid,
                        people = peopleInvalid,
                    )
                )
            }
            return
        }

        val calc = TonWageCalculator.calculate(
            weightTons = weight,
            ratePerTon = rate,
            numberOfPeople = people,
        )

        val editingId = state.editingEntryId
        val isUpdating = editingId != null
        val entity = TonEntryEntity(
            id = editingId ?: 0L,
            date = state.date,
            driverName = state.driverName.trim(),
            vehicleNumber = state.vehicleNumber.trim().uppercase().take(40),
            weightTons = weight,
            ratePerTon = rate,
            loadingPlace = state.loadingPlace.trim(),
            shopName = state.shopName.trim(),
            unloadingPlace = state.unloadingPlace.trim(),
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
                    cloudRepository.updateTonEntry(teamCode, docId, entity)
                }
            } else {
                cloudRepository.addTonEntry(teamCode, entity)
            }

            result.onSuccess {
                _form.update {
                    TonFormState(
                        date = if (isUpdating) DateUtils.todayIso() else state.date,
                        isExpanded = it.isExpanded,
                    )
                }
                _events.tryEmit(if (isUpdating) TonLedgerEvent.EntryUpdated else TonLedgerEvent.EntrySaved)
            }.onFailure { err ->
                _events.tryEmit(TonLedgerEvent.SyncError(err.localizedMessage ?: "Failed to save entry"))
            }
        }
    }

    fun restoreEntries(entries: List<TonEntryEntity>) {
        if (entries.isEmpty()) return
        val teamCode = teamCodeFlow.value
        viewModelScope.launch {
            cloudRepository.uploadLocalEntriesBatch(
                teamCode = teamCode,
                sqftEntries = emptyList(),
                tonEntries = entries,
                slabEntries = emptyList(),
            ).onFailure { err ->
                _events.tryEmit(TonLedgerEvent.SyncError(err.localizedMessage ?: "Restore failed"))
            }
        }
    }

    fun requestDelete(entry: TonEntryEntity) {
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
            cloudRepository.deleteTonEntry(teamCode, docId)
                .onSuccess {
                    if (_form.value.editingEntryId == entry.id) {
                        cancelEdit()
                    }
                    _events.tryEmit(TonLedgerEvent.EntryDeleted(entry))
                }
                .onFailure { err ->
                    _events.tryEmit(TonLedgerEvent.SyncError(err.localizedMessage ?: "Delete failed"))
                }
        }
    }

    fun undoDelete(entry: TonEntryEntity) {
        val teamCode = teamCodeFlow.value
        viewModelScope.launch {
            cloudRepository.addTonEntry(teamCode, entry)
                .onFailure { err ->
                    _events.tryEmit(TonLedgerEvent.SyncError(err.localizedMessage ?: "Undo failed"))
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

    private fun filterDecimalInput(input: String, maxDecimals: Int): String {
        val filtered = input.filter { it.isDigit() || it == '.' }
        val firstDot = filtered.indexOf('.')
        if (firstDot == -1) return filtered.take(10)
        val intPart = filtered.substring(0, firstDot).take(8)
        val decPart = filtered.substring(firstDot + 1).replace(".", "").take(maxDecimals)
        return "$intPart.$decPart"
    }
}

class TonLedgerViewModelFactory(
    private val cloudRepository: CloudLedgerRepository,
    private val teamCodeFlow: StateFlow<String>,
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(TonLedgerViewModel::class.java)) {
            return TonLedgerViewModel(cloudRepository, teamCodeFlow) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}
