package com.example.ui.screens

import android.annotation.SuppressLint
import android.webkit.WebView
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.DataObject
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.data.security.LearningAndDevEngine
import com.example.ui.components.HoloCard
import com.example.ui.components.StatusBadge
import com.example.ui.components.StudioHeader
import com.example.ui.theme.GoluDesign

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun DevStudioScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }
    val colors = GoluDesign.colors

    var jsonInput by remember { mutableStateOf("{\"app\":\"NOVA AI\",\"offline\":true,\"assistant\":\"multilingual\"}") }
    var jsonOutput by remember { mutableStateOf("") }
    var jsonError by remember { mutableStateOf<String?>(null) }

    val defaultHtml = remember {
        """
        <!doctype html>
        <html>
        <head>
          <style>
            body { background:#061120; color:#d9f5ff; font-family:sans-serif; padding:14px; }
            .card { border:1px solid #00e5ff66; border-radius:12px; padding:12px; }
            button { background:#00e5ff; color:#040a14; border:0; border-radius:8px; padding:8px 14px; font-weight:bold; }
          </style>
        </head>
        <body>
          <div class="card">
            <h3>NOVA Offline Sandbox</h3>
            <p id="msg">Edit HTML/CSS/JS above and tap Run Preview.</p>
            <button onclick="document.getElementById('msg').innerText='JS Executed Locally!'">Test JS</button>
          </div>
        </body>
        </html>
        """.trimIndent()
    }
    var htmlCode by remember { mutableStateOf(defaultHtml) }
    var renderedHtml by remember { mutableStateOf(defaultHtml) }
    var allowJs by remember { mutableStateOf(true) }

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
                title = "Dev Studio",
                subtitle = "JSON formatter & sandboxed HTML/JS",
                badgeLabel = "OFFLINE",
                badgeColor = colors.accentSuccess,
                onBack = onBack
            )
        }

        // JSON Formatter / Validator / Minifier
        item {
            HoloCard(modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.DataObject, contentDescription = null, tint = colors.glowPrimary)
                        Text("JSON Validator & Formatter", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    }
                    OutlinedTextField(
                        value = jsonInput,
                        onValueChange = { jsonInput = it },
                        label = { Text("JSON input") },
                        textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                        minLines = 4,
                        maxLines = 8,
                        modifier = Modifier.fillMaxWidth().testTag("json_input")
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = {
                                LearningAndDevEngine.formatJson(jsonInput, minify = false)
                                    .onSuccess {
                                        jsonOutput = it
                                        jsonError = null
                                    }
                                    .onFailure {
                                        jsonError = it.message ?: "Invalid JSON"
                                        jsonOutput = ""
                                    }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = colors.glowPrimary, contentColor = colors.voidBg),
                            modifier = Modifier.weight(1f).testTag("json_format_btn")
                        ) {
                            Text("Beautify")
                        }
                        OutlinedButton(
                            onClick = {
                                LearningAndDevEngine.formatJson(jsonInput, minify = true)
                                    .onSuccess {
                                        jsonOutput = it
                                        jsonError = null
                                    }
                                    .onFailure {
                                        jsonError = it.message ?: "Invalid JSON"
                                        jsonOutput = ""
                                    }
                            },
                            modifier = Modifier.weight(1f).testTag("json_minify_btn")
                        ) {
                            Text("Minify")
                        }
                    }
                    jsonError?.let {
                        Text("Invalid JSON: $it", style = MaterialTheme.typography.bodySmall, color = colors.accentWarn)
                    }
                    if (jsonOutput.isNotBlank()) {
                        StatusBadge(label = "VALID JSON", accentColor = colors.accentSuccess, pulsing = false)
                        Text(
                            jsonOutput,
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                            color = colors.glowCore
                        )
                    }
                }
            }
        }

        // Sandboxed Offline HTML/CSS/JS Editor & Preview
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
                            Icon(Icons.Rounded.Code, contentDescription = null, tint = colors.glowPrimary)
                            Text("HTML / CSS / JS Sandbox", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                        }
                        StatusBadge(label = "NO NET", accentColor = colors.accentSuccess, pulsing = false)
                    }
                    OutlinedTextField(
                        value = htmlCode,
                        onValueChange = { htmlCode = it },
                        label = { Text("Source code") },
                        textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                        minLines = 6,
                        maxLines = 12,
                        modifier = Modifier.fillMaxWidth().testTag("html_editor_input")
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Enable JavaScript in sandbox", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                        Switch(checked = allowJs, onCheckedChange = { allowJs = it })
                    }
                    Button(
                        onClick = { renderedHtml = htmlCode },
                        colors = ButtonDefaults.buttonColors(containerColor = colors.glowPrimary, contentColor = colors.voidBg),
                        modifier = Modifier.fillMaxWidth().testTag("html_run_btn")
                    ) {
                        Text("Run Preview Offline")
                    }
                    AndroidView(
                        factory = { ctx ->
                            WebView(ctx).apply {
                                settings.allowFileAccess = false
                                settings.allowContentAccess = false
                                settings.blockNetworkLoads = true
                                settings.javaScriptEnabled = allowJs
                                loadDataWithBaseURL(null, renderedHtml, "text/html", "UTF-8", null)
                            }
                        },
                        update = { wv ->
                            wv.settings.javaScriptEnabled = allowJs
                            wv.loadDataWithBaseURL(null, renderedHtml, "text/html", "UTF-8", null)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(220.dp)
                            .testTag("html_sandbox_webview")
                    )
                    Text(
                        "Preview blocks network access and local file URIs so code runs strictly inside the sandbox.",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textTertiary
                    )
                }
            }
        }
    }
}
