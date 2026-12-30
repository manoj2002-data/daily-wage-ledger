package com.example.ui

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.TonEntryEntity
import com.example.domain.TonCsvExporter
import com.example.domain.WhatsAppSharer
import com.example.ui.components.ExportCsvDialog
import com.example.ui.components.FilterControlBar
import com.example.ui.components.LedgerDatePickerDialog
import com.example.ui.components.TonDeleteConfirmDialog
import com.example.ui.components.TonEntryFormCard
import com.example.ui.components.TonLedgerTableSection
import com.example.ui.components.TonSummaryBanner
import com.example.ui.components.WhatsAppGreen
import com.example.ui.components.YearMonthPickerDialog
import com.example.ui.i18n.LocalAppStrings
import kotlinx.coroutines.launch

@Composable
fun TonLedgerScreen(
    viewModel: TonLedgerViewModel,
    suggestions: FormSuggestions = FormSuggestions(),
) {
    val s = LocalAppStrings.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    var showFormDatePicker by remember { mutableStateOf(false) }
    var showFilterDatePicker by remember { mutableStateOf(false) }
    var showFilterMonthPicker by remember { mutableStateOf(false) }
    var showExportDialog by remember { mutableStateOf(false) }
    var isErrorSnackbar by remember { mutableStateOf(false) }

    val createCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv"),
    ) { uri ->
        if (uri != null) {
            val result = TonCsvExporter.writeCsvToUri(context, uri, uiState.filteredEntries)
            scope.launch {
                snackbarHostState.showSnackbar(if (result.isSuccess) s.exportSavedOk else s.exportFailed)
            }
        }
    }

    LaunchedEffect(viewModel, s.language) {
        viewModel.events.collect { event ->
            when (event) {
                TonLedgerEvent.EntrySaved -> {
                    isErrorSnackbar = false
                    snackbarHostState.showSnackbar(message = s.entrySaved, duration = SnackbarDuration.Short)
                }

                TonLedgerEvent.EntryUpdated -> {
                    isErrorSnackbar = false
                    snackbarHostState.showSnackbar(message = s.entryUpdated, duration = SnackbarDuration.Short)
                }

                is TonLedgerEvent.EntryDeleted -> {
                    isErrorSnackbar = false
                    val result = snackbarHostState.showSnackbar(
                        message = s.entryDeleted,
                        actionLabel = s.undo,
                        duration = SnackbarDuration.Long,
                    )
                    if (result == SnackbarResult.ActionPerformed) {
                        viewModel.undoDelete(event.entry)
                    }
                }

                is TonLedgerEvent.SyncError -> {
                    isErrorSnackbar = true
                    snackbarHostState.showSnackbar(message = event.message, duration = SnackbarDuration.Long)
                }
            }
        }
    }

    val handleExportClick: () -> Unit = {
        if (uiState.filteredEntries.isEmpty()) {
            scope.launch { snackbarHostState.showSnackbar(s.exportEmpty) }
        } else {
            showExportDialog = true
        }
    }

    val handleWhatsAppTabClick: () -> Unit = {
        if (uiState.filteredEntries.isEmpty()) {
            scope.launch { snackbarHostState.showSnackbar(s.exportEmpty) }
        } else {
            val filterLabel = if (uiState.filter.mode == FilterMode.ALL) s.filterAllLabel else uiState.filter.label
            WhatsAppSharer.openWhatsApp(context, WhatsAppSharer.formatTonSummary(uiState.filteredEntries, filterLabel, s))
        }
    }

    val handleShareRow: (TonEntryEntity) -> Unit = { entry ->
        WhatsAppSharer.openWhatsApp(context, WhatsAppSharer.formatTonEntry(entry, s))
    }

    val handleEditRow: (TonEntryEntity) -> Unit = { entry ->
        viewModel.startEdit(entry)
        scope.launch { listState.animateScrollToItem(index = 1) }
    }

    val handleSaveCsv: () -> Unit = {
        createCsvLauncher.launch(TonCsvExporter.suggestedFileName(uiState.filter.label))
    }

    val handleShareCsv: () -> Unit = {
        TonCsvExporter.createShareIntent(context, uiState.filteredEntries, uiState.filter.label)
            .onSuccess { intent -> context.startActivity(Intent.createChooser(intent, s.exportShare)) }
            .onFailure { scope.launch { snackbarHostState.showSnackbar(s.exportFailed) } }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.navigationBars,
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState, modifier = Modifier.navigationBarsPadding()) { data ->
                Snackbar(
                    snackbarData = data,
                    containerColor = if (isErrorSnackbar) MaterialTheme.colorScheme.error else WhatsAppGreen,
                    contentColor = if (isErrorSnackbar) MaterialTheme.colorScheme.onError else Color.White,
                    actionColor = Color.White,
                )
            }
        },
    ) { innerPadding ->
        BoxWithConstraints(modifier = Modifier.fillMaxSize().padding(innerPadding).imePadding()) {
            val isExpandedScreen = maxWidth >= 840.dp

            if (isExpandedScreen) {
                Row(modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 14.dp), horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                    Column(modifier = Modifier.width(400.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        TonEntryFormCard(
                            form = uiState.form,
                            suggestions = suggestions,
                            onToggleExpanded = viewModel::toggleFormExpanded,
                            onOpenDatePicker = { showFormDatePicker = true },
                            onDriverNameChange = viewModel::onDriverNameChange,
                            onVehicleNumberChange = viewModel::onVehicleNumberChange,
                            onWeightChange = viewModel::onWeightChange,
                            onRateChange = viewModel::onRateChange,
                            onLoadingPlaceChange = viewModel::onLoadingPlaceChange,
                            onShopNameChange = viewModel::onShopNameChange,
                            onUnloadingPlaceChange = viewModel::onUnloadingPlaceChange,
                            onPeopleChange = viewModel::onPeopleChange,
                            onIncrementPeople = viewModel::incrementPeople,
                            onDecrementPeople = viewModel::decrementPeople,
                            onClear = viewModel::clearForm,
                            onCancelEdit = viewModel::cancelEdit,
                            onSave = viewModel::saveEntry,
                        )
                    }

                    LazyColumn(modifier = Modifier.weight(1f), contentPadding = PaddingValues(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        item(key = "ton_summary") {
                            TonSummaryBanner(summary = uiState.summary, filter = uiState.filter, onExportClick = handleExportClick, onWhatsAppClick = handleWhatsAppTabClick)
                        }
                        item(key = "ton_filter") {
                            FilterControlBar(
                                filter = uiState.filter,
                                filteredCount = uiState.filteredEntries.size,
                                onSelectAll = { viewModel.setFilterMode(FilterMode.ALL) },
                                onSelectMonth = { viewModel.setFilterMode(FilterMode.MONTH) },
                                onSelectDate = { viewModel.setFilterMode(FilterMode.DATE) },
                                onOpenMonthPicker = { showFilterMonthPicker = true },
                                onOpenDatePicker = { showFilterDatePicker = true },
                                onShiftMonth = viewModel::shiftFilterMonth,
                                onShiftDate = viewModel::shiftFilterDate,
                                onClearFilter = viewModel::clearFilter,
                            )
                        }
                        item(key = "ton_table") {
                            TonLedgerTableSection(
                                entries = uiState.filteredEntries,
                                summary = uiState.summary,
                                hasAnyEntriesAtAll = uiState.allEntriesCount > 0,
                                onShareRow = handleShareRow,
                                onEditRow = { viewModel.startEdit(it) },
                                onDeleteRequest = viewModel::requestDelete,
                            )
                        }
                    }
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    item(key = "ton_summary") {
                        TonSummaryBanner(summary = uiState.summary, filter = uiState.filter, onExportClick = handleExportClick, onWhatsAppClick = handleWhatsAppTabClick)
                    }
                    item(key = "ton_form") {
                        TonEntryFormCard(
                            form = uiState.form,
                            suggestions = suggestions,
                            onToggleExpanded = viewModel::toggleFormExpanded,
                            onOpenDatePicker = { showFormDatePicker = true },
                            onDriverNameChange = viewModel::onDriverNameChange,
                            onVehicleNumberChange = viewModel::onVehicleNumberChange,
                            onWeightChange = viewModel::onWeightChange,
                            onRateChange = viewModel::onRateChange,
                            onLoadingPlaceChange = viewModel::onLoadingPlaceChange,
                            onShopNameChange = viewModel::onShopNameChange,
                            onUnloadingPlaceChange = viewModel::onUnloadingPlaceChange,
                            onPeopleChange = viewModel::onPeopleChange,
                            onIncrementPeople = viewModel::incrementPeople,
                            onDecrementPeople = viewModel::decrementPeople,
                            onClear = viewModel::clearForm,
                            onCancelEdit = viewModel::cancelEdit,
                            onSave = viewModel::saveEntry,
                        )
                    }
                    item(key = "ton_filter") {
                        FilterControlBar(
                            filter = uiState.filter,
                            filteredCount = uiState.filteredEntries.size,
                            onSelectAll = { viewModel.setFilterMode(FilterMode.ALL) },
                            onSelectMonth = { viewModel.setFilterMode(FilterMode.MONTH) },
                            onSelectDate = { viewModel.setFilterMode(FilterMode.DATE) },
                            onOpenMonthPicker = { showFilterMonthPicker = true },
                            onOpenDatePicker = { showFilterDatePicker = true },
                            onShiftMonth = viewModel::shiftFilterMonth,
                            onShiftDate = viewModel::shiftFilterDate,
                            onClearFilter = viewModel::clearFilter,
                        )
                    }
                    item(key = "ton_table") {
                        TonLedgerTableSection(
                            entries = uiState.filteredEntries,
                            summary = uiState.summary,
                            hasAnyEntriesAtAll = uiState.allEntriesCount > 0,
                            onShareRow = handleShareRow,
                            onEditRow = handleEditRow,
                            onDeleteRequest = viewModel::requestDelete,
                        )
                    }
                    item(key = "ton_bottom_spacer") {
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                }
            }
        }
    }

    if (showFormDatePicker) {
        LedgerDatePickerDialog(initialIsoDate = uiState.form.date, onDateSelected = viewModel::onDateChange, onDismiss = { showFormDatePicker = false })
    }
    if (showFilterDatePicker) {
        LedgerDatePickerDialog(initialIsoDate = uiState.filter.selectedDate, onDateSelected = viewModel::setFilterDate, onDismiss = { showFilterDatePicker = false })
    }
    if (showFilterMonthPicker) {
        YearMonthPickerDialog(initialIsoMonth = uiState.filter.selectedMonth, onMonthSelected = viewModel::setFilterMonth, onDismiss = { showFilterMonthPicker = false })
    }
    if (showExportDialog) {
        ExportCsvDialog(onSaveToDevice = handleSaveCsv, onShareCsv = handleShareCsv, onDismiss = { showExportDialog = false }, title = s.exportDialogTonTitle)
    }
    uiState.pendingDelete?.let { entry ->
        TonDeleteConfirmDialog(entry = entry, onConfirm = viewModel::confirmDelete, onDismiss = viewModel::cancelDelete)
    }
}
