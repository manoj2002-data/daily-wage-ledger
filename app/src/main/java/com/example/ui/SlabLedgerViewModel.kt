package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.SlabEntryEntity
import com.example.data.cloud.CloudLedgerRepository
import com.example.data.cloud.CloudSlabEntry
import com.example.domain.DateUtils
import com.example.domain.DimensionUnit
import com.example.domain.SlabRateMode
import com.example.domain.SlabWageCalculation
import com.example.domain.SlabWageCalculator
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

data class SlabFormErrors(
    val width: Boolean = false,
    val height: Boolean = false,
    val slabs: Boolean = false,
    val rate: Boolean = false,
    val people: Boolean = false,
)

data class SlabFormState(
    val editingEntryId: Long? = null,
    val editingCreatedAt: Long? = null,
    val date: String = DateUtils.todayIso(),
    val driverName: String = "",
    val vehicleNumber: String = "",
    val materialName: String = "",
    val unit: DimensionUnit = DimensionUnit.FEET,
    val widthInput: String = "",
    val heightInput: String = "",
    val slabsInput: String = "1",
    val rateMode: SlabRateMode = SlabRateMode.PER_SQFT,
    val manualRateInput: String = "",
    val loadingPlace: String = "",
    val shopName: String = "",
    val unloadingPlace: String = "",
    val peopleInput: String = "1",
    val errors: SlabFormErrors = SlabFormErrors(),
    val isExpanded: Boolean = true,
) {
    val isEditing: Boolean get() = editingEntryId != null

    val parsedWidth: Double
        get() = widthInput.trim().toDoubleOrNull() ?: 0.0

    val parsedHeight: Double
        get() = heightInput.trim().toDoubleOrNull() ?: 0.0

    val parsedSlabs: Int
        get() = slabsInput.trim().toIntOrNull() ?: 1

    val parsedRate: Double
        get() = manualRateInput.trim().toDoubleOrNull() ?: 0.0

    val parsedPeople: Int
        get() = peopleInput.trim().toIntOrNull() ?: 1

    val calculation: SlabWageCalculation
        get() = SlabWageCalculator.calculate(
            width = parsedWidth,
            height = parsedHeight,
            unit = unit,
            slabCount = parsedSlabs,
            rateMode = rateMode,
            manualRate = parsedRate,
            numberOfPeople = parsedPeople,
        )
}

data class SlabLedgerSummary(
    val totalEntries: Int = 0,
    val totalSlabs: Int = 0,
    val totalSqft: Double = 0.0,
    val totalAmount: Double = 0.0,
)

sealed interface SlabLedgerEvent {
    data object EntrySaved : SlabLedgerEvent
    data object EntryUpdated : SlabLedgerEvent
    data class EntryDeleted(val entry: SlabEntryEntity) : SlabLedgerEvent
    data class SyncError(val message: String) : SlabLedgerEvent
}

data class SlabLedgerUiState(
    val form: SlabFormState = SlabFormState(),
    val filter: FilterState = FilterState(),
    val allEntries: List<SlabEntryEntity> = emptyList(),
    val allEntriesCount: Int = 0,
    val filteredEntries: List<SlabEntryEntity> = emptyList(),
    val createdByMap: Map<Long, String> = emptyMap(),
    val summary: SlabLedgerSummary = SlabLedgerSummary(),
    val pendingDelete: SlabEntryEntity? = null,
    val isLoading: Boolean = true,
    val syncError: String? = null,
)

private data class SlabCloudState(
    val entries: List<CloudSlabEntry> = emptyList(),
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
)

