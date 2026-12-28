package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SportsSoccer
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.PlayerProfile
import com.example.model.SHOP_CATALOG
import com.example.model.ShopCategory
import com.example.model.ShopItem
import com.example.model.VenueType
import com.example.ui.components.OrangeActionButton
import com.example.ui.components.SubScreenTopBar
import com.example.ui.theme.AsphaltEspresso
import com.example.ui.theme.CardWarmDark
import com.example.ui.theme.CardWarmElevated
import com.example.ui.theme.CardWarmStroke
import com.example.ui.theme.ChalkCream
import com.example.ui.theme.ChalkMuted
import com.example.ui.theme.MarkerRed
import com.example.ui.theme.PitchBlue
import com.example.ui.theme.StreetOrange
import com.example.ui.theme.SunGold
import com.example.ui.theme.WinGreen

@Composable
private fun WarmSubScreenScaffold(
    title: String,
    coins: Int,
    onBack: () -> Unit,
    content: @Composable () -> Unit,
) {
    BackHandler(onBack = onBack)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF3E2216), AsphaltEspresso, AsphaltEspresso)
                )
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .navigationBarsPadding(),
        ) {
            SubScreenTopBar(title = title, coins = coins, onBack = onBack)
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            ) {
                content()
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
fun TrainingScreen(
    profile: PlayerProfile,
    onStartDrill: (VenueType) -> Unit,
    onBack: () -> Unit,
) {
    WarmSubScreenScaffold(title = "Training", coins = profile.coins, onBack = onBack) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(
                    Brush.linearGradient(listOf(CardWarmElevated, CardWarmDark))
                )
                .border(1.dp, StreetOrange.copy(alpha = 0.6f), RoundedCornerShape(20.dp))
                .padding(16.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.FitnessCenter,
                        contentDescription = null,
                        tint = SunGold,
                        modifier = Modifier.size(28.dp),
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "FREE RONDO DRILL",
                        style = MaterialTheme.typography.headlineMedium.copy(color = ChalkCream),
                    )
                }
                Text(
                    text = "No timer, calmer Tawanda pace. Practice one-touch passes, dash feints, and reading the lane.",
                    style = MaterialTheme.typography.bodyLarge.copy(color = ChalkMuted),
                )
                Spacer(modifier = Modifier.height(4.dp))
                OrangeActionButton(
                    text = "Start Drill",
                    icon = Icons.Rounded.PlayArrow,
                    onClick = { onStartDrill(profile.selectedVenue) },
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "start_training_drill_button",
                )
            }
        }

        DrillTipCard(
            icon = Icons.Rounded.SportsSoccer,
            title = "One-Touch Buffer",
            body = "Tap Pass right before the ball reaches your white ring to zip a first-time pass past Tawanda.",
        )
        DrillTipCard(
            icon = Icons.Rounded.Bolt,
            title = "Dash to Open Angles",
            body = "Use the Dash button with the joystick to escape the marker's shadow and widen the triangle.",
        )
        DrillTipCard(
            icon = Icons.Rounded.Shield,
            title = "Knocked In The Middle?",
            body = "You swap to the red jersey. Hunt the ball down with Dash — one touch puts you right back out in blue!",
        )
    }
}

@Composable
private fun DrillTipCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    body: String,
) {
    Row(
        verticalAlignment = Alignment.Top,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(CardWarmDark)
            .border(1.dp, CardWarmStroke, RoundedCornerShape(16.dp))
            .padding(14.dp),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(CardWarmElevated),
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = SunGold, modifier = Modifier.size(22.dp))
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column {
            Text(title, style = MaterialTheme.typography.titleMedium.copy(color = ChalkCream))
            Spacer(modifier = Modifier.height(2.dp))
            Text(body, style = MaterialTheme.typography.bodyMedium.copy(color = ChalkMuted))
        }
    }
}

private data class RosterMember(
    val name: String,
    val number: Int,
    val role: String,
    val pace: Float,
    val passing: Float,
    val isMarker: Boolean = false,
)

