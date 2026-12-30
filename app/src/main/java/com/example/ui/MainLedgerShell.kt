package com.example.ui

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Scale
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.cloud.rememberIsOnline
import com.example.data.security.AppLockManager
import com.example.data.security.AppLockState
import com.example.data.security.BiometricAvailability
import com.example.data.security.BiometricHelper
import com.example.data.security.findFragmentActivity
import com.example.domain.BackupManager
import com.example.domain.BackupPayload
import com.example.ui.components.BackupSettingsDialog
import com.example.ui.components.PinDialogMode
import com.example.ui.components.PinSetupDialog
import com.example.ui.components.TeamSyncDialog
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.i18n.lockStringsFor
import com.example.ui.i18n.stringsFor
import com.example.ui.i18n.summaryStringsFor
import com.example.ui.theme.LedgerTheme

enum class LedgerSheetTab {
    SQFT_WISE,
    TON_WISE,
    SLAB_ITALIAN,
    MONTHLY_SUMMARY,
}

@Composable
fun MainLedgerShell(
    sqftViewModel: LedgerViewModel,
    tonViewModel: TonLedgerViewModel,
    slabViewModel: SlabLedgerViewModel,
    currentLanguage: AppLanguage,
    onLanguageChange: (AppLanguage) -> Unit,
    userName: String,
    userEmail: String,
    teamCode: String,
    onChangeTeamCode: (String) -> Unit,
    onSignOut: () -> Unit,
    pendingLocalMigrationCount: Int,
    isMigratingLocal: Boolean,
    onUploadLocalToCloud: () -> Unit,
    lockState: AppLockState,
    onLockStateChanged: (AppLockState) -> Unit,
    onLockNow: () -> Unit,
) {
    val context = LocalContext.current
    var activeTab by rememberSaveable { mutableStateOf(LedgerSheetTab.SQFT_WISE) }
    var showBackupDialog by remember { mutableStateOf(false) }
    var showTeamDialog by remember { mutableStateOf(false) }
    var pinDialogMode by remember { mutableStateOf<PinDialogMode?>(null) }
    var pendingBiometricSetup by remember { mutableStateOf(false) }

    val appStrings = remember(currentLanguage) { stringsFor(currentLanguage) }
    val summaryStrings = remember(currentLanguage) { summaryStringsFor(currentLanguage) }
    val lockStrings = remember(currentLanguage) { lockStringsFor(currentLanguage) }
    val biometricAvailability = remember(showBackupDialog, context) {
        BiometricHelper.checkAvailability(context)
    }

    val sqftState by sqftViewModel.uiState.collectAsStateWithLifecycle()
    val tonState by tonViewModel.uiState.collectAsStateWithLifecycle()
    val slabState by slabViewModel.uiState.collectAsStateWithLifecycle()
    val isOnline by rememberIsOnline()

    // Merge unique suggestions from all 3 tabs for instant datalist-style autocomplete
    val suggestions = remember(sqftState.allEntries, tonState.allEntries, slabState.allEntries) {
        fun distinctClean(vararg lists: List<String>): List<String> {
            val seen = LinkedHashMap<String, String>()
            lists.forEach { list ->
                list.forEach { raw ->
                    val trimmed = raw.trim()
                    if (trimmed.isNotEmpty()) {
                        seen.putIfAbsent(trimmed.lowercase(), trimmed)
                    }
                }
            }
            return seen.values.toList()
        }

        FormSuggestions(
            drivers = distinctClean(
                sqftState.allEntries.map { it.driverName },
                tonState.allEntries.map { it.driverName },
                slabState.allEntries.map { it.driverName },
            ),
            vehicleNumbers = distinctClean(
                sqftState.allEntries.map { it.vehicleNumber.uppercase() },
                tonState.allEntries.map { it.vehicleNumber.uppercase() },
                slabState.allEntries.map { it.vehicleNumber.uppercase() },
            ),
            loadingPlaces = distinctClean(
                sqftState.allEntries.map { it.loadingPlace },
                tonState.allEntries.map { it.loadingPlace },
                slabState.allEntries.map { it.loadingPlace },
            ),
            shopNames = distinctClean(
                sqftState.allEntries.map { it.shopName },
                tonState.allEntries.map { it.shopName },
                slabState.allEntries.map { it.shopName },
            ),
            unloadingPlaces = distinctClean(
                sqftState.allEntries.map { it.unloadingPlace },
                tonState.allEntries.map { it.unloadingPlace },
                slabState.allEntries.map { it.unloadingPlace },
            ),
            materials = distinctClean(
                slabState.allEntries.map { it.materialName },
            ),
        )
    }

    val createBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri != null) {
            val payload = BackupPayload(
                sqftEntries = sqftState.allEntries,
                tonEntries = tonState.allEntries,
                slabEntries = slabState.allEntries,
            )
            val result = BackupManager.writeBackupToUri(context, uri, payload)
            val msg = if (result.isSuccess) appStrings.backupSavedOk else appStrings.backupFailed
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
        }
    }

    val restoreBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            BackupManager.readBackupFromUri(context, uri)
                .onSuccess { payload ->
                    sqftViewModel.restoreEntries(payload.sqftEntries)
                    tonViewModel.restoreEntries(payload.tonEntries)
                    slabViewModel.restoreEntries(payload.slabEntries)
                    Toast.makeText(
                        context,
                        appStrings.backupRestoredOk(payload.totalCount),
                        Toast.LENGTH_LONG,
                    ).show()
                }
                .onFailure {
                    Toast.makeText(context, appStrings.backupFailed, Toast.LENGTH_LONG).show()
                }
        }
    }

    BackHandler(enabled = activeTab != LedgerSheetTab.SQFT_WISE) {
        activeTab = LedgerSheetTab.SQFT_WISE
    }

    CompositionLocalProvider(LocalAppStrings provides appStrings) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                .statusBarsPadding(),
        ) {
            // Compact Top Utility Row: Language Toggle (EN | हिंदी | मराठी) + Backup Gear Button
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = appStrings.appName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 4.dp, end = 8.dp),
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, LedgerTheme.colors.gridLine),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            AppLanguage.entries.forEach { lang ->
                                val selected = currentLanguage == lang
                                Box(
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(
                                            if (selected) MaterialTheme.colorScheme.primary else Color.Transparent
                                        )
                                        .clickable { onLanguageChange(lang) }
                                        .padding(horizontal = 8.dp)
                                        .testTag("lang_toggle_${lang.code}"),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = lang.label,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (selected) MaterialTheme.colorScheme.onPrimary
                                        else MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                        }
                    }

                    IconButton(
                        onClick = { showBackupDialog = true },
                        modifier = Modifier.testTag("backup_settings_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = appStrings.backupTitle,
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                }
            }

            // Cloud Account & Team Group Code Bar
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp)
                    .padding(bottom = 6.dp),
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, LedgerTheme.colors.gridLine),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 10.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Default.CloudDone,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = userName,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier
                            .widthIn(max = 150.dp)
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { showTeamDialog = true }
                            .testTag("team_code_chip"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Default.Groups,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = teamCode,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    IconButton(
                        onClick = onSignOut,
                        modifier = Modifier.testTag("header_sign_out_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Logout,
                            contentDescription = when (currentLanguage) {
                                AppLanguage.EN -> "Sign Out"
                                AppLanguage.HI -> "साइन आउट"
                                AppLanguage.MR -> "साइन आउट"
                            },
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }

            // Real-time Offline Status Indicator (only visible when disconnected)
            AnimatedVisibility(visible = !isOnline) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp)
                        .padding(bottom = 6.dp)
                        .testTag("offline_status_banner"),
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f)),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.WifiOff,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = when (currentLanguage) {
                                AppLanguage.EN -> "Offline — entries save on phone & auto-sync later"
                                AppLanguage.HI -> "ऑफलाइन — एंट्री फोन में सेव होंगी और नेटवर्क आने पर सिंक होंगी"
                                AppLanguage.MR -> "ऑफलाइन — नोंदी फोनवर सेव्ह होतील आणि नेटवर्क आल्यावर सिंक होतील"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            // One-time Local Data Cloud Migration Banner
            AnimatedVisibility(visible = pendingLocalMigrationCount > 0) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp)
                        .padding(bottom = 6.dp),
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.tertiaryContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.45f)),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Default.CloudUpload,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.size(22.dp),
                            )
                            Text(
                                text = when (currentLanguage) {
                                    AppLanguage.EN -> "$pendingLocalMigrationCount local entries found"
                                    AppLanguage.HI -> "फोन में $pendingLocalMigrationCount पुरानी एंट्री मिलीं"
                                    AppLanguage.MR -> "फोनवर $pendingLocalMigrationCount जुन्या नोंदी आढळल्या"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        Button(
                            onClick = onUploadLocalToCloud,
                            enabled = !isMigratingLocal,
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.tertiary,
                                contentColor = MaterialTheme.colorScheme.onTertiary,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("upload_local_cloud_button"),
                        ) {
                            if (isMigratingLocal) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    color = MaterialTheme.colorScheme.onTertiary,
                                    strokeWidth = 2.dp,
                                )
                            } else {
                                Text(
                                    text = when (currentLanguage) {
                                        AppLanguage.EN -> "Upload Local Entries to Cloud"
                                        AppLanguage.HI -> "क्लाउड पर अपलोड करें"
                                        AppLanguage.MR -> "क्लाउडवर अपलोड करा"
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }

            // Three big, easy-to-tap top navigation tabs
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp)
                    .padding(bottom = 8.dp),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.5.dp, LedgerTheme.colors.gridLine),
                shadowElevation = 2.dp,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    LedgerTabButton(
                        label = appStrings.tabSqft,
                        icon = Icons.Default.Straighten,
                        selected = activeTab == LedgerSheetTab.SQFT_WISE,
                        activeColor = MaterialTheme.colorScheme.primary,
                        onActiveColor = MaterialTheme.colorScheme.onPrimary,
                        onClick = { activeTab = LedgerSheetTab.SQFT_WISE },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("tab_sqft_wise"),
                    )
                    LedgerTabButton(
                        label = appStrings.tabTon,
                        icon = Icons.Default.Scale,
                        selected = activeTab == LedgerSheetTab.TON_WISE,
                        activeColor = MaterialTheme.colorScheme.secondary,
                        onActiveColor = MaterialTheme.colorScheme.onSecondary,
                        onClick = { activeTab = LedgerSheetTab.TON_WISE },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("tab_ton_wise"),
                    )
                    LedgerTabButton(
                        label = appStrings.tabSlab,
                        icon = Icons.Default.Layers,
                        selected = activeTab == LedgerSheetTab.SLAB_ITALIAN,
                        activeColor = MaterialTheme.colorScheme.tertiary,
                        onActiveColor = MaterialTheme.colorScheme.onTertiary,
                        onClick = { activeTab = LedgerSheetTab.SLAB_ITALIAN },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("tab_slab_italian"),
                    )
                    LedgerTabButton(
                        label = summaryStrings.tabLabel,
                        icon = Icons.Default.Assessment,
                        selected = activeTab == LedgerSheetTab.MONTHLY_SUMMARY,
                        activeColor = MaterialTheme.colorScheme.primary,
                        onActiveColor = MaterialTheme.colorScheme.onPrimary,
                        onClick = { activeTab = LedgerSheetTab.MONTHLY_SUMMARY },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("tab_monthly_summary"),
                    )
                }
            }

            Box(modifier = Modifier.weight(1f)) {
                when (activeTab) {
                    LedgerSheetTab.SQFT_WISE -> LoadWageScreen(
                        viewModel = sqftViewModel,
                        suggestions = suggestions,
                    )
                    LedgerSheetTab.TON_WISE -> TonLedgerScreen(
                        viewModel = tonViewModel,
                        suggestions = suggestions,
                    )
                    LedgerSheetTab.SLAB_ITALIAN -> SlabLedgerScreen(
                        viewModel = slabViewModel,
                        suggestions = suggestions,
                    )
                    LedgerSheetTab.MONTHLY_SUMMARY -> MonthlySummaryScreen(
                        sqftEntries = sqftState.allEntries,
                        tonEntries = tonState.allEntries,
                        slabEntries = slabState.allEntries,
                    )
                }
            }
        }

        if (showBackupDialog) {
            BackupSettingsDialog(
                sqftCount = sqftState.allEntriesCount,
                tonCount = tonState.allEntriesCount,
                slabCount = slabState.allEntriesCount,
                lockState = lockState,
                biometricAvailability = biometricAvailability,
                onEnableFingerprintLock = {
                    pendingBiometricSetup = true
                    pinDialogMode = PinDialogMode.SET_NEW_FOR_ENABLE
                },
                onEnablePinOnlyLock = {
                    pendingBiometricSetup = false
                    pinDialogMode = PinDialogMode.SET_NEW_FOR_ENABLE
                },
                onAddFingerprint = {
                    val activity = context.findFragmentActivity()
                    if (activity != null) {
                        BiometricHelper.showPrompt(
                            activity = activity,
                            title = lockStrings.promptSetupTitle,
                            subtitle = lockStrings.promptSetupSubtitle,
                            negativeButtonText = appStrings.cancel,
                            onSuccess = {
                                AppLockManager.setBiometricEnabled(context, true)
                                onLockStateChanged(AppLockManager.loadState(context))
                                Toast.makeText(context, lockStrings.fingerprintAddedMsg, Toast.LENGTH_SHORT).show()
                            },
                            onError = { msg ->
                                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                            },
                            onCancelled = {},
                        )
                    }
                },
                onChangePin = {
                    pinDialogMode = PinDialogMode.CHANGE_PIN
                },
                onDisableLock = {
                    val activity = context.findFragmentActivity()
                    val canUseBio = lockState.isBiometricEnabled &&
                        biometricAvailability == BiometricAvailability.AVAILABLE
                    if (activity != null && canUseBio) {
                        BiometricHelper.showPrompt(
                            activity = activity,
                            title = lockStrings.promptDisableTitle,
                            subtitle = lockStrings.promptDisableSubtitle,
                            negativeButtonText = lockStrings.unlockWithPin,
                            onSuccess = {
                                AppLockManager.disableLock(context)
                                onLockStateChanged(AppLockManager.loadState(context))
                                Toast.makeText(context, lockStrings.lockDisabledMsg, Toast.LENGTH_SHORT).show()
                            },
                            onError = {
                                pinDialogMode = PinDialogMode.VERIFY_TO_DISABLE
                            },
                            onCancelled = {
                                pinDialogMode = PinDialogMode.VERIFY_TO_DISABLE
                            },
                        )
                    } else {
                        pinDialogMode = PinDialogMode.VERIFY_TO_DISABLE
                    }
                },
                onLockNow = onLockNow,
                onDownloadBackup = {
                    createBackupLauncher.launch(BackupManager.suggestedFileName())
                },
                onRestoreBackup = {
                    restoreBackupLauncher.launch(arrayOf("application/json", "*/*"))
                },
                onDismiss = { showBackupDialog = false },
            )
        }

        pinDialogMode?.let { mode ->
            PinSetupDialog(
                mode = mode,
                onSetPinComplete = { newPin ->
                    pinDialogMode = null
                    when (mode) {
                        PinDialogMode.SET_NEW_FOR_ENABLE -> {
                            val wantsBio = pendingBiometricSetup
                            pendingBiometricSetup = false
                            val activity = context.findFragmentActivity()
                            if (wantsBio && activity != null &&
                                biometricAvailability == BiometricAvailability.AVAILABLE
                            ) {
                                BiometricHelper.showPrompt(
                                    activity = activity,
                                    title = lockStrings.promptSetupTitle,
                                    subtitle = lockStrings.promptSetupSubtitle,
                                    negativeButtonText = lockStrings.enablePinOnlyBtn,
                                    onSuccess = {
                                        AppLockManager.enableLock(context, newPin, enableBiometric = true)
                                        onLockStateChanged(AppLockManager.loadState(context))
                                        Toast.makeText(context, lockStrings.lockEnabledBioMsg, Toast.LENGTH_SHORT).show()
                                    },
                                    onError = {
                                        AppLockManager.enableLock(context, newPin, enableBiometric = false)
                                        onLockStateChanged(AppLockManager.loadState(context))
                                        Toast.makeText(context, lockStrings.lockEnabledPinMsg, Toast.LENGTH_SHORT).show()
                                    },
                                    onCancelled = {
                                        AppLockManager.enableLock(context, newPin, enableBiometric = false)
                                        onLockStateChanged(AppLockManager.loadState(context))
                                        Toast.makeText(context, lockStrings.lockEnabledPinMsg, Toast.LENGTH_SHORT).show()
                                    },
                                )
                            } else {
                                AppLockManager.enableLock(context, newPin, enableBiometric = false)
                                onLockStateChanged(AppLockManager.loadState(context))
                                Toast.makeText(context, lockStrings.lockEnabledPinMsg, Toast.LENGTH_SHORT).show()
                            }
                        }
                        PinDialogMode.CHANGE_PIN -> {
                            AppLockManager.updatePin(context, newPin)
                            onLockStateChanged(AppLockManager.loadState(context))
                            Toast.makeText(context, lockStrings.pinChangedMsg, Toast.LENGTH_SHORT).show()
                        }
                        PinDialogMode.VERIFY_TO_DISABLE -> Unit
                    }
                },
                onVerifiedToDisable = {
                    pinDialogMode = null
                    AppLockManager.disableLock(context)
                    onLockStateChanged(AppLockManager.loadState(context))
                    Toast.makeText(context, lockStrings.lockDisabledMsg, Toast.LENGTH_SHORT).show()
                },
                onDismiss = {
                    pendingBiometricSetup = false
                    pinDialogMode = null
                },
            )
        }

        if (showTeamDialog) {
            TeamSyncDialog(
                userName = userName,
                userEmail = userEmail,
                currentTeamCode = teamCode,
                onSaveTeamCode = onChangeTeamCode,
                onSignOut = onSignOut,
                onDismiss = { showTeamDialog = false },
            )
        }
    }
}

@Composable
private fun LedgerTabButton(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    activeColor: Color,
    onActiveColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val backgroundColor = if (selected) activeColor else Color.Transparent
    val contentColor = if (selected) onActiveColor else MaterialTheme.colorScheme.onSurfaceVariant

    Box(
        modifier = modifier
            .heightIn(min = 58.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(backgroundColor)
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                color = contentColor,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
