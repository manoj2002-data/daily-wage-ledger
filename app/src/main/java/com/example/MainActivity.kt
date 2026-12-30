package com.example

import android.os.Bundle
import android.widget.Toast
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.fragment.app.FragmentActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.credentials.CredentialManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.AppDatabase
import com.example.data.SlabEntryEntity
import com.example.data.TonEntryEntity
import com.example.data.WorkEntryEntity
import com.example.data.security.AppLockManager
import com.example.data.cloud.CloudLedgerRepository
import com.example.data.cloud.FirestoreProvider
import com.example.data.cloud.SyncPreferences
import com.example.ui.LedgerViewModel
import com.example.ui.LedgerViewModelFactory
import com.example.ui.MainLedgerShell
import com.example.ui.SlabLedgerViewModel
import com.example.ui.SlabLedgerViewModelFactory
import com.example.ui.TonLedgerViewModel
import com.example.ui.TonLedgerViewModelFactory
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.authStateFlow
import com.example.ui.auth.signOut
import com.example.ui.components.AppLockScreen
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LanguagePreferences
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.i18n.stringsFor
import com.example.ui.theme.LoadWageTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class MainActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val localDb = AppDatabase.getInstance(applicationContext)
        val firestore = FirestoreProvider.get(applicationContext)
        val cloudRepository = CloudLedgerRepository(firestore)

        setContent {
            LoadWageTheme {
                AppContent(
                    localDb = localDb,
                    cloudRepository = cloudRepository,
                )
            }
        }
    }

    override fun onUserInteraction() {
        super.onUserInteraction()
        if (AppLockManager.loadState(applicationContext).isLockEnabled) {
            AppLockManager.recordActivity(applicationContext)
        }
    }
}