@Composable
fun TeamScreen(
    profile: PlayerProfile,
    onBack: () -> Unit,
) {
    val squad = remember(profile.playerName) {
        listOf(
            RosterMember("${profile.playerName} (YOU)", 10, "Playmaker", 0.88f, 0.92f),
            RosterMember("Tino", 7, "Left Winger", 0.84f, 0.82f),
            RosterMember("Kuda", 11, "Maestro", 0.80f, 0.87f),
            RosterMember("Blessing", 4, "Deep Anchor", 0.78f, 0.85f),
            RosterMember("Rudo", 8, "Link-Up", 0.86f, 0.84f),
            RosterMember("TAWANDA", 9, "Pressing Marker", 0.90f, 0.76f, isMarker = true),
        )
    }

    WarmSubScreenScaffold(title = "Team", coins = profile.coins, onBack = onBack) {
        Text(
            text = "Your 6-player street rondo crew",
            style = MaterialTheme.typography.bodyLarge.copy(color = ChalkMuted),
        )
        squad.forEach { member ->
            val teamColor = if (member.isMarker) MarkerRed else profile.equippedKit.accentColor
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(CardWarmDark)
                    .border(
                        width = if (member.isMarker) 1.5.dp else 1.dp,
                        color = if (member.isMarker) MarkerRed.copy(alpha = 0.7f) else CardWarmStroke,
                        shape = RoundedCornerShape(18.dp),
                    )
                    .padding(14.dp),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(teamColor)
                        .border(2.dp, ChalkCream.copy(alpha = 0.8f), CircleShape),
                ) {
                    Text(
                        text = member.number.toString(),
                        style = MaterialTheme.typography.headlineMedium.copy(color = ChalkCream),
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = member.name,
                            style = MaterialTheme.typography.titleMedium.copy(
                                color = if (member.isMarker) MarkerRed else ChalkCream,
                                fontWeight = FontWeight.Bold,
                            ),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = member.role,
                            style = MaterialTheme.typography.labelSmall.copy(color = SunGold),
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    StatBar("PACE", member.pace, teamColor)
                    Spacer(modifier = Modifier.height(4.dp))
                    StatBar("PASS", member.passing, SunGold)
                }
            }
        }
    }
}

@Composable
private fun StatBar(label: String, value: Float, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(color = ChalkMuted, fontSize = 10.sp),
            modifier = Modifier.width(42.dp),
        )
        LinearProgressIndicator(
            progress = { value },
            color = color,
            trackColor = CardWarmElevated,
            modifier = Modifier
                .weight(1f)
                .height(6.dp)
                .clip(RoundedCornerShape(50)),
        )
    }
}

@Composable
fun ShopScreen(
    profile: PlayerProfile,
    onBuyOrEquip: (ShopItem) -> Unit,
    onBack: () -> Unit,
) {
    WarmSubScreenScaffold(title = "Shop", coins = profile.coins, onBack = onBack) {
        Text(
            text = "BLUE PASSER KITS",
            style = MaterialTheme.typography.titleLarge.copy(color = SunGold, letterSpacing = 1.sp),
        )
        SHOP_CATALOG.filter { it.category == ShopCategory.KIT }.forEach { item ->
            ShopItemRow(
                item = item,
                isOwned = item.id in profile.ownedItemIds,
                isEquipped = item.id == profile.equippedKitId,
                onClick = { onBuyOrEquip(item) },
            )
        }

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = "STREET BALLS",
            style = MaterialTheme.typography.titleLarge.copy(color = SunGold, letterSpacing = 1.sp),
        )
        SHOP_CATALOG.filter { it.category == ShopCategory.BALL }.forEach { item ->
            ShopItemRow(
                item = item,
                isOwned = item.id in profile.ownedItemIds,
                isEquipped = item.id == profile.equippedBallId,
                onClick = { onBuyOrEquip(item) },
            )
        }
    }
}

