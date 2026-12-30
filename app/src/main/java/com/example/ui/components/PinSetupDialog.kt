package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pin
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.security.AppLockManager
import com.example.data.security.PinCheckResult
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.i18n.lockStringsFor
import com.example.ui.theme.LedgerNumberLarge

enum class PinDialogMode {
    SET_NEW_FOR_ENABLE,
    CHANGE_PIN,
    VERIFY_TO_DISABLE,
}

private enum class PinDialogStep {
    VERIFY_CURRENT,
    ENTER_NEW,
    CONFIRM_NEW,
}

@Composable
fun PinSetupDialog(
    mode: PinDialogMode,
    onSetPinComplete: (String) -> Unit,
    onVerifiedToDisable: () -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val s = LocalAppStrings.current
    val ls = remember(s.language) { lockStringsFor(s.language) }

    var step by remember(mode) {
        mutableStateOf(
            when (mode) {
                PinDialogMode.SET_NEW_FOR_ENABLE -> PinDialogStep.ENTER_NEW
                PinDialogMode.CHANGE_PIN -> PinDialogStep.VERIFY_CURRENT
                PinDialogMode.VERIFY_TO_DISABLE -> PinDialogStep.VERIFY_CURRENT
            }
        )
    }

    var pinField by remember { mutableStateOf("") }
    var pendingNewPin by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }

    val title = when (step) {
        PinDialogStep.VERIFY_CURRENT -> ls.enterCurrentPinTitle
        PinDialogStep.ENTER_NEW -> if (mode == PinDialogMode.CHANGE_PIN) ls.enterNewPinTitle else ls.setPinTitle
        PinDialogStep.CONFIRM_NEW -> ls.confirmPinTitle
    }

    val confirmLabel = when (step) {
        PinDialogStep.VERIFY_CURRENT -> ls.verifyBtn
        PinDialogStep.ENTER_NEW -> ls.nextBtn
        PinDialogStep.CONFIRM_NEW -> ls.savePinBtn
    }

    val handleSubmit: () -> Unit = {
        if (!AppLockManager.isValidPin(pinField)) {
            errorText = ls.pinFourDigitsError
        } else {
            when (step) {
                PinDialogStep.VERIFY_CURRENT -> {
                    when (val result = AppLockManager.verifyPin(context, pinField)) {
                        PinCheckResult.Success -> {
                            errorText = null
                            pinField = ""
                            if (mode == PinDialogMode.VERIFY_TO_DISABLE) {
                                onVerifiedToDisable()
                            } else {
                                step = PinDialogStep.ENTER_NEW
                            }
                        }
                        is PinCheckResult.Wrong -> {
                            errorText = ls.pinWrongError(result.attemptsLeft)
                            pinField = ""
                        }
                        is PinCheckResult.LockedOut -> {
                            errorText = ls.pinLockedOutError(result.secondsRemaining)
                            pinField = ""
                        }
                    }
                }
                PinDialogStep.ENTER_NEW -> {
                    pendingNewPin = pinField
                    pinField = ""
                    errorText = null
                    step = PinDialogStep.CONFIRM_NEW
                }
                PinDialogStep.CONFIRM_NEW -> {
                    if (pinField != pendingNewPin) {
                        errorText = ls.pinMismatchError
                        pinField = ""
                    } else {
                        errorText = null
                        onSetPinComplete(pendingNewPin)
                    }
                }
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Default.Pin,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
            )
        },
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                textAlign = TextAlign.Center,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = ls.pinStepHint,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                OutlinedTextField(
                    value = pinField,
                    onValueChange = { raw ->
                        val digits = raw.filter { it in '0'..'9' }.take(4)
                        pinField = digits
                        errorText = null
                    },
                    placeholder = { Text(ls.pinPlaceholder, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center) },
                    singleLine = true,
                    isError = errorText != null,
                    supportingText = errorText?.let { msg -> { Text(msg) } },
                    visualTransformation = PasswordVisualTransformation(),
                    textStyle = LedgerNumberLarge.copy(textAlign = TextAlign.Center),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("pin_setup_input"),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = handleSubmit,
                enabled = pinField.length == 4,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("pin_setup_confirm_button"),
            ) {
                Text(confirmLabel, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Text(s.cancel)
            }
        },
    )
}
