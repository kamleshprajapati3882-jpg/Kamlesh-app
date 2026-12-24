package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Password
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.phone.PhoneControlManager
import com.example.data.security.LinkSafetyReport
import com.example.data.security.SecurityEngine
import com.example.ui.components.HoloCard
import com.example.ui.components.StatusBadge
import com.example.ui.components.StudioHeader
import com.example.ui.theme.GoluDesign
import com.example.ui.viewmodel.GoluUiState

@Composable
fun SecurityScreen(
    state: GoluUiState,
    phoneControl: PhoneControlManager,
    onBack: () -> Unit,
    onSetVaultPin: (String) -> Unit,
    onAddPrivateNote: (String, String) -> Unit,
    onDeletePrivateNote: (Long) -> Unit,
    onNotify: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }
    val colors = GoluDesign.colors
    val context = LocalContext.current

    val hasPin = state.settings.vaultPinHash.isNotBlank() && state.settings.vaultPinSalt.isNotBlank()
    var unlocked by remember { mutableStateOf(false) }
    var pinInput by remember { mutableStateOf("") }
    var noteTitle by remember { mutableStateOf("") }
    var noteBody by remember { mutableStateOf("") }

    var pwdLen by remember { mutableFloatStateOf(16f) }
    var generatedPair by remember { mutableStateOf(SecurityEngine.generatePassword(16)) }

    var urlInput by remember { mutableStateOf("") }
    var urlReport by remember { mutableStateOf<LinkSafetyReport?>(null) }

    val permissions = remember(context) { SecurityEngine.inspectAppPermissions(context) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 112.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            StudioHeader(
                title = "Security Vault",
                subtitle = "Salted PIN notes, passwords & link check",
                badgeLabel = "OFFLINE",
                badgeColor = colors.accentSuccess,
                onBack = onBack
            )
        }

        // PIN-Locked Private Notes Vault
        item {
            HoloCard(modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                if (unlocked) Icons.Rounded.LockOpen else Icons.Rounded.Lock,
                                contentDescription = null,
                                tint = colors.glowPrimary
                            )
                            Text("Private Notes Vault", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                        }
                        StatusBadge(
                            label = if (unlocked) "UNLOCKED" else "LOCKED",
                            accentColor = if (unlocked) colors.accentSuccess else colors.accentWarn,
                            pulsing = false
                        )
                    }

                    if (!unlocked) {
                        Text(
                            if (hasPin) "Enter your vault PIN (salted SHA-256 verified locally)."
                            else "Create a 4–8 digit PIN to lock private local notes.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary
                        )
                        OutlinedTextField(
                            value = pinInput,
                            onValueChange = { pinInput = it.filter { c -> c.isDigit() }.take(8) },
                            label = { Text(if (hasPin) "Enter PIN" else "New PIN (4–8 digits)") },
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("vault_pin_input")
                        )
                        Button(
                            onClick = {
                                if (!hasPin) {
                                    if (pinInput.length < 4) {
                                        onNotify("PIN must be at least 4 digits")
                                    } else {
                                        onSetVaultPin(pinInput)
                                        pinInput = ""
                                        unlocked = true
                                    }
                                } else {
                                    val ok = SecurityEngine.verifyPin(
                                        pinInput,
                                        state.settings.vaultPinSalt,
                                        state.settings.vaultPinHash
                                    )
                                    if (ok) {
                                        unlocked = true
                                        pinInput = ""
                                        onNotify("Vault unlocked")
                                    } else {
                                        onNotify("Incorrect PIN")
                                    }
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = colors.glowPrimary, contentColor = colors.voidBg),
                            modifier = Modifier.fillMaxWidth().testTag("vault_pin_submit")
                        ) {
                            Text(if (hasPin) "Unlock Vault" else "Set PIN & Open Vault")
                        }
                    } else {
                        OutlinedTextField(
                            value = noteTitle,
                            onValueChange = { noteTitle = it },
                            label = { Text("Secret note title") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("vault_note_title")
                        )
                        OutlinedTextField(
                            value = noteBody,
                            onValueChange = { noteBody = it },
                            label = { Text("Content (stored locally on device)") },
                            minLines = 2,
                            modifier = Modifier.fillMaxWidth().testTag("vault_note_body")
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            Button(
                                onClick = {
                                    if (noteTitle.isBlank() && noteBody.isBlank()) return@Button
                                    onAddPrivateNote(noteTitle.trim().ifBlank { "Private Note" }, noteBody.trim())
                                    noteTitle = ""
                                    noteBody = ""
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = colors.glowPrimary, contentColor = colors.voidBg),
                                modifier = Modifier.weight(1f).testTag("vault_note_save")
                            ) {
                                Text("Save Note")
                            }
                            OutlinedButton(
                                onClick = { unlocked = false },
                                modifier = Modifier.testTag("vault_lock_btn")
                            ) {
                                Text("Lock")
                            }
                        }
                        Text(
                            "Note: Room protects entries behind the SHA-256 PIN gate in-app; Android Keystore hardware encryption is recommended before storing high-value credentials.",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textTertiary
                        )
                    }
                }
            }
        }

        if (unlocked && state.privateNotes.isNotEmpty()) {
            items(state.privateNotes, key = { it.id }) { note ->
                HoloCard(modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(note.title, style = MaterialTheme.typography.titleSmall, color = colors.glowCore)
                            Text(note.content, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                        }
                        IconButton(onClick = { onDeletePrivateNote(note.id) }) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Delete private note", tint = colors.textTertiary)
                        }
                    }
                }
            }
        }

        // Strong Password Generator
        item {
            HoloCard(modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Password, contentDescription = null, tint = colors.glowPrimary)
                            Text("Password Generator", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                        }
                        StatusBadge(label = "${generatedPair.second} BITS", accentColor = colors.accentSuccess, pulsing = false)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            generatedPair.first,
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.glowCore,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = {
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                cm.setPrimaryClip(ClipData.newPlainText("NOVA Password", generatedPair.first))
                                onNotify("Password copied to clipboard")
                            },
                            modifier = Modifier.testTag("copy_password_btn")
                        ) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy password", tint = colors.glowPrimary)
                        }
                    }
                    Text("Length: ${pwdLen.toInt()}", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                    Slider(
                        value = pwdLen,
                        onValueChange = { pwdLen = it },
                        valueRange = 8f..32f
                    )
                    Button(
                        onClick = { generatedPair = SecurityEngine.generatePassword(pwdLen.toInt()) },
                        colors = ButtonDefaults.buttonColors(containerColor = colors.glowPrimary, contentColor = colors.voidBg),
                        modifier = Modifier.fillMaxWidth().testTag("generate_password_btn")
                    ) {
                        Text("Generate Secure Password")
                    }
                }
            }
        }

        // Suspicious Link Heuristic Checker
        item {
            HoloCard(modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Security, contentDescription = null, tint = colors.glowPrimary)
                        Text("Offline Suspicious Link Check", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    }
                    OutlinedTextField(
                        value = urlInput,
                        onValueChange = { urlInput = it },
                        label = { Text("Paste URL to inspect locally") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("link_check_input")
                    )
                    Button(
                        onClick = { urlReport = SecurityEngine.inspectUrl(urlInput) },
                        colors = ButtonDefaults.buttonColors(containerColor = colors.glowPrimary, contentColor = colors.voidBg),
                        modifier = Modifier.fillMaxWidth().testTag("link_check_btn")
                    ) {
                        Text("Analyze Link Heuristics")
                    }
                    urlReport?.let { rep ->
                        StatusBadge(
                            label = "RISK: ${rep.riskLevel}",
                            accentColor = when (rep.riskLevel) {
                                "LOW" -> colors.accentSuccess
                                else -> colors.accentWarn
                            },
                            pulsing = false
                        )
                        rep.findings.forEach { line ->
                            Text("• $line", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                        }
                    }
                }
            }
        }

        // Live App Permissions Audit + Emergency Shortcuts
        item {
            HoloCard(modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.VerifiedUser, contentDescription = null, tint = colors.glowPrimary)
                        Text("Live Permission Audit (${permissions.size})", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    }
                    permissions.forEach { p ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(p.permissionName, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                            Text(
                                if (p.isGranted) "GRANTED" else "NOT GRANTED",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (p.isGranted) colors.accentSuccess else colors.textTertiary
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = {
                                phoneControl.openAppSettings()
                                    .onFailure { onNotify(it.message ?: "Unable to open settings") }
                            },
                            modifier = Modifier.weight(1f).testTag("open_app_perms_btn")
                        ) {
                            Icon(Icons.Rounded.Settings, contentDescription = null)
                            Text(" Manage")
                        }
                        OutlinedButton(
                            onClick = {
                                phoneControl.openDialer("112")
                                    .onFailure { onNotify(it.message ?: "Dialer unavailable") }
                            },
                            modifier = Modifier.weight(1f).testTag("emergency_dial_btn")
                        ) {
                            Icon(Icons.Rounded.Phone, contentDescription = null)
                            Text(" Dial 112")
                        }
                    }
                }
            }
        }
    }
}
