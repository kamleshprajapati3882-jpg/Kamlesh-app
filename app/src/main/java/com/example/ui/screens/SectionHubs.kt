package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoMode
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Face
import androidx.compose.material.icons.rounded.Handyman
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.PhotoFilter
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.GoluDestination
import com.example.ui.components.HoloCard
import com.example.ui.components.StatusBadge
import com.example.ui.theme.GoluDesign

data class SectionTileData(
    val dest: GoluDestination,
    val title: String,
    val subtitle: String,
    val badge: String,
    val icon: ImageVector
)

@Composable
private fun GenericSectionHub(
    title: String,
    subtitle: String,
    sections: List<Pair<String, List<SectionTileData>>>,
    onBackToHome: () -> Unit,
    onOpen: (GoluDestination) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBackToHome() }
    val colors = GoluDesign.colors

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 108.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column(modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)) {
                Text(title, style = MaterialTheme.typography.headlineLarge, color = colors.textPrimary)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
            }
        }
        sections.forEach { (header, tiles) ->
            item(key = "sec_$header") {
                Text(
                    text = header,
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.glowPrimary,
                    modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp).padding(top = 4.dp, start = 4.dp)
                )
            }
            items(tiles.chunked(2), key = { row -> "${header}_${row.joinToString { it.title }}" }) { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    pair.forEach { tile ->
                        HoloCard(
                            onClick = { onOpen(tile.dest) },
                            contentPadding = 14.dp,
                            modifier = Modifier.weight(1f).testTag("tile_${tile.dest.route}_${tile.title.hashCode()}")
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(colors.glowPrimary.copy(alpha = 0.14f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(tile.icon, contentDescription = null, tint = colors.glowPrimary, modifier = Modifier.size(20.dp))
                                    }
                                    StatusBadge(
                                        label = tile.badge,
                                        accentColor = when (tile.badge) {
                                            "OFFLINE" -> colors.accentSuccess
                                            "HYBRID", "OPT-IN" -> colors.accentWarn
                                            else -> colors.glowSecondary
                                        },
                                        pulsing = false
                                    )
                                }
                                Text(tile.title, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(tile.subtitle, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
fun PhoneControlHubScreen(onBack: () -> Unit, onOpen: (GoluDestination) -> Unit) {
    GenericSectionHub(
        title = "NOVA Phone Control",
        subtitle = "Device shortcuts, diagnostics, capture & audio tools",
        onBackToHome = onBack,
        onOpen = onOpen,
        sections = listOf(
            "DEVICE CONTROLS" to listOf(
                SectionTileData(GoluDestination.PHONE_CONTROL, "Quick Controls", "Apps, torch, volume & settings", "OFFLINE", Icons.Rounded.PhoneAndroid),
                SectionTileData(GoluDestination.ADVANCED_PHONE, "Advanced Tools", "Screenshot, record, clipboard & stats", "OPT-IN", Icons.Rounded.BatteryChargingFull)
            ),
            "STORAGE, FILES & SYSTEM" to listOf(
                SectionTileData(GoluDestination.SMART_TOOLS, "Smart Utilities", "QR, recorder, units & ZIP extract", "OFFLINE", Icons.Rounded.Handyman),
                SectionTileData(GoluDestination.COMMAND_CENTER, "File Intelligence", "Smart search & local file finder", "OFFLINE", Icons.Rounded.Dashboard)
            ),
            "VOICE & SCREEN ASSIST" to listOf(
                SectionTileData(GoluDestination.BG_AUTOMATION, "Voice Services", "Foreground voice & notification read", "OPT-IN", Icons.Rounded.RecordVoiceOver),
                SectionTileData(GoluDestination.HOLOGRAM_STUDIO, "3D Hologram", "Interactive sphere & shake trigger", "OFFLINE", Icons.Rounded.Face)
            )
        )
    )
}

@Composable
fun AutopilotHubScreen(onBack: () -> Unit, onOpen: (GoluDestination) -> Unit) {
    GenericSectionHub(
        title = "NOVA Autopilot",
        subtitle = "Personal life assistant, routines & background voice automation",
        onBackToHome = onBack,
        onOpen = onOpen,
        sections = listOf(
            "PERSONAL LIFE ASSISTANT" to listOf(
                SectionTileData(GoluDestination.PERSONAL_LIFE, "Daily Manager", "Habits, goals, water & journal", "OFFLINE", Icons.Rounded.CalendarMonth),
                SectionTileData(GoluDestination.PRODUCTIVITY, "Tasks & Alarms", "Reminders, bills, timer & stopwatch", "OFFLINE", Icons.Rounded.CheckCircle)
            ),
            "ROUTINES & BACKGROUND VOICE" to listOf(
                SectionTileData(GoluDestination.AUTOPILOT, "Autopilot", "Prebuilt smart & guided routines", "OFFLINE", Icons.Rounded.AutoMode),
                SectionTileData(GoluDestination.BG_AUTOMATION, "Hey NOVA Service", "Background voice, calls & read-aloud", "OPT-IN", Icons.Rounded.Mic)
            ),
            "COMMAND & MEMORY" to listOf(
                SectionTileData(GoluDestination.COMMAND_CENTER, "Command Center", "Custom commands, focus & auto-plan", "OFFLINE", Icons.Rounded.Speed),
                SectionTileData(GoluDestination.MEMORY, "Memory Vault", "Pinned notes & local records", "OFFLINE", Icons.Rounded.Bookmarks)
            )
        )
    )
}

@Composable
fun ProductivityStudioHubScreen(onBack: () -> Unit, onOpen: (GoluDestination) -> Unit) {
    GenericSectionHub(
        title = "Productivity Studio",
        subtitle = "AI writing, media studios, entertainment, finance & travel",
        onBackToHome = onBack,
        onOpen = onOpen,
        sections = listOf(
            "AI WRITING & STUDY TOOLS" to listOf(
                SectionTileData(GoluDestination.AI_TOOLS_STUDIO, "AI Tools Suite", "Email, resume, code, math & quiz", "OFFLINE", Icons.Rounded.AutoAwesome),
                SectionTileData(GoluDestination.LEARNING, "Study Tutor", "Flashcards, quiz & speaking coach", "OFFLINE", Icons.Rounded.School)
            ),
            "ENTERTAINMENT STUDIO" to listOf(
                SectionTileData(GoluDestination.ENTERTAINMENT_STUDIO, "Entertainment", "Music, playlists, EQ, trim & games", "OFFLINE", Icons.Rounded.MusicNote),
                SectionTileData(GoluDestination.TRANSLATOR, "Translator", "EN ↔ HI ↔ MR voice & phrasebook", "HYBRID", Icons.Rounded.Translate)
            ),
            "DOCUMENTS & MEDIA STUDIOS" to listOf(
                SectionTileData(GoluDestination.PDF_STUDIO, "PDF Studio", "Scan→PDF, merge, split & viewer", "OFFLINE", Icons.Rounded.PictureAsPdf),
                SectionTileData(GoluDestination.PHOTO_STUDIO, "Photo Studio", "Crop, passport, filters & export", "OFFLINE", Icons.Rounded.PhotoFilter),
                SectionTileData(GoluDestination.VIDEO_STUDIO, "Video Studio", "Trim, extract audio & frames", "OFFLINE", Icons.Rounded.Movie),
                SectionTileData(GoluDestination.WHATSAPP, "WhatsApp Assist", "EN/HI/MR drafts & audio share", "HYBRID", Icons.Rounded.Chat)
            ),
            "FINANCE, TRAVEL, WEB & DEV" to listOf(
                SectionTileData(GoluDestination.FINANCE, "Finance & Life", "Expenses, EMI, salary & shopping", "OFFLINE", Icons.Rounded.AccountBalanceWallet),
                SectionTileData(GoluDestination.TRAVEL, "Travel Planner", "Packing list, budget & maps", "HYBRID", Icons.Rounded.Explore),
                SectionTileData(GoluDestination.INTERNET, "Live Web Info", "Free weather, currency & search", "INTERNET", Icons.Rounded.Language),
                SectionTileData(GoluDestination.DEV_STUDIO, "Dev Studio", "JSON formatter & offline sandbox", "OFFLINE", Icons.Rounded.Code)
            )
        )
    )
}

@Composable
fun SecurityCenterHubScreen(onBack: () -> Unit, onOpen: (GoluDestination) -> Unit) {
    GenericSectionHub(
        title = "NOVA Security Center",
        subtitle = "Privacy vault, permissions, offline controls & emergency tools",
        onBackToHome = onBack,
        onOpen = onOpen,
        sections = listOf(
            "PROTECTION & VAULT" to listOf(
                SectionTileData(GoluDestination.SECURITY, "Security Vault", "PIN notes, passwords & link check", "OFFLINE", Icons.Rounded.Security),
                SectionTileData(GoluDestination.COMMAND_CENTER, "Emergency & Focus", "SOS call/SMS, offline & profiles", "OFFLINE", Icons.Rounded.Speed)
            ),
            "CONFIGURATION & ENGINE" to listOf(
                SectionTileData(GoluDestination.SETTINGS, "AI Settings", "Language, voice speed, themes & lock", "OFFLINE", Icons.Rounded.Settings),
                SectionTileData(GoluDestination.OFFLINE_BRAIN, "Offline AI Engine", "Local models & speech pack status", "OFFLINE", Icons.Rounded.Memory),
                SectionTileData(GoluDestination.SYSTEM, "System & Privacy", "Hardware fit & permissions matrix", "OFFLINE", Icons.Rounded.CheckCircle),
                SectionTileData(GoluDestination.BG_AUTOMATION, "Service Controls", "Start/stop mic & access toggles", "OPT-IN", Icons.Rounded.Mic)
            )
        )
    )
}
