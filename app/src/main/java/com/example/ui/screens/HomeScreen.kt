package com.example.ui.screens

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
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SportsSoccer
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.AppScreen
import com.example.model.PlayerProfile
import com.example.ui.components.CoinPill
import com.example.ui.components.OrangeActionButton
import com.example.ui.components.StreetImage
import com.example.ui.theme.AsphaltEspresso
import com.example.ui.theme.CardWarmDark
import com.example.ui.theme.CardWarmElevated
import com.example.ui.theme.CardWarmStroke
import com.example.ui.theme.ChalkCream
import com.example.ui.theme.ChalkMuted
import com.example.ui.theme.PitchBlue
import com.example.ui.theme.StreetOrange
import com.example.ui.theme.SunGold

@Composable
fun HomeScreen(
    profile: PlayerProfile,
    onPlayClicked: () -> Unit,
    onLockedClicked: () -> Unit,
    onMenuClick: (AppScreen) -> Unit,
    onSavePlayerName: (String) -> Unit,
) {
    var showNameDialog by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize()) {
        // Full-bleed golden township backdrop
        StreetImage(
            resId = R.drawable.img_home_backdrop_1798463781085,
            contentDescription = stringResource(R.string.cd_home_backdrop),
            modifier = Modifier.fillMaxSize(),
        )
        // Rich warm gradient overlay for crisp card contrast
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            AsphaltEspresso.copy(alpha = 0.62f),
                            AsphaltEspresso.copy(alpha = 0.45f),
                            AsphaltEspresso.copy(alpha = 0.88f),
                            AsphaltEspresso.copy(alpha = 0.96f),
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars),
        ) {
            // Top bar: Player Name + Coins
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(AsphaltEspresso.copy(alpha = 0.82f))
                        .border(1.dp, CardWarmStroke, RoundedCornerShape(50))
                        .clickable { showNameDialog = true }
                        .padding(start = 6.dp, end = 12.dp, top = 5.dp, bottom = 5.dp)
                        .testTag("player_name_pill"),
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(
                                    listOf(profile.equippedKit.accentColor, StreetOrange)
                                )
                            )
                            .border(1.5.dp, ChalkCream.copy(alpha = 0.7f), CircleShape),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SportsSoccer,
                            contentDescription = stringResource(R.string.cd_player_avatar),
                            tint = ChalkCream,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = profile.playerName,
                        style = MaterialTheme.typography.titleMedium.copy(
                            color = ChalkCream,
                            fontWeight = FontWeight.Bold,
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = "Edit player name",
                        tint = ChalkMuted,
                        modifier = Modifier.size(14.dp),
                    )
                }

                Spacer(modifier = Modifier.weight(1f))

                CoinPill(
                    coins = profile.coins,
                    modifier = Modifier.testTag("coins_balance_pill"),
                )
            }

            // Scrollable main content
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
            ) {
                Spacer(modifier = Modifier.height(6.dp))

                // Game wordmark
                Row(
                    verticalAlignment = Alignment.Bottom,
                ) {
                    Text(
                        text = "RONDO",
                        style = MaterialTheme.typography.displayLarge.copy(
                            color = ChalkCream,
                            fontSize = 46.sp,
                            letterSpacing = 1.5.sp,
                        ),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "YARD",
                        style = MaterialTheme.typography.displayLarge.copy(
                            color = StreetOrange,
                            fontSize = 46.sp,
                            letterSpacing = 1.5.sp,
                        ),
                    )
                }
                Text(
                    text = "STREET FOOTBALL • TOWNSHIP EDITION",
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = SunGold,
                        letterSpacing = 1.6.sp,
                    ),
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Hero Card 1: Man in the Middle
                HeroModeCard(
                    wins = profile.wins,
                    bestStreak = profile.bestStreak,
                    onPlayClicked = onPlayClicked,
                )

                Spacer(modifier = Modifier.height(14.dp))

                // Second Card: Four Posts [Locked]
                LockedModeCard(onClick = onLockedClicked)

                Spacer(modifier = Modifier.height(18.dp))
            }

            // Bottom menu: Training, Team, Shop, Extras
            HomeBottomMenu(
                onMenuClick = onMenuClick,
            )
        }
    }

    if (showNameDialog) {
        EditNameDialog(
            currentName = profile.playerName,
            onDismiss = { showNameDialog = false },
            onSave = {
                onSavePlayerName(it)
                showNameDialog = false
            },
        )
    }
}