@OptIn(ExperimentalCoroutinesApi::class)
class SlabLedgerViewModel(
    private val cloudRepository: CloudLedgerRepository,
    private val teamCodeFlow: StateFlow<String>,
) : ViewModel() {

    private val _form = MutableStateFlow(SlabFormState())
    private val _filter = MutableStateFlow(FilterState())
    private val _pendingDelete = MutableStateFlow<SlabEntryEntity?>(null)

    private val rowIdToDocId = ConcurrentHashMap<Long, String>()

    private val _events = MutableSharedFlow<SlabLedgerEvent>(extraBufferCapacity = 4)
    val events: SharedFlow<SlabLedgerEvent> = _events.asSharedFlow()

    private val cloudEntriesFlow = teamCodeFlow.flatMapLatest { teamCode ->
        rowIdToDocId.clear()
        cloudRepository.observeSlabEntries(teamCode)
            .map<List<CloudSlabEntry>, SlabCloudState> { list ->
                SlabCloudState(entries = list, isLoading = false, errorMessage = null)
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                emit(
                    SlabCloudState(
                        entries = emptyList(),
                        isLoading = false,
                        errorMessage = rootError.message ?: "Failed to sync Slab sheet",
                    )
                )
            }
    }

    val uiState: StateFlow<SlabLedgerUiState> = combine(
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

        val summary = SlabLedgerSummary(
            totalEntries = filtered.size,
            totalSlabs = filtered.sumOf { it.slabCount },
            totalSqft = filtered.sumOf { it.totalSqft },
            totalAmount = filtered.sumOf { it.totalAmount },
        )

        SlabLedgerUiState(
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
        initialValue = SlabLedgerUiState(),
    )

    fun toggleFormExpanded() {
        _form.update { it.copy(isExpanded = !it.isExpanded) }
    }

    fun startEdit(entry: SlabEntryEntity) {
        _form.value = SlabFormState(
            editingEntryId = entry.id,
            editingCreatedAt = entry.createdAt,
            date = entry.date,
            driverName = entry.driverName,
            vehicleNumber = entry.vehicleNumber,
            materialName = entry.materialName,
            unit = DimensionUnit.fromCode(entry.dimensionUnit),
            widthInput = WageCalculator.formatPlainDecimal(entry.width),
            heightInput = WageCalculator.formatPlainDecimal(entry.height),
            slabsInput = entry.slabCount.toString(),
            rateMode = SlabRateMode.fromCode(entry.rateMode),
            manualRateInput = WageCalculator.formatPlainDecimal(entry.manualRate),
            loadingPlace = entry.loadingPlace,
            shopName = entry.shopName,
            unloadingPlace = entry.unloadingPlace,
            peopleInput = entry.numberOfPeople.toString(),
            isExpanded = true,
        )
    }

    fun cancelEdit() {
        _form.update { current ->
            SlabFormState(
                date = DateUtils.todayIso(),
                unit = current.unit,
                rateMode = current.rateMode,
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

    fun onMaterialNameChange(value: String) {
        _form.update { it.copy(materialName = value) }
    }

    fun onUnitChange(unit: DimensionUnit) {
        _form.update { it.copy(unit = unit) }
    }

    fun onWidthChange(value: String) {
        _form.update {
            it.copy(widthInput = filterDecimalInput(value), errors = it.errors.copy(width = false))
        }
    }

    fun onHeightChange(value: String) {
        _form.update {
            it.copy(heightInput = filterDecimalInput(value), errors = it.errors.copy(height = false))
        }
    }

    fun onSlabsChange(value: String) {
        val digits = value.filter { it.isDigit() }.take(4)
        _form.update { it.copy(slabsInput = digits, errors = it.errors.copy(slabs = false)) }
    }

    fun incrementSlabs() {
        _form.update { state ->
            val next = (state.slabsInput.toIntOrNull() ?: 0) + 1
            state.copy(
                slabsInput = next.coerceIn(1, 9999).toString(),
                errors = state.errors.copy(slabs = false),
            )
        }
    }

    fun decrementSlabs() {
        _form.update { state ->
            val current = state.slabsInput.toIntOrNull() ?: 1
            val next = (current - 1).coerceAtLeast(1)
            state.copy(
                slabsInput = next.toString(),
                errors = state.errors.copy(slabs = false),
            )
        }
    }

    fun onRateModeChange(mode: SlabRateMode) {
        _form.update { it.copy(rateMode = mode) }
    }

    fun onManualRateChange(value: String) {
        _form.update {
            it.copy(
                manualRateInput = filterDecimalInput(value),
                errors = it.errors.copy(rate = false),
            )
        }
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
            SlabFormState(
                date = current.date,
                unit = current.unit,
                rateMode = current.rateMode,
                isExpanded = current.isExpanded,
            )
        }
    }

    fun saveEntry() {
        val state = _form.value
        val width = state.widthInput.trim().toDoubleOrNull() ?: 0.0
        val height = state.heightInput.trim().toDoubleOrNull() ?: 0.0
        val slabs = state.slabsInput.trim().toIntOrNull() ?: 0
        val rate = state.manualRateInput.trim().toDoubleOrNull() ?: 0.0
        val people = state.peopleInput.trim().toIntOrNull() ?: 0

        val widthInvalid = !width.isFinite() || width <= 0.0
        val heightInvalid = !height.isFinite() || height <= 0.0
        val slabsInvalid = slabs < 1
        val rateInvalid = !rate.isFinite() || rate <= 0.0
        val peopleInvalid = people < 1

        if (widthInvalid || heightInvalid || slabsInvalid || rateInvalid || peopleInvalid) {
            _form.update {
                it.copy(
                    errors = SlabFormErrors(
                        width = widthInvalid,
                        height = heightInvalid,
                        slabs = slabsInvalid,
                        rate = rateInvalid,
                        people = peopleInvalid,
                    )
                )
            }
            return
        }

        val calc = SlabWageCalculator.calculate(
            width = width,
            height = height,
            unit = state.unit,
            slabCount = slabs,
            rateMode = state.rateMode,
            manualRate = rate,
            numberOfPeople = people,
        )

        val editingId = state.editingEntryId
        val isUpdating = editingId != null
        val entity = SlabEntryEntity(
            id = editingId ?: 0L,
            date = state.date,
            driverName = state.driverName.trim(),
            vehicleNumber = state.vehicleNumber.trim().uppercase().take(40),
            materialName = state.materialName.trim(),
            dimensionUnit = state.unit.code,
            width = width,
            height = height,
            slabCount = slabs,
            areaPerSlabSqft = calc.areaPerSlabSqft,
            totalSqft = calc.totalSqft,
            rateMode = state.rateMode.code,
            manualRate = rate,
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
                    cloudRepository.updateSlabEntry(teamCode, docId, entity)
                }
            } else {
                cloudRepository.addSlabEntry(teamCode, entity)
            }

            result.onSuccess {
                _form.update {
                    SlabFormState(
                        date = if (isUpdating) DateUtils.todayIso() else state.date,
                        unit = state.unit,
                        rateMode = state.rateMode,
                        isExpanded = it.isExpanded,
                    )
                }
                _events.tryEmit(if (isUpdating) SlabLedgerEvent.EntryUpdated else SlabLedgerEvent.EntrySaved)
            }.onFailure { err ->
                _events.tryEmit(SlabLedgerEvent.SyncError(err.localizedMessage ?: "Failed to save entry"))
            }
        }
    }

    fun restoreEntries(entries: List<SlabEntryEntity>) {
        if (entries.isEmpty()) return
        val teamCode = teamCodeFlow.value
        viewModelScope.launch {
            cloudRepository.uploadLocalEntriesBatch(
                teamCode = teamCode,
                sqftEntries = emptyList(),
                tonEntries = emptyList(),
                slabEntries = entries,
            ).onFailure { err ->
                _events.tryEmit(SlabLedgerEvent.SyncError(err.localizedMessage ?: "Restore failed"))
            }
        }
    }

    fun requestDelete(entry: SlabEntryEntity) {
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
            cloudRepository.deleteSlabEntry(teamCode, docId)
                .onSuccess {
                    if (_form.value.editingEntryId == entry.id) {
                        cancelEdit()
                    }
                    _events.tryEmit(SlabLedgerEvent.EntryDeleted(entry))
                }
                .onFailure { err ->
                    _events.tryEmit(SlabLedgerEvent.SyncError(err.localizedMessage ?: "Delete failed"))
                }
        }
    }

    fun undoDelete(entry: SlabEntryEntity) {
        val teamCode = teamCodeFlow.value
        viewModelScope.launch {
            cloudRepository.addSlabEntry(teamCode, entry)
                .onFailure { err ->
                    _events.tryEmit(SlabLedgerEvent.SyncError(err.localizedMessage ?: "Undo failed"))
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

class SlabLedgerViewModelFactory(
    private val cloudRepository: CloudLedgerRepository,
    private val teamCodeFlow: StateFlow<String>,
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(SlabLedgerViewModel::class.java)) {
            return SlabLedgerViewModel(cloudRepository, teamCodeFlow) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}
