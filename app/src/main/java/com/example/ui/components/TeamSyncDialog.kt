package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.cloud.SyncPreferences
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.LedgerTheme

@Composable
fun TeamSyncDialog(
    userName: String,
    userEmail: String,
    currentTeamCode: String,
    onSaveTeamCode: (String) -> Unit,
    onSignOut: () -> Unit,
    onDismiss: () -> Unit,
) {
    val s = LocalAppStrings.current
    var codeInput by remember(currentTeamCode) { mutableStateOf(currentTeamCode) }
    var codeError by remember { mutableStateOf<String?>(null) }

    val title = when (s.language) {
        AppLanguage.EN -> "Cloud Sync & Team"
        AppLanguage.HI -> "क्लाउड सिंक व टीम"
        AppLanguage.MR -> "क्लाउड सिंक व टीम"
    }
    val codeLabel = when (s.language) {
        AppLanguage.EN -> "Team / Group Code"
        AppLanguage.HI -> "टीम / ग्रुप कोड"
        AppLanguage.MR -> "टीम / ग्रुप कोड"
    }
    val codeHint = when (s.language) {
        AppLanguage.EN -> "Workers with the same code see the exact same live sheet."
        AppLanguage.HI -> "समान कोड वाले सभी फोन पर एक ही लाइव शीट दिखेगी।"
        AppLanguage.MR -> "समान कोड असलेल्या सर्व फोनवर एकच लाईव्ह शीट दिसेल."
    }
    val applyText = when (s.language) {
        AppLanguage.EN -> "Join Team"
        AppLanguage.HI -> "टीम कोड बदलें"
        AppLanguage.MR -> "टीम कोड बदला"
    }
    val signOutText = when (s.language) {
        AppLanguage.EN -> "Sign Out"
        AppLanguage.HI -> "साइन आउट"
        AppLanguage.MR -> "साइन आउट"
    }
    val invalidCodeError = when (s.language) {
        AppLanguage.EN -> "Use 3–40 letters, numbers, hyphens, or underscores."
        AppLanguage.HI -> "3–40 अक्षर, अंक, - या _ का उपयोग करें।"
        AppLanguage.MR -> "3–40 अक्षरे, अंक, - किंवा _ वापरा."
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Groups,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(26.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(text = title, style = MaterialTheme.typography.titleLarge)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, LedgerTheme.colors.gridLine),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Default.AccountCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(36.dp),
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = userName,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            if (userEmail.isNotBlank()) {
                                Text(
                                    text = userEmail,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = codeInput,
                    onValueChange = {
                        codeInput = it
                        codeError = null
                    },
                    label = { Text(codeLabel) },
                    placeholder = { Text(SyncPreferences.DEFAULT_TEAM_CODE) },
                    singleLine = true,
                    isError = codeError != null,
                    supportingText = {
                        Text(codeError ?: codeHint)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("team_code_input"),
                )

                Button(
                    onClick = {
                        val sanitized = SyncPreferences.sanitizeTeamCode(codeInput)
                        if (!SyncPreferences.isValidTeamCode(sanitized)) {
                            codeError = invalidCodeError
                        } else {
                            onSaveTeamCode(sanitized)
                            onDismiss()
                        }
                    },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("save_team_code_button"),
                ) {
                    Text(applyText, fontWeight = FontWeight.Bold)
                }

                HorizontalDivider(color = LedgerTheme.colors.gridLine)

                OutlinedButton(
                    onClick = {
                        onDismiss()
                        onSignOut()
                    },
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.error,
                    ),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("sign_out_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Logout,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(signOutText, fontWeight = FontWeight.SemiBold)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(s.closeBtn)
            }
        },
    )
}
