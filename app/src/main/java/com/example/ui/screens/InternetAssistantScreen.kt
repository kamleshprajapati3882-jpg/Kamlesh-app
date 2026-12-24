package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.CurrencyExchange
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.internet.LiveCurrencyReport
import com.example.data.internet.LiveInfoService
import com.example.data.internet.LiveWeatherReport
import com.example.data.phone.PhoneControlManager
import com.example.ui.components.HoloCard
import com.example.ui.components.StatusBadge
import com.example.ui.components.StudioHeader
import com.example.ui.theme.GoluDesign
import com.example.ui.viewmodel.GoluUiState
import kotlinx.coroutines.launch
import java.net.URLEncoder
import java.util.Locale

@Composable
fun InternetAssistantScreen(
    state: GoluUiState,
    phoneControl: PhoneControlManager,
    onBack: () -> Unit,
    onToggleOfflineLock: (Boolean) -> Unit,
    onNotify: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }
    val colors = GoluDesign.colors
    val scope = rememberCoroutineScope()

    val isLockedOffline = state.settings.offlineOnlyLock
    val hasInternet = state.telemetry.isNetworkAvailable

    var cityInput by remember { mutableStateOf("Pune") }
    var weatherReport by remember { mutableStateOf<LiveWeatherReport?>(null) }
    var weatherLoading by remember { mutableStateOf(false) }
    var weatherError by remember { mutableStateOf<String?>(null) }

    var baseCurrency by remember { mutableStateOf("USD") }
    var currencyReport by remember { mutableStateOf<LiveCurrencyReport?>(null) }
    var currencyLoading by remember { mutableStateOf(false) }
    var currencyError by remember { mutableStateOf<String?>(null) }

    var webQuery by remember { mutableStateOf("") }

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
                title = "Live Web Info",
                subtitle = "Free no-key APIs & browser shortcuts",
                badgeLabel = if (isLockedOffline) "BLOCKED" else if (hasInternet) "INTERNET" else "NO NET",
                badgeColor = if (isLockedOffline) colors.accentWarn else if (hasInternet) colors.glowSecondary else colors.accentWarn,
                onBack = onBack
            )
        }

        if (isLockedOffline) {
            item {
                HoloCard(
                    modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            "Offline-Only Lock is Enabled",
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.accentWarn
                        )
                        Text(
                            "Outbound requests to free weather and currency APIs are blocked by your privacy toggle in Settings.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary
                        )
                        Button(
                            onClick = {
                                onToggleOfflineLock(false)
                                onNotify("Offline-Only Lock disabled — live web tools enabled")
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.glowPrimary,
                                contentColor = colors.voidBg
                            ),
                            modifier = Modifier.testTag("internet_unlock_button")
                        ) {
                            Text("Allow Live Web Requests")
                        }
                    }
                }
            }
        }

        // Live Weather (Open-Meteo, free & no API key)
        item {
            HoloCard(modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Cloud, contentDescription = null, tint = colors.glowPrimary)
                            Text("Live Weather (Open-Meteo)", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                        }
                        if (weatherReport != null) {
                            StatusBadge(label = "LIVE", accentColor = colors.accentSuccess, pulsing = false)
                        }
                    }
                    Text(
                        "Free public API • Requires internet • Zero API keys",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                    OutlinedTextField(
                        value = cityInput,
                        onValueChange = { cityInput = it },
                        label = { Text("City name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("weather_city_input")
                    )
                    Button(
                        onClick = {
                            if (isLockedOffline) {
                                weatherError = "Blocked: disable Offline-Only Lock first."
                                return@Button
                            }
                            if (cityInput.isBlank()) return@Button
                            weatherLoading = true
                            weatherError = null
                            scope.launch {
                                LiveInfoService.fetchFreeWeather(cityInput)
                                    .onSuccess { weatherReport = it }
                                    .onFailure { weatherError = it.message ?: "Weather request failed" }
                                weatherLoading = false
                            }
                        },
                        enabled = !weatherLoading,
                        colors = ButtonDefaults.buttonColors(containerColor = colors.glowPrimary, contentColor = colors.voidBg),
                        modifier = Modifier.fillMaxWidth().testTag("weather_fetch_button")
                    ) {
                        if (weatherLoading) {
                            CircularProgressIndicator(strokeWidth = 2.dp, color = colors.voidBg)
                        } else {
                            Text("Fetch Live Weather")
                        }
                    }
                    weatherError?.let {
                        Text(it, style = MaterialTheme.typography.bodySmall, color = colors.accentWarn)
                    }
                    weatherReport?.let { w ->
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(w.city, style = MaterialTheme.typography.titleMedium, color = colors.glowCore)
                            Text(
                                String.format(Locale.US, "%.1f °C  •  Humidity %d%%  •  Wind %.1f km/h", w.temperatureC, w.humidityPct, w.windKmh),
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textPrimary
                            )
                            Text(
                                "Fetched live at ${w.fetchedAt}",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textTertiary
                            )
                        }
                    }
                }
            }
        }

        // Live Currency (open.er-api.com, free & no API key)
        item {
            HoloCard(modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.CurrencyExchange, contentDescription = null, tint = colors.glowPrimary)
                            Text("Live Currency Rates", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                        }
                        if (currencyReport != null) {
                            StatusBadge(label = "LIVE", accentColor = colors.accentSuccess, pulsing = false)
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("USD", "INR", "EUR").forEach { code ->
                            OutlinedButton(
                                onClick = { baseCurrency = code },
                                modifier = Modifier.weight(1f).testTag("currency_base_$code")
                            ) {
                                Text(
                                    code,
                                    color = if (baseCurrency == code) colors.glowCore else colors.textSecondary
                                )
                            }
                        }
                    }
                    Button(
                        onClick = {
                            if (isLockedOffline) {
                                currencyError = "Blocked: disable Offline-Only Lock first."
                                return@Button
                            }
                            currencyLoading = true
                            currencyError = null
                            scope.launch {
                                LiveInfoService.fetchFreeCurrencyRates(baseCurrency)
                                    .onSuccess { currencyReport = it }
                                    .onFailure { currencyError = it.message ?: "Rates request failed" }
                                currencyLoading = false
                            }
                        },
                        enabled = !currencyLoading,
                        colors = ButtonDefaults.buttonColors(containerColor = colors.glowPrimary, contentColor = colors.voidBg),
                        modifier = Modifier.fillMaxWidth().testTag("currency_fetch_button")
                    ) {
                        if (currencyLoading) {
                            CircularProgressIndicator(strokeWidth = 2.dp, color = colors.voidBg)
                        } else {
                            Text("Fetch Rates for 1 $baseCurrency")
                        }
                    }
                    currencyError?.let {
                        Text(it, style = MaterialTheme.typography.bodySmall, color = colors.accentWarn)
                    }
                    currencyReport?.let { rep ->
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            rep.rates.entries.forEach { (code, value) ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("1 ${rep.base} → $code", style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
                                    Text(String.format(Locale.US, "%.4f", value), style = MaterialTheme.typography.bodyMedium, color = colors.glowCore)
                                }
                            }
                            Text(
                                "Source: open.er-api.com • Fetched live at ${rep.fetchedAt}",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textTertiary
                            )
                        }
                    }
                }
            }
        }

        // Browser-assisted Web Search, YouTube, Maps & Direct URL
        item {
            HoloCard(modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Language, contentDescription = null, tint = colors.glowPrimary)
                        Text("Web Search & Browser Shortcuts", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    }
                    OutlinedTextField(
                        value = webQuery,
                        onValueChange = { webQuery = it },
                        label = { Text("Search query, place, or website URL") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("web_query_input")
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = {
                                val q = webQuery.trim()
                                if (q.isEmpty()) return@OutlinedButton
                                val enc = URLEncoder.encode(q, "UTF-8")
                                phoneControl.openUrl("https://www.google.com/search?q=$enc")
                                    .onFailure { onNotify(it.message ?: "No browser app found") }
                            },
                            modifier = Modifier.weight(1f).testTag("web_google_search_btn")
                        ) {
                            Icon(Icons.Rounded.Search, contentDescription = null)
                            Spacer(Modifier.widthIn(min = 4.dp))
                            Text("Google")
                        }
                        OutlinedButton(
                            onClick = {
                                val q = webQuery.trim()
                                if (q.isEmpty()) return@OutlinedButton
                                val enc = URLEncoder.encode(q, "UTF-8")
                                phoneControl.openUrl("https://www.youtube.com/results?search_query=$enc")
                                    .onFailure { onNotify(it.message ?: "Unable to open YouTube") }
                            },
                            modifier = Modifier.weight(1f).testTag("web_youtube_search_btn")
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                            Spacer(Modifier.widthIn(min = 4.dp))
                            Text("YouTube")
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = {
                                val q = webQuery.trim()
                                if (q.isEmpty()) return@OutlinedButton
                                phoneControl.openMapsSearch(q)
                                    .onFailure { onNotify(it.message ?: "Maps app unavailable") }
                            },
                            modifier = Modifier.weight(1f).testTag("web_maps_search_btn")
                        ) {
                            Icon(Icons.Rounded.Map, contentDescription = null)
                            Spacer(Modifier.widthIn(min = 4.dp))
                            Text("Maps")
                        }
                        OutlinedButton(
                            onClick = {
                                val q = webQuery.trim()
                                if (q.isEmpty()) return@OutlinedButton
                                phoneControl.openUrl(q)
                                    .onFailure { onNotify(it.message ?: "Invalid URL or no browser") }
                            },
                            modifier = Modifier.weight(1f).testTag("web_open_url_btn")
                        ) {
                            Text("Open Site")
                        }
                    }
                    Spacer(Modifier.height(2.dp))
                    Text(
                        "Browser shortcuts hand off directly to your default browser/Maps/YouTube app with zero tracking proxies.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textTertiary
                    )
                }
            }
        }
    }
}