@Composable
private fun HeroModeCard(
    wins: Int,
    bestStreak: Int,
    onPlayClicked: () -> Unit,
) {
    val shape = RoundedCornerShape(24.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(CardWarmDark)
            .border(1.5.dp, StreetOrange.copy(alpha = 0.65f), shape)
            .testTag("man_in_middle_card"),
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(196.dp),
            ) {
                StreetImage(
                    resId = R.drawable.img_venue_house_1798463765184,
                    contentDescription = stringResource(R.string.cd_venue_house),
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    AsphaltEspresso.copy(alpha = 0.12f),
                                    Color.Transparent,
                                    CardWarmDark.copy(alpha = 0.92f),
                                    CardWarmDark,
                                )
                            )
                        )
                )

                // Top badge chips
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(PitchBlue.copy(alpha = 0.92f))
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                    ) {
                        Text(
                            text = "5v1 STREET RONDO",
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = ChalkCream,
                                fontSize = 10.sp,
                                letterSpacing = 0.8.sp,
                            ),
                        )
                    }
                    if (wins > 0 || bestStreak > 0) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(AsphaltEspresso.copy(alpha = 0.78f))
                                .border(1.dp, SunGold.copy(alpha = 0.55f), RoundedCornerShape(50))
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                        ) {
                            Text(
                                text = "BEST $bestStreak/15",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = SunGold,
                                    fontSize = 10.sp,
                                ),
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                ) {
                    Text(
                        text = stringResource(R.string.title_home_mode_rondo).uppercase(),
                        style = MaterialTheme.typography.displayMedium.copy(
                            fontSize = 34.sp,
                            color = ChalkCream,
                            letterSpacing = 0.8.sp,
                        ),
                    )
                    Text(
                        text = stringResource(R.string.subtitle_home_mode_rondo),
                        style = MaterialTheme.typography.bodyLarge.copy(
                            color = ChalkMuted,
                            fontSize = 14.sp,
                        ),
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, bottom = 16.dp, top = 8.dp),
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    StatMiniPill(label = "GOAL", value = "15 Passes", modifier = Modifier.weight(1f))
                    StatMiniPill(label = "CLOCK", value = "2:49", modifier = Modifier.weight(1f))
                    StatMiniPill(label = "REWARD", value = "+60 Coins", modifier = Modifier.weight(1f))
                }

                Spacer(modifier = Modifier.height(14.dp))

                OrangeActionButton(
                    text = stringResource(R.string.action_play),
                    icon = Icons.Rounded.PlayArrow,
                    onClick = onPlayClicked,
                    height = 58.dp,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "play_button",
                )
            }
        }
    }
}

@Composable
private fun StatMiniPill(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(CardWarmElevated.copy(alpha = 0.85f))
            .border(1.dp, CardWarmStroke.copy(alpha = 0.65f), RoundedCornerShape(12.dp))
            .padding(vertical = 7.dp, horizontal = 4.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                color = ChalkMuted,
                fontSize = 9.sp,
                letterSpacing = 0.8.sp,
            ),
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(
                color = SunGold,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
            ),
            maxLines = 1,
        )
    }
}