@Composable
private fun ShopItemRow(
    item: ShopItem,
    isOwned: Boolean,
    isEquipped: Boolean,
    onClick: () -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(CardWarmDark)
            .border(
                width = if (isEquipped) 2.dp else 1.dp,
                color = if (isEquipped) WinGreen else CardWarmStroke,
                shape = RoundedCornerShape(18.dp),
            )
            .clickable(onClick = onClick)
            .padding(14.dp),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(50.dp)
                .clip(if (item.category == ShopCategory.BALL) CircleShape else RoundedCornerShape(14.dp))
                .background(item.accentColor)
                .border(2.5.dp, item.secondaryColor, if (item.category == ShopCategory.BALL) CircleShape else RoundedCornerShape(14.dp)),
        ) {
            if (item.category == ShopCategory.BALL) {
                Icon(
                    imageVector = Icons.Rounded.SportsSoccer,
                    contentDescription = null,
                    tint = item.secondaryColor,
                    modifier = Modifier.size(28.dp),
                )
            } else {
                Text(
                    text = "10",
                    style = MaterialTheme.typography.headlineMedium.copy(color = item.secondaryColor),
                )
            }
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(item.name, style = MaterialTheme.typography.titleMedium.copy(color = ChalkCream))
            Text(item.description, style = MaterialTheme.typography.bodyMedium.copy(color = ChalkMuted))
        }
        Spacer(modifier = Modifier.width(8.dp))
        when {
            isEquipped -> {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(WinGreen.copy(alpha = 0.2f))
                        .border(1.dp, WinGreen, RoundedCornerShape(50))
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = "Equipped",
                        tint = WinGreen,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("ON", style = MaterialTheme.typography.labelSmall.copy(color = WinGreen))
                }
            }
            isOwned -> {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(PitchBlue)
                        .padding(horizontal = 12.dp, vertical = 7.dp),
                ) {
                    Text("EQUIP", style = MaterialTheme.typography.labelSmall.copy(color = ChalkCream))
                }
            }
            else -> {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(StreetOrange)
                        .padding(horizontal = 12.dp, vertical = 7.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MonetizationOn,
                        contentDescription = null,
                        tint = SunGold,
                        modifier = Modifier.size(15.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("${item.price}", style = MaterialTheme.typography.labelSmall.copy(color = ChalkCream))
                }
            }
        }
    }
}

@Composable
fun ExtrasScreen(
    profile: PlayerProfile,
    onToggleHaptics: (Boolean) -> Unit,
    onResetProgress: () -> Unit,
    onBack: () -> Unit,
) {
    var confirmReset by remember { mutableStateOf(false) }

    WarmSubScreenScaffold(title = "Extras", coins = profile.coins, onBack = onBack) {
        Text(
            text = "YARD STATS",
            style = MaterialTheme.typography.titleLarge.copy(color = SunGold, letterSpacing = 1.sp),
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            StatTile("WINS", profile.wins.toString(), Modifier.weight(1f))
            StatTile("BEST STREAK", "${profile.bestStreak}/15", Modifier.weight(1f))
            StatTile("PASSES", profile.totalPasses.toString(), Modifier.weight(1f))
        }

        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "SETTINGS",
            style = MaterialTheme.typography.titleLarge.copy(color = SunGold, letterSpacing = 1.sp),
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(CardWarmDark)
                .border(1.dp, CardWarmStroke, RoundedCornerShape(16.dp))
                .padding(horizontal = 14.dp, vertical = 10.dp),
        ) {
            Icon(Icons.Rounded.Vibration, contentDescription = null, tint = SunGold)
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("Touch Haptics", style = MaterialTheme.typography.titleMedium.copy(color = ChalkCream))
                Text("Buzz on kicks, dashes & interceptions", style = MaterialTheme.typography.bodyMedium.copy(color = ChalkMuted))
            }
            Switch(
                checked = profile.hapticsEnabled,
                onCheckedChange = onToggleHaptics,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = ChalkCream,
                    checkedTrackColor = StreetOrange,
                ),
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(CardWarmDark)
                .border(1.dp, MarkerRed.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
                .clickable { confirmReset = true }
                .padding(14.dp),
        ) {
            Icon(Icons.Rounded.RestartAlt, contentDescription = null, tint = MarkerRed)
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text("Reset Progress", style = MaterialTheme.typography.titleMedium.copy(color = ChalkCream))
                Text("Restores 200 coins and clears stats", style = MaterialTheme.typography.bodyMedium.copy(color = ChalkMuted))
            }
        }
    }

    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            containerColor = CardWarmDark,
            title = { Text("RESET PROGRESS?", style = MaterialTheme.typography.headlineMedium.copy(color = ChalkCream)) },
            text = { Text("Coins return to 200 and unlocked kits/balls reset.", style = MaterialTheme.typography.bodyLarge.copy(color = ChalkMuted)) },
            confirmButton = {
                Button(
                    onClick = {
                        confirmReset = false
                        onResetProgress()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MarkerRed),
                ) {
                    Text("Reset", color = ChalkCream)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmReset = false }) {
                    Text("Cancel", color = ChalkMuted)
                }
            },
        )
    }
}

@Composable
private fun StatTile(label: String, value: String, modifier: Modifier = Modifier) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(CardWarmDark)
            .border(1.dp, CardWarmStroke, RoundedCornerShape(16.dp))
            .padding(vertical = 14.dp, horizontal = 6.dp),
    ) {
        Text(value, style = MaterialTheme.typography.headlineMedium.copy(color = SunGold))
        Text(label, style = MaterialTheme.typography.labelSmall.copy(color = ChalkMuted, fontSize = 10.sp))
    }
}
