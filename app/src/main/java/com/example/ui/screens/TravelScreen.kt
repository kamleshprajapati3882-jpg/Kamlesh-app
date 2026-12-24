package com.example.ui.screens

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
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Directions
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Luggage
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.PackingItemEntity
import com.example.data.phone.PhoneControlManager
import com.example.ui.components.HoloCard
import com.example.ui.components.StatusBadge
import com.example.ui.components.StudioHeader
import com.example.ui.theme.GoluDesign
import com.example.ui.viewmodel.GoluUiState
import java.util.Locale

@Composable
fun TravelScreen(
    state: GoluUiState,
    phoneControl: PhoneControlManager,
    onBack: () -> Unit,
    onAddPacking: (String, String) -> Unit,
    onTogglePacked: (PackingItemEntity) -> Unit,
    onDeletePacking: (Long) -> Unit,
    onNotify: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }
    val colors = GoluDesign.colors

    var destinationInput by remember { mutableStateOf("") }
    var tripName by remember { mutableStateOf("Weekend Trip") }
    var itemInput by remember { mutableStateOf("") }

    var daysText by remember { mutableStateOf("3") }
    var stayPerDayText by remember { mutableStateOf("2000") }
    var foodPerDayText by remember { mutableStateOf("800") }
    var transportText by remember { mutableStateOf("1500") }

    val days = daysText.toIntOrNull()?.coerceAtLeast(1) ?: 1
    val stay = stayPerDayText.toDoubleOrNull() ?: 0.0
    val food = foodPerDayText.toDoubleOrNull() ?: 0.0
    val transport = transportText.toDoubleOrNull() ?: 0.0
    val totalEstimate = (stay + food) * days + transport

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
                title = "Travel Planner",
                subtitle = "Packing list, trip budget & Maps handoff",
                badgeLabel = "HYBRID",
                badgeColor = colors.accentWarn,
                onBack = onBack
            )
        }

        // Maps & Directions handoff
        item {
            HoloCard(modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Explore, contentDescription = null, tint = colors.glowPrimary)
                        Text("Route & Nearby Places", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    }
                    OutlinedTextField(
                        value = destinationInput,
                        onValueChange = { destinationInput = it },
                        label = { Text("Destination or place (e.g. Mumbai Airport)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("travel_dest_input")
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = {
                                val d = destinationInput.trim()
                                if (d.isEmpty()) return@Button
                                phoneControl.openDirections(d)
                                    .onFailure { onNotify(it.message ?: "Maps app unavailable") }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = colors.glowPrimary, contentColor = colors.voidBg),
                            modifier = Modifier.weight(1f).testTag("travel_directions_btn")
                        ) {
                            Icon(Icons.Rounded.Directions, contentDescription = null)
                            Text(" Directions")
                        }
                        OutlinedButton(
                            onClick = {
                                val d = destinationInput.trim().ifBlank { "hotels near me" }
                                phoneControl.openMapsSearch(d)
                                    .onFailure { onNotify(it.message ?: "Maps app unavailable") }
                            },
                            modifier = Modifier.weight(1f).testTag("travel_search_btn")
                        ) {
                            Text("Find Nearby")
                        }
                    }
                    Text(
                        "Live turn-by-turn navigation opens Google Maps / your default maps app (internet required for live traffic).",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textTertiary
                    )
                }
            }
        }

        // Offline Trip Budget Estimator
        item {
            HoloCard(modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Offline Trip Budget", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                        StatusBadge(label = "OFFLINE", accentColor = colors.accentSuccess, pulsing = false)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = daysText,
                            onValueChange = { daysText = it.filter { c -> c.isDigit() } },
                            label = { Text("Days") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = transportText,
                            onValueChange = { transportText = it },
                            label = { Text("Transport ₹") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = stayPerDayText,
                            onValueChange = { stayPerDayText = it },
                            label = { Text("Stay/day ₹") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = foodPerDayText,
                            onValueChange = { foodPerDayText = it },
                            label = { Text("Food/day ₹") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Text(
                        String.format(Locale.US, "Estimated Total: ₹%.0f (₹%.0f/day avg)", totalEstimate, totalEstimate / days),
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.glowCore
                    )
                }
            }
        }

        // Packing Checklist
        item {
            HoloCard(modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Luggage, contentDescription = null, tint = colors.glowPrimary)
                        Text("Packing Checklist", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    }
                    OutlinedTextField(
                        value = tripName,
                        onValueChange = { tripName = it },
                        label = { Text("Trip name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = itemInput,
                        onValueChange = { itemInput = it },
                        label = { Text("Item (e.g. Charger, ID Card, Meds)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("packing_item_input")
                    )
                    Button(
                        onClick = {
                            if (itemInput.isBlank()) return@Button
                            onAddPacking(tripName.trim().ifBlank { "Trip" }, itemInput.trim())
                            itemInput = ""
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = colors.glowPrimary, contentColor = colors.voidBg),
                        modifier = Modifier.fillMaxWidth().testTag("packing_add_btn")
                    ) {
                        Text("Add to Checklist")
                    }
                }
            }
        }

        if (state.packingItems.isNotEmpty()) {
            item {
                Text(
                    "PACKED ${state.packingItems.count { it.isPacked }} / ${state.packingItems.size}",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.glowPrimary,
                    modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)
                )
            }
            items(state.packingItems, key = { it.id }) { item ->
                HoloCard(
                    onClick = { onTogglePacked(item) },
                    modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        IconButton(onClick = { onTogglePacked(item) }) {
                            Icon(
                                Icons.Rounded.CheckCircle,
                                contentDescription = "Toggle packed",
                                tint = if (item.isPacked) colors.accentSuccess else colors.textTertiary
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                item.itemName,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (item.isPacked) colors.textSecondary else colors.textPrimary
                            )
                            Text(item.tripName, style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
                        }
                        IconButton(onClick = { onDeletePacking(item.id) }) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Delete item", tint = colors.textTertiary)
                        }
                    }
                }
            }
        }
    }
}