@Composable
private fun AppContent(
    localDb: AppDatabase,
    cloudRepository: CloudLedgerRepository,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var currentLanguage by remember { mutableStateOf(LanguagePreferences.load(context)) }
    val appStrings = remember(currentLanguage) { stringsFor(currentLanguage) }

    val auth = remember { Firebase.auth }
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)

    var localSqft by remember { mutableStateOf<List<WorkEntryEntity>>(emptyList()) }
    var localTon by remember { mutableStateOf<List<TonEntryEntity>>(emptyList()) }
    var localSlab by remember { mutableStateOf<List<SlabEntryEntity>>(emptyList()) }
    var isLocalMigrated by remember { mutableStateOf(SyncPreferences.isLocalMigrated(context)) }

    // Load local Room entries once so we can offer one-time migration after sign-in
    LaunchedEffect(localDb) {
        localSqft = localDb.workEntryDao().getAllEntries().first()
        localTon = localDb.tonEntryDao().getAllEntries().first()
        localSlab = localDb.slabEntryDao().getAllEntries().first()
    }

    val pendingLocalCount = if (isLocalMigrated) 0 else (localSqft.size + localTon.size + localSlab.size)

    val handleLanguageChange: (AppLanguage) -> Unit = { lang ->
        currentLanguage = lang
        LanguagePreferences.save(context, lang)
    }

    var lockState by remember { mutableStateOf(AppLockManager.loadState(context)) }
    var isAppLocked by rememberSaveable { mutableStateOf(lockState.isLockEnabled) }
    val lifecycleOwner = LocalLifecycleOwner.current

    // Re-check 5-minute inactivity timeout when returning from background
    DisposableEffect(lifecycleOwner, lockState.isLockEnabled) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME && lockState.isLockEnabled) {
                if (AppLockManager.shouldLockAfterInactivity(context)) {
                    isAppLocked = true
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Re-check 5-minute inactivity timeout while app stays open in foreground
    LaunchedEffect(lockState.isLockEnabled, isAppLocked) {
        while (lockState.isLockEnabled && !isAppLocked) {
            delay(15_000L)
            if (AppLockManager.shouldLockAfterInactivity(context)) {
                isAppLocked = true
            }
        }
    }

    if (lockState.isLockEnabled && isAppLocked) {
        CompositionLocalProvider(LocalAppStrings provides appStrings) {
            AppLockScreen(
                isBiometricEnabled = lockState.isBiometricEnabled,
                currentLanguage = currentLanguage,
                onUnlocked = {
                    AppLockManager.recordActivity(context)
                    isAppLocked = false
                },
            )
        }
        return
    }

    val user = currentUser
    if (user == null) {
        CompositionLocalProvider(LocalAppStrings provides appStrings) {
            AuthScreen(
                currentLanguage = currentLanguage,
                onLanguageChange = handleLanguageChange,
                localEntriesCount = pendingLocalCount,
                onAuthSuccess = {
                    // AuthStateListener automatically transitions to authenticated shell
                },
            )
        }
    } else {
        val uid = user.uid
        val displayName = user.displayName?.takeIf { it.isNotBlank() }
            ?: user.email?.substringBefore('@')
            ?: "Worker"
        val userEmail = user.email.orEmpty()

        key(uid) {
            val teamCodeFlow = remember(uid) {
                MutableStateFlow(SyncPreferences.loadTeamCode(context))
            }
            val activeTeamCode by teamCodeFlow.collectAsStateWithLifecycle()
            var isMigrating by remember { mutableStateOf(false) }

            val sqftViewModel: LedgerViewModel = viewModel(
                key = "sqft_$uid",
                factory = LedgerViewModelFactory(cloudRepository, teamCodeFlow),
            )
            val tonViewModel: TonLedgerViewModel = viewModel(
                key = "ton_$uid",
                factory = TonLedgerViewModelFactory(cloudRepository, teamCodeFlow),
            )
            val slabViewModel: SlabLedgerViewModel = viewModel(
                key = "slab_$uid",
                factory = SlabLedgerViewModelFactory(cloudRepository, teamCodeFlow),
            )

            MainLedgerShell(
                sqftViewModel = sqftViewModel,
                tonViewModel = tonViewModel,
                slabViewModel = slabViewModel,
                currentLanguage = currentLanguage,
                onLanguageChange = handleLanguageChange,
                userName = displayName,
                userEmail = userEmail,
                teamCode = activeTeamCode,
                onChangeTeamCode = { newCode ->
                    SyncPreferences.saveTeamCode(context, newCode)
                    teamCodeFlow.value = newCode
                    Toast.makeText(
                        context,
                        when (currentLanguage) {
                            AppLanguage.EN -> "Switched to team: $newCode"
                            AppLanguage.HI -> "टीम बदली गई: $newCode"
                            AppLanguage.MR -> "टीम बदलली: $newCode"
                        },
                        Toast.LENGTH_SHORT,
                    ).show()
                },
                onSignOut = {
                    signOut(credentialManager = credentialManager, scope = scope)
                },
                pendingLocalMigrationCount = pendingLocalCount,
                isMigratingLocal = isMigrating,
                onUploadLocalToCloud = {
                    if (!isMigrating && pendingLocalCount > 0) {
                        isMigrating = true
                        scope.launch {
                            cloudRepository.uploadLocalEntriesBatch(
                                teamCode = teamCodeFlow.value,
                                sqftEntries = localSqft,
                                tonEntries = localTon,
                                slabEntries = localSlab,
                            ).onSuccess { count ->
                                SyncPreferences.markLocalMigrated(context, true)
                                isLocalMigrated = true
                                isMigrating = false
                                Toast.makeText(
                                    context,
                                    when (currentLanguage) {
                                        AppLanguage.EN -> "Uploaded $count entries to cloud!"
                                        AppLanguage.HI -> "$count एंट्री क्लाउड पर अपलोड हो गईं!"
                                        AppLanguage.MR -> "$count नोंदी क्लाउडवर अपलोड झाल्या!"
                                    },
                                    Toast.LENGTH_LONG,
                                ).show()
                            }.onFailure { err ->
                                isMigrating = false
                                Toast.makeText(
                                    context,
                                    err.localizedMessage ?: "Upload failed",
                                    Toast.LENGTH_LONG,
                                ).show()
                            }
                        }
                    }
                },
                lockState = lockState,
                onLockStateChanged = { updated ->
                    lockState = updated
                    if (!updated.isLockEnabled) {
                        isAppLocked = false
                    }
                },
                onLockNow = {
                    if (lockState.isLockEnabled) {
                        isAppLocked = true
                    }
                },
            )
        }
    }
}
