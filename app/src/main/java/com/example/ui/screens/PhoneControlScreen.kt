package com.example.ui.screens

import android.media.AudioManager
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CellTower
import androidx.compose.material.icons.rounded.FlashlightOff
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.phone.PhoneControlManager
import com.example.ui.components.HoloCard
import com.example.ui.components.StudioHeader
import com.example.ui.theme.GoluDesign
import com.example.ui.viewmodel.GoluUiState

@Composable
fun PhoneControlScreen(
    state: GoluUiState,
    phoneControl: PhoneControlManager,
    onBack: () -> Unit,
    onNotify: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }
    val colors = GoluDesign.colors
    var torchOn by rememberSaveable { mutableStateOf(phoneControl.isTorchOn()) }
    var mediaVol by remember { mutableFloatStateOf(phoneControl.getVolumeRatio(AudioManager.STREAM_MUSIC)) }
    var ringVol by remember { mutableFloatStateOf(phoneControl.getVolumeRatio(AudioManager.STREAM_RING)) }
    var appQuery by rememberSaveable { mutableStateOf("") }

    val installedApps = remember { phoneControl.listInstalledApps() }
    val filteredApps by remember(installedApps, appQuery) {
        derivedStateOf {
            if (appQuery.isBlank()) installedApps.take(16)
            else installedApps.filter {
                it.label.contains(appQuery, ignoreCase = true) ||
                    it.packageName.contains(appQuery, ignoreCase = true)
            }.take(24)
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 108.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            StudioHeader(
                title = "Phone Control",
                subtitle = "Real Android shortcuts, torch, volume & apps",
                badgeLabel = "OFFLINE",
                onBack = onBack
            )
        }

        // Quick App & System Shortcuts
        item {
            HoloCard(modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("QUICK LAUNCH & SYSTEM SHORTCUTS", style = MaterialTheme.typography.labelMedium, color = colors.glowPrimary)
                    val row1 = listOf(
                        Triple("YouTube", Icons.Rounded.OpenInNew) { phoneControl.openYouTube() },
                        Triple("WhatsApp", Icons.Rounded.OpenInNew) { phoneControl.openWhatsApp() },
                        Triple("Instagram", Icons.Rounded.OpenInNew) { phoneControl.openInstagram() }
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        row1.forEach { (label, icon, act) ->
                            Button(
                                onClick = { act().onSuccess(onNotify).onFailure { onNotify(it.message ?: "Failed") } },
                                colors = ButtonDefaults.buttonColors(containerColor = colors.surfaceElevated, contentColor = colors.glowCore),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) { Text(label, maxLines = 1) }
                        }
                    }
                    val row2 = listOf(
                        Triple("Camera", Icons.Rounded.CameraAlt) { phoneControl.openCamera() },
                        Triple("Gallery", Icons.Rounded.PhotoLibrary) { phoneControl.openGallery() },
                        Triple("Settings", Icons.Rounded.Settings) { phoneControl.openSettings() }
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        row2.forEach { (label, icon, act) ->
                            Button(
                                onClick = { act().onSuccess(onNotify).onFailure { onNotify(it.message ?: "Failed") } },
                                colors = ButtonDefaults.buttonColors(containerColor = colors.surfaceElevated, contentColor = colors.textPrimary),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.size(4.dp))
                                Text(label, maxLines = 1)
                            }
                        }
                    }
                    val row3 = listOf(
                        Triple("Wi-Fi", Icons.Rounded.Wifi) { phoneControl.openWifiSettings() },
                        Triple("Bluetooth", Icons.Rounded.Bluetooth) { phoneControl.openBluetoothSettings() },
                        Triple("Data", Icons.Rounded.CellTower) { phoneControl.openMobileDataSettings() }
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        row3.forEach { (label, icon, act) ->
                            Button(
                                onClick = { act().onSuccess(onNotify).onFailure { onNotify(it.message ?: "Failed") } },
                                colors = ButtonDefaults.buttonColors(containerColor = colors.surfaceDeep, contentColor = colors.glowPrimary),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.size(4.dp))
                                Text(label, maxLines = 1)
                            }
                        }
                    }
                }
            }
        }

        // Torch & Volume Controls
        item {
            HoloCard(modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = {
                            val next = !torchOn
                            phoneControl.toggleTorch(next)
                                .onSuccess {
                                    torchOn = it
                                    onNotify(if (it) "Torch turned ON" else "Torch turned OFF")
                                }
                                .onFailure { onNotify(it.message ?: "Torch unavailable") }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (torchOn) colors.accentWarn else colors.glowPrimary,
                            contentColor = colors.voidBg
                        ),
                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("torch_toggle_button")
                    ) {
                        Icon(if (torchOn) Icons.Rounded.FlashlightOff else Icons.Rounded.FlashlightOn, contentDescription = null)
                        Spacer(Modifier.size(8.dp))
                        Text(if (torchOn) "Turn Torch OFF" else "Turn Torch ON")
                    }

                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.VolumeUp, contentDescription = null, tint = colors.glowPrimary)
                        Text("Media Volume (${(mediaVol * 100).toInt()}%)", style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                    }
                    Slider(
                        value = mediaVol,
                        onValueChange = { v ->
                            mediaVol = v
                            phoneControl.setVolumeRatio(v, AudioManager.STREAM_MUSIC)
                        },
                        colors = SliderDefaults.colors(thumbColor = colors.glowPrimary, activeTrackColor = colors.glowPrimary)
                    )

                    Text("Ring Volume (${(ringVol * 100).toInt()}%)", style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                    Slider(
                        value = ringVol,
                        onValueChange = { v ->
                            ringVol = v
                            phoneControl.setVolumeRatio(v, AudioManager.STREAM_RING)
                        },
                        colors = SliderDefaults.colors(thumbColor = colors.glowSecondary, activeTrackColor = colors.glowSecondary)
                    )

                    Text(
                        text = "Screenshot note: Android 11+ restricts background apps from capturing screenshots without an AccessibilityService. Use your phone's Power + Volume Down gesture. • Battery ${state.telemetry.batteryPercent}% (${state.telemetry.chargingSource})",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textTertiary
                    )
                }
            }
        }

        // Installed App Search & Launcher
        item {
            OutlinedTextField(
                value = appQuery,
                onValueChange = { appQuery = it },
                placeholder = { Text("Search ${installedApps.size} installed apps...", color = colors.textTertiary) },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = colors.glowPrimary) },
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = colors.glowPrimary,
                    unfocusedBorderColor = colors.borderSubtle,
                    focusedContainerColor = colors.surfaceDeep,
                    unfocusedContainerColor = colors.surfaceDeep,
                    focusedTextColor = colors.textPrimary,
                    unfocusedTextColor = colors.textPrimary
                ),
                modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp).testTag("app_search_input")
            )
        }

        items(filteredApps, key = { it.packageName }) { app ->
            HoloCard(
                contentPadding = 12.dp,
                onClick = { phoneControl.launchApp(app.packageName).onSuccess(onNotify).onFailure { onNotify(it.message ?: "Error") } },
                modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(app.label, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                        Text(app.packageName, style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
                    }
                    Icon(Icons.Rounded.OpenInNew, contentDescription = "Launch ${app.label}", tint = colors.glowPrimary)
                }
            }
        }
    }
}