@Composable
private fun LockedModeCard(onClick: () -> Unit) {
    val shape = RoundedCornerShape(20.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(112.dp)
            .clip(shape)
            .background(CardWarmDark)
            .border(1.dp, CardWarmStroke, shape)
            .clickable(onClick = onClick)
            .testTag("four_posts_locked_card"),
    ) {
        StreetImage(
            resId = R.drawable.img_mode_four_posts_1798463765287,
            contentDescription = stringResource(R.string.cd_four_posts),
            modifier = Modifier
                .fillMaxSize()
                .alpha(0.55f),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            AsphaltEspresso.copy(alpha = 0.90f),
                            AsphaltEspresso.copy(alpha = 0.65f),
                            AsphaltEspresso.copy(alpha = 0.45f),
                        )
                    )
                )
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.title_home_mode_four_posts).uppercase(),
                    style = MaterialTheme.typography.headlineMedium.copy(
                        color = ChalkCream.copy(alpha = 0.92f),
                        fontSize = 26.sp,
                    ),
                )
                Text(
                    text = stringResource(R.string.subtitle_home_mode_four_posts),
                    style = MaterialTheme.typography.bodyMedium.copy(
                        color = ChalkMuted,
                    ),
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(AsphaltEspresso.copy(alpha = 0.85f))
                    .border(1.dp, CardWarmStroke, RoundedCornerShape(50))
                    .padding(horizontal = 12.dp, vertical = 7.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = "Locked",
                    tint = SunGold,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = stringResource(R.string.label_locked),
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = SunGold,
                        letterSpacing = 0.8.sp,
                    ),
                )
            }
        }
    }
}

@Composable
private fun HomeBottomMenu(
    onMenuClick: (AppScreen) -> Unit,
) {
    Row(
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    listOf(
                        CardWarmDark.copy(alpha = 0.94f),
                        AsphaltEspresso,
                    )
                )
            )
            .border(width = 1.dp, color = CardWarmStroke.copy(alpha = 0.55f))
            .navigationBarsPadding()
            .padding(vertical = 8.dp, horizontal = 8.dp),
    ) {
        BottomMenuTab(
            label = stringResource(R.string.menu_training),
            icon = Icons.Rounded.FitnessCenter,
            testTag = "menu_training",
            onClick = { onMenuClick(AppScreen.TRAINING) },
            modifier = Modifier.weight(1f),
        )
        BottomMenuTab(
            label = stringResource(R.string.menu_team),
            icon = Icons.Rounded.Groups,
            testTag = "menu_team",
            onClick = { onMenuClick(AppScreen.TEAM) },
            modifier = Modifier.weight(1f),
        )
        BottomMenuTab(
            label = stringResource(R.string.menu_shop),
            icon = Icons.Rounded.Storefront,
            testTag = "menu_shop",
            onClick = { onMenuClick(AppScreen.SHOP) },
            modifier = Modifier.weight(1f),
        )
        BottomMenuTab(
            label = stringResource(R.string.menu_extras),
            icon = Icons.Rounded.Tune,
            testTag = "menu_extras",
            onClick = { onMenuClick(AppScreen.EXTRAS) },
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun BottomMenuTab(
    label: String,
    icon: ImageVector,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 4.dp)
            .testTag(testTag),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = SunGold,
            modifier = Modifier.size(23.dp),
        )
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(
                color = ChalkCream,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
            ),
            maxLines = 1,
        )
    }
}

@Composable
private fun EditNameDialog(
    currentName: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
) {
    var text by remember { mutableStateOf(currentName) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardWarmDark,
        title = {
            Text(
                text = "PLAYER NAME",
                style = MaterialTheme.typography.headlineMedium.copy(color = ChalkCream),
            )
        },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { if (it.length <= 16) text = it },
                singleLine = true,
                label = { Text("Street Nickname") },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = StreetOrange,
                    unfocusedBorderColor = CardWarmStroke,
                    focusedTextColor = ChalkCream,
                    unfocusedTextColor = ChalkCream,
                    focusedLabelColor = SunGold,
                    unfocusedLabelColor = ChalkMuted,
                ),
            )
        },
        confirmButton = {
            Button(
                onClick = { onSave(text) },
                colors = ButtonDefaults.buttonColors(containerColor = StreetOrange),
            ) {
                Text("Save", color = ChalkCream, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = ChalkMuted)
            }
        },
    )
}
