package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.AutoMode
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoMode
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.GoluDestination
import com.example.ui.theme.GoluDesign

data class NavTabItem(
    val destination: GoluDestination,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val tag: String
)

val GoluNavItems: List<NavTabItem> = listOf(
    NavTabItem(
        GoluDestination.DASHBOARD,
        R.string.nav_intelligence,
        Icons.Rounded.AutoAwesome,
        Icons.Outlined.AutoAwesome,
        "nav_intelligence"
    ),
    NavTabItem(
        GoluDestination.PHONE_HUB,
        R.string.nav_phone,
        Icons.Rounded.PhoneAndroid,
        Icons.Outlined.PhoneAndroid,
        "nav_phone"
    ),
    NavTabItem(
        GoluDestination.AUTOPILOT_HUB,
        R.string.nav_autopilot,
        Icons.Rounded.AutoMode,
        Icons.Outlined.AutoMode,
        "nav_autopilot"
    ),
    NavTabItem(
        GoluDestination.STUDIO_HUB,
        R.string.nav_studio,
        Icons.Rounded.GridView,
        Icons.Outlined.GridView,
        "nav_studio"
    ),
    NavTabItem(
        GoluDestination.SECURITY_HUB,
        R.string.nav_security,
        Icons.Rounded.Security,
        Icons.Outlined.Security,
        "nav_security"
    )
)

@Composable
fun GoluBottomBar(
    current: GoluDestination,
    onSelect: (GoluDestination) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = GoluDesign.colors
    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    listOf(
                        colors.voidBg.copy(alpha = 0.0f),
                        colors.voidBg.copy(alpha = 0.88f),
                        colors.voidBg
                    )
                )
            )
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(26.dp))
                .background(colors.surfaceDeep.copy(alpha = 0.94f))
                .border(
                    1.dp,
                    Brush.horizontalGradient(
                        listOf(
                            colors.borderSubtle,
                            colors.borderGlow,
                            colors.borderSubtle
                        )
                    ),
                    RoundedCornerShape(26.dp)
                )
                .padding(horizontal = 6.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            GoluNavItems.forEach { item ->
                val selected = item.destination == current
                val label = stringResource(item.labelRes)
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .height(54.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(
                            if (selected) colors.glowPrimary.copy(alpha = 0.16f)
                            else colors.voidBg.copy(alpha = 0f)
                        )
                        .border(
                            width = if (selected) 1.dp else 0.dp,
                            color = if (selected) colors.glowPrimary.copy(alpha = 0.45f)
                            else colors.voidBg.copy(alpha = 0f),
                            shape = RoundedCornerShape(20.dp)
                        )
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = ripple(color = colors.glowPrimary),
                            onClick = { onSelect(item.destination) }
                        )
                        .testTag(item.tag),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                        contentDescription = label,
                        tint = if (selected) colors.glowPrimary else colors.textTertiary,
                        modifier = Modifier.size(21.dp)
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                        ),
                        color = if (selected) colors.glowCore else colors.textTertiary,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
fun GoluNavigationRail(
    current: GoluDestination,
    onSelect: (GoluDestination) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = GoluDesign.colors
    Column(
        modifier = modifier
            .fillMaxHeight()
            .width(88.dp)
            .background(colors.surfaceDeep.copy(alpha = 0.94f))
            .border(1.dp, colors.borderSubtle.copy(alpha = 0.6f))
            .statusBarsPadding()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(vertical = 20.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "NOVA",
            style = MaterialTheme.typography.labelLarge,
            color = colors.glowPrimary
        )
        Spacer(Modifier.height(12.dp))
        GoluNavItems.forEach { item ->
            val selected = item.destination == current
            val label = stringResource(item.labelRes)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(60.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(
                        if (selected) colors.glowPrimary.copy(alpha = 0.16f)
                        else colors.voidBg.copy(alpha = 0f)
                    )
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = ripple(color = colors.glowPrimary),
                        onClick = { onSelect(item.destination) }
                    )
                    .testTag("${item.tag}_rail"),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                    contentDescription = label,
                    tint = if (selected) colors.glowPrimary else colors.textTertiary,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (selected) colors.glowCore else colors.textTertiary,
                    maxLines = 1
                )
            }
        }
    }
}
