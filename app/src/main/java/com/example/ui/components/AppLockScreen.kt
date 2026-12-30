package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Pin
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.security.AppLockManager
import com.example.data.security.BiometricAvailability
import com.example.data.security.BiometricHelper
import com.example.data.security.PinCheckResult
import com.example.data.security.findFragmentActivity
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.i18n.lockStringsFor
import com.example.ui.theme.LedgerTheme
import kotlinx.coroutines.delay

@Composable
fun AppLockScreen(
    isBiometricEnabled: Boolean,
    currentLanguage: AppLanguage,
    onUnlocked: () -> Unit,
) {
    val context = LocalContext.current
    val s = LocalAppStrings.current
    val ls = remember(currentLanguage) { lockStringsFor(currentLanguage) }
    val availability = remember(context) { BiometricHelper.checkAvailability(context) }
    val canUseBiometric = isBiometricEnabled && availability == BiometricAvailability.AVAILABLE

    var showPinPad by remember(canUseBiometric) { mutableStateOf(!canUseBiometric) }
    var pinInput by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var lockoutSeconds by remember {
        mutableIntStateOf(AppLockManager.getLockoutRemainingSeconds(context))
    }

    // Countdown timer if user is temporarily locked out after repeated wrong PINs
    LaunchedEffect(lockoutSeconds) {
        if (lockoutSeconds > 0) {
            delay(1000L)
            lockoutSeconds = AppLockManager.getLockoutRemainingSeconds(context)
            if (lockoutSeconds == 0) {
                errorMessage = null
            }
        }
    }

    val launchBiometric: () -> Unit = {
        val activity = context.findFragmentActivity()
        if (activity != null && canUseBiometric) {
            errorMessage = null
            BiometricHelper.showPrompt(
                activity = activity,
                title = ls.promptUnlockTitle,
                subtitle = ls.promptUnlockSubtitle,
                negativeButtonText = ls.unlockWithPin,
                onSuccess = {
                    AppLockManager.clearLockout(context)
                    AppLockManager.recordActivity(context)
                    onUnlocked()
                },
                onError = { msg ->
                    errorMessage = msg.ifBlank { ls.fingerprintFallbackMsg }
                    showPinPad = true
                },
                onCancelled = {
                    showPinPad = true
                },
            )
        } else {
            showPinPad = true
        }
    }

    // Auto-trigger biometric prompt once on lock screen open for effortless unlock
    LaunchedEffect(canUseBiometric) {
        if (canUseBiometric) {
            delay(250L)
            launchBiometric()
        }
    }

    // Prevent Back button from bypassing the lock screen; minimize app instead.
    BackHandler(enabled = true) {
        context.findFragmentActivity()?.moveTaskToBack(true)
    }

    val submitPin: (String) -> Unit = { candidate ->
        if (lockoutSeconds > 0) {
            errorMessage = ls.pinLockedOutError(lockoutSeconds)
            pinInput = ""
        } else {
            when (val result = AppLockManager.verifyPin(context, candidate)) {
                PinCheckResult.Success -> {
                    errorMessage = null
                    pinInput = ""
                    onUnlocked()
                }
                is PinCheckResult.Wrong -> {
                    errorMessage = ls.pinWrongError(result.attemptsLeft)
                    pinInput = ""
                }
                is PinCheckResult.LockedOut -> {
                    lockoutSeconds = result.secondsRemaining
                    errorMessage = ls.pinLockedOutError(result.secondsRemaining)
                    pinInput = ""
                }
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("app_lock_overlay"),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 440.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Surface(
                modifier = Modifier.size(84.dp),
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                border = BorderStroke(2.dp, MaterialTheme.colorScheme.primary),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (canUseBiometric && !showPinPad) {
                            Icons.Default.Fingerprint
                        } else {
                            Icons.Default.Lock
                        },
                        contentDescription = ls.lockScreenTitle,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(46.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = ls.lockScreenTitle,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = ls.lockScreenSubtitle,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )

            Spacer(modifier = Modifier.height(24.dp))

            if (canUseBiometric && !showPinPad) {
                Button(
                    onClick = launchBiometric,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 58.dp)
                        .testTag("unlock_fingerprint_button"),
                ) {
                    Icon(
                        imageVector = Icons.Default.Fingerprint,
                        contentDescription = null,
                        modifier = Modifier.size(26.dp),
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = ls.unlockWithFingerprint,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedButton(
                    onClick = {
                        errorMessage = null
                        showPinPad = true
                    },
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 54.dp)
                        .testTag("switch_to_pin_button"),
                ) {
                    Icon(
                        imageVector = Icons.Default.Pin,
                        contentDescription = null,
                        modifier = Modifier.size(22.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = ls.unlockWithPin,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            } else {
                // 4-Digit PIN Dot Indicators
                Row(
                    horizontalArrangement = Arrangement.spacedBy(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(vertical = 8.dp),
                ) {
                    repeat(4) { index ->
                        val filled = index < pinInput.length
                        Box(
                            modifier = Modifier
                                .size(20.dp)
                                .clip(CircleShape)
                                .background(
                                    if (filled) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.surfaceVariant
                                ),
                        )
                    }
                }

                AnimatedVisibility(visible = !errorMessage.isNullOrBlank() || lockoutSeconds > 0) {
                    Text(
                        text = if (lockoutSeconds > 0) ls.pinLockedOutError(lockoutSeconds)
                        else errorMessage.orEmpty(),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.error,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(top = 6.dp, bottom = 4.dp),
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                PinKeypad(
                    enabled = lockoutSeconds == 0,
                    clearDesc = ls.clearPinDesc,
                    backspaceDesc = ls.deleteDigitDesc,
                    onDigit = { digit ->
                        if (pinInput.length < 4 && lockoutSeconds == 0) {
                            errorMessage = null
                            val updated = pinInput + digit
                            pinInput = updated
                            if (updated.length == 4) {
                                submitPin(updated)
                            }
                        }
                    },
                    onClear = {
                        pinInput = ""
                        errorMessage = null
                    },
                    onBackspace = {
                        if (pinInput.isNotEmpty()) {
                            pinInput = pinInput.dropLast(1)
                            errorMessage = null
                        }
                    },
                )

                if (canUseBiometric) {
                    Spacer(modifier = Modifier.height(14.dp))
                    OutlinedButton(
                        onClick = launchBiometric,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .testTag("pin_use_fingerprint_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Fingerprint,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = ls.useFingerprintInstead,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))
            Text(
                text = s.appName,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun PinKeypad(
    enabled: Boolean,
    clearDesc: String,
    backspaceDesc: String,
    onDigit: (String) -> Unit,
    onClear: () -> Unit,
    onBackspace: () -> Unit,
) {
    val rows = listOf(
        listOf("1", "2", "3"),
        listOf("4", "5", "6"),
        listOf("7", "8", "9"),
        listOf("C", "0", "B"),
    )

    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxWidth(),
    ) {
        rows.forEach { row ->
            Row(
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                row.forEach { key ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (key == "C" || key == "B") {
                            MaterialTheme.colorScheme.surfaceVariant
                        } else {
                            MaterialTheme.colorScheme.surface
                        },
                        border = BorderStroke(1.dp, LedgerTheme.colors.gridLine),
                        modifier = Modifier
                            .weight(1f)
                            .height(62.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(enabled = enabled) {
                                when (key) {
                                    "C" -> onClear()
                                    "B" -> onBackspace()
                                    else -> onDigit(key)
                                }
                            }
                            .testTag("pin_key_$key"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            when (key) {
                                "C" -> Icon(
                                    imageVector = Icons.Default.Clear,
                                    contentDescription = clearDesc,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(26.dp),
                                )
                                "B" -> Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Backspace,
                                    contentDescription = backspaceDesc,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(24.dp),
                                )
                                else -> Text(
                                    text = key,
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (enabled) MaterialTheme.colorScheme.onSurface
                                    else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
