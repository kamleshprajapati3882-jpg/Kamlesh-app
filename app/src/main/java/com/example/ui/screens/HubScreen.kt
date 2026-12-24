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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AutoMode
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Face
import androidx.compose.material.icons.rounded.Handyman
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.PhotoFilter
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Security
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

private data class HubTile(
    val dest: GoluDestination,
    val title: String,
    val subtitle: String,
    val mode: String,
    val icon: ImageVector
)

private data class HubSection(
    val header: String,
    val items: List<HubTile>
)

@Composable
fun HubScreen(
    onBackToDashboard: () -> Unit,
    onOpenDestination: (GoluDestination) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBackToDashboard() }
    val colors = GoluDesign.colors

    val sections = listOf(
        HubSection(
            "CONTROL, TASKS & AUTOPILOT",
            listOf(
                HubTile(GoluDestination.PHONE_CONTROL, "Phone Control", "Apps, torch, volume & shortcuts", "OFFLINE", Icons.Rounded.PhoneAndroid),
                HubTile(GoluDestination.PRODUCTIVITY, "Productivity", "Tasks, alarms, timer & stopwatch", "OFFLINE", Icons.Rounded.CheckCircle),
                HubTile(GoluDestination.AUTOPILOT, "Autopilot", "Smart routines & quick actions", "OFFLINE", Icons.Rounded.AutoMode)
            )
        ),
        HubSection(
            "MESSAGING, DOCUMENTS & TRANSLATE",
            listOf(
                HubTile(GoluDestination.WHATSAPP, "WhatsApp Assistant", "EN/HI/MR drafts & audio share", "HYBRID", Icons.Rounded.Chat),
                HubTile(GoluDestination.PDF_STUDIO, "PDF Studio", "Photos→PDF, merge, split & view", "OFFLINE", Icons.Rounded.PictureAsPdf),
                HubTile(GoluDestination.TRANSLATOR, "Translator", "EN ↔ HI ↔ MR voice & phrasebook", "HYBRID", Icons.Rounded.Translate)
            )
        ),
        HubSection(
            "MEDIA, UTILITIES & FINANCE",
            listOf(
                HubTile(GoluDestination.PHOTO_STUDIO, "Photo Studio", "Crop, passport, filters & export", "OFFLINE", Icons.Rounded.PhotoFilter),
                HubTile(GoluDestination.VIDEO_STUDIO, "Video Studio", "Trim, extract audio & frames", "OFFLINE", Icons.Rounded.Movie),
                HubTile(GoluDestination.SMART_TOOLS, "Smart Tools", "QR, recorder, units, calc & ZIP", "OFFLINE", Icons.Rounded.Handyman),
                HubTile(GoluDestination.FINANCE, "Finance & Life", "Expenses, EMI, salary & shopping", "OFFLINE", Icons.Rounded.AccountBalanceWallet)
            )
        ),
        HubSection(
            "HOLOGRAM & INTERACTION",
            listOf(
                HubTile(GoluDestination.HOLOGRAM_STUDIO, "3D Hologram", "Interactive 3D sphere & gestures", "OFFLINE", Icons.Rounded.Face)
            )
        ),
        HubSection(
            "WEB, LEARNING, TRAVEL & SECURITY",
            listOf(
                HubTile(GoluDestination.INTERNET, "Live Web Info", "Free weather, currency & search", "INTERNET", Icons.Rounded.Language),
                HubTile(GoluDestination.LEARNING, "Study Tutor", "Flashcards, quiz & summarizer", "OFFLINE", Icons.Rounded.School),
                HubTile(GoluDestination.TRAVEL, "Travel Planner", "Packing list, budget & maps", "HYBRID", Icons.Rounded.Explore),
                HubTile(GoluDestination.SECURITY, "Security Vault", "PIN vault, passwords & link check", "OFFLINE", Icons.Rounded.Security),
                HubTile(GoluDestination.DEV_STUDIO, "Dev Studio", "HTML/CSS/JS preview & JSON tool", "OFFLINE", Icons.Rounded.Code)
            )
        ),
        HubSection(
            "AI ENGINE & SYSTEM",
            listOf(
                HubTile(GoluDestination.OFFLINE_BRAIN, "Offline AI Engine", "Local model catalog & speech packs", "OFFLINE", Icons.Rounded.Memory),
                HubTile(GoluDestination.SYSTEM, "System & Privacy", "Hardware fit & capabilities", "OFFLINE", Icons.Rounded.CheckCircle)
            )
        )
    )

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
                Text("NOVA AI Tools", style = MaterialTheme.typography.headlineLarge, color = colors.textPrimary)
                Text(
                    "All NOVA AI assistants & studios — local-first, zero paid APIs",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary
                )
            }
        }

        sections.forEach { section ->
            item(key = "hdr_${section.header}") {
                Text(
                    text = section.header,
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.glowPrimary,
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 680.dp)
                        .padding(top = 6.dp, start = 4.dp)
                )
            }
            items(section.items.chunked(2), key = { row -> row.joinToString { it.dest.route } }) { rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    rowItems.forEach { tile ->
                        HoloCard(
                            onClick = { onOpenDestination(tile.dest) },
                            contentPadding = 14.dp,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("hub_tile_${tile.dest.route}")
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
                                        label = tile.mode,
                                        accentColor = when (tile.mode) {
                                            "OFFLINE" -> colors.accentSuccess
                                            "HYBRID" -> colors.accentWarn
                                            else -> colors.glowSecondary
                                        },
                                        pulsing = false
                                    )
                                }
                                Text(
                                    tile.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    tile.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textSecondary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                    if (rowItems.size == 1) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}
