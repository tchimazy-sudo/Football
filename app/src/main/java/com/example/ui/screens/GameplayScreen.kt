package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SportsSoccer
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.drawStreetRondoScene
import com.example.model.MatchEvent
import com.example.model.MatchSnapshot
import com.example.model.MatchStatus
import com.example.model.PlayerProfile
import com.example.ui.components.OrangeActionButton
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
import kotlin.math.hypot
import kotlin.math.roundToInt

@Composable
fun GameplayScreen(
    snapshot: MatchSnapshot,
    profile: PlayerProfile,
    onTickFrame: (Float) -> Unit,
    onJoystickChanged: (Float, Float) -> Unit,
    onPassTap: () -> Unit,
    onDashTap: () -> Unit,
    onPauseToggle: () -> Unit,
    onResume: () -> Unit,
    onPlayAgain: () -> Unit,
    onExitHome: () -> Unit,
) {
    val haptics = LocalHapticFeedback.current

    BackHandler {
        if (snapshot.status == MatchStatus.PLAYING) {
            onPauseToggle()
        } else {
            onExitHome()
        }
    }

    // Smooth 60fps simulation frame loop
    LaunchedEffect(Unit) {
        var lastNanos = 0L
        while (true) {
            withFrameNanos { frameNanos ->
                if (lastNanos != 0L) {
                    val dt = (frameNanos - lastNanos) / 1_000_000_000f
                    onTickFrame(dt)
                }
                lastNanos = frameNanos
            }
        }
    }

    // Haptic juice on key moments
    LaunchedEffect(snapshot.eventSeq) {
        if (!profile.hapticsEnabled || snapshot.eventSeq == 0L) return@LaunchedEffect
        when (snapshot.lastEvent) {
            MatchEvent.PASS, MatchEvent.DASH ->
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            MatchEvent.INTERCEPT_USER_IN, MatchEvent.INTERCEPT_USER_OUT, MatchEvent.WIN ->
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            MatchEvent.SPEED_UP ->
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            MatchEvent.NONE -> Unit
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Full-screen isometric 2.5D street football canvas
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawStreetRondoScene(
                snapshot = snapshot,
                equippedKit = profile.equippedKit,
                equippedBall = profile.equippedBall,
            )
        }

        // Top CENTER HUD pill: IN THE MIDDLE | Passes 0/15 | Timer
        TopGameplayHud(
            snapshot = snapshot,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .windowInsetsPadding(WindowInsets.displayCutout)
                .padding(top = 10.dp),
        )

        // Small Pause button top RIGHT corner
        IconButton(
            onClick = onPauseToggle,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .windowInsetsPadding(WindowInsets.displayCutout)
                .padding(top = 8.dp, end = 14.dp)
                .clip(CircleShape)
                .background(AsphaltEspresso.copy(alpha = 0.72f))
                .border(1.2.dp, CardWarmStroke, CircleShape)
                .testTag("pause_button"),
        ) {
            Icon(
                imageVector = Icons.Rounded.Pause,
                contentDescription = stringResource(R.string.cd_pause_game),
                tint = ChalkCream,
                modifier = Modifier.size(20.dp),
            )
        }

        // Dynamic event banner ("YOU GO IN!", "FASTER MARKER!", etc.)
        AnimatedVisibility(
            visible = snapshot.bannerText != null && snapshot.status == MatchStatus.PLAYING,
            enter = fadeIn() + scaleIn(initialScale = 0.85f),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .windowInsetsPadding(WindowInsets.displayCutout)
                .padding(top = 60.dp),
        ) {
            val isAlert = snapshot.bannerText?.contains("GO IN") == true
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(
                        if (isAlert) MarkerRed.copy(alpha = 0.94f) else AsphaltEspresso.copy(alpha = 0.86f)
                    )
                    .border(
                        width = 1.5.dp,
                        color = if (isAlert) Color(0xFFFFB4B4) else SunGold,
                        shape = RoundedCornerShape(50),
                    )
                    .padding(horizontal = 18.dp, vertical = 5.dp),
            ) {
                Text(
                    text = snapshot.bannerText.orEmpty(),
                    style = MaterialTheme.typography.titleLarge.copy(
                        color = ChalkCream,
                        letterSpacing = 1.2.sp,
                        fontSize = 18.sp,
                    ),
                )
            }
        }

        // Landscape multi-touch controls with safe edge margins so players & goals stay clear
        if (snapshot.status == MatchStatus.PLAYING) {
            // Bottom LEFT: Big transparent analogue joystick
            VirtualJoystick(
                onJoystickChanged = onJoystickChanged,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .windowInsetsPadding(WindowInsets.displayCutout)
                    .padding(start = 24.dp, bottom = 18.dp)
                    .testTag("virtual_joystick"),
            )

            // Bottom RIGHT: [Dash] smaller directly above [Pass] big + compact Stamina Bar
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .windowInsetsPadding(WindowInsets.displayCutout)
                    .padding(end = 26.dp, bottom = 18.dp),
            ) {
                // Sleek stamina bar above Dash
                StaminaBar(
                    stamina = snapshot.userStamina,
                    modifier = Modifier.testTag("stamina_bar"),
                )

                // Smaller Dash button above Pass
                ActionRoundButton(
                    label = stringResource(R.string.action_dash),
                    icon = Icons.Rounded.Bolt,
                    accentColor = StreetOrange,
                    buttonSizeDp = 64.dp,
                    highlight = false,
                    cooldownRatio = snapshot.userDashCooldownRatio,
                    onClick = onDashTap,
                    modifier = Modifier.testTag("dash_button"),
                )

                // Big Pass button (or Lunge when YOU are in the middle)
                ActionRoundButton(
                    label = if (snapshot.userIsMarker) "Lunge" else stringResource(R.string.action_pass),
                    icon = Icons.Rounded.SportsSoccer,
                    accentColor = if (snapshot.userIsMarker) MarkerRed else PitchBlue,
                    buttonSizeDp = 88.dp,
                    highlight = snapshot.userHasBall && !snapshot.userIsMarker,
                    cooldownRatio = 0f,
                    onClick = onPassTap,
                    modifier = Modifier.testTag("pass_button"),
                )
            }
        }

        // Pause overlay
        if (snapshot.status == MatchStatus.PAUSED) {
            MatchOverlayCard(
                title = "PAUSED",
                subtitle = if (snapshot.isTrainingMode) "Free Rondo Drill" else "Passes ${snapshot.passes}/${snapshot.targetPasses} • ${formatTimer(snapshot.timeRemainingSeconds)}",
                accentColor = SunGold,
                primaryText = stringResource(R.string.action_resume),
                primaryIcon = Icons.Rounded.PlayArrow,
                onPrimary = onResume,
                secondaryText = stringResource(R.string.action_play_again),
                onSecondary = onPlayAgain,
                onHome = onExitHome,
            )
        }

        // WIN Celebration Overlay!
        if (snapshot.status == MatchStatus.WIN) {
            MatchOverlayCard(
                title = "YOU WIN!",
                subtitle = "15 straight passes past Tawanda!",
                accentColor = SunGold,
                badgeIcon = Icons.Rounded.EmojiEvents,
                coinsEarned = snapshot.lastCoinsEarned,
                statsLine = if (snapshot.turnoversThisMatch == 0) {
                    "Clean sheet bonus • Time ${formatTimer(snapshot.timeRemainingSeconds)}"
                } else {
                    "Turnovers: ${snapshot.turnoversThisMatch} • Time ${formatTimer(snapshot.timeRemainingSeconds)}"
                },
                primaryText = stringResource(R.string.action_play_again),
                primaryIcon = Icons.Rounded.Refresh,
                onPrimary = onPlayAgain,
                secondaryText = stringResource(R.string.action_home),
                onSecondary = onExitHome,
                onHome = null,
            )
        }

        // Time Up Overlay
        if (snapshot.status == MatchStatus.TIME_UP) {
            MatchOverlayCard(
                title = "FULL TIME",
                subtitle = "Best streak: ${snapshot.bestStreakThisMatch}/${snapshot.targetPasses} passes",
                accentColor = StreetOrange,
                coinsEarned = snapshot.lastCoinsEarned,
                statsLine = "Keep the ball moving faster to hit 15!",
                primaryText = stringResource(R.string.action_play_again),
                primaryIcon = Icons.Rounded.Refresh,
                onPrimary = onPlayAgain,
                secondaryText = stringResource(R.string.action_home),
                onSecondary = onExitHome,
                onHome = null,
            )
        }
    }
}

@Composable
private fun TopGameplayHud(
    snapshot: MatchSnapshot,
    modifier: Modifier = Modifier,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(AsphaltEspresso.copy(alpha = 0.78f))
            .border(
                width = 1.2.dp,
                color = if (snapshot.userIsMarker) MarkerRed else CardWarmStroke,
                shape = RoundedCornerShape(50),
            )
            .padding(horizontal = 18.dp, vertical = 7.dp),
    ) {
        Text(
            text = if (snapshot.userIsMarker) {
                stringResource(R.string.hud_you_are_in)
            } else {
                stringResource(R.string.hud_in_the_middle)
            },
            style = MaterialTheme.typography.titleLarge.copy(
                fontSize = 15.sp,
                color = if (snapshot.userIsMarker) MarkerRed else SunGold,
                letterSpacing = 0.8.sp,
            ),
        )

        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(CardWarmElevated.copy(alpha = 0.9f))
                .padding(horizontal = 10.dp, vertical = 3.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.SportsSoccer,
                contentDescription = null,
                tint = PitchBlue,
                modifier = Modifier.size(15.dp),
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = "Passes ${snapshot.passes}/${snapshot.targetPasses}",
                style = MaterialTheme.typography.titleLarge.copy(
                    color = ChalkCream,
                    fontSize = 16.sp,
                ),
                modifier = Modifier.testTag("passes_counter"),
            )
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Rounded.Timer,
                contentDescription = null,
                tint = SunGold,
                modifier = Modifier.size(15.dp),
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = if (snapshot.isTrainingMode) "∞" else formatTimer(snapshot.timeRemainingSeconds),
                style = MaterialTheme.typography.titleLarge.copy(
                    color = if (snapshot.timeRemainingSeconds < 25f && !snapshot.isTrainingMode) {
                        MarkerRed
                    } else {
                        ChalkCream
                    },
                    fontSize = 16.sp,
                ),
                modifier = Modifier.testTag("match_timer"),
            )
        }
    }
}

@Composable
private fun StaminaBar(
    stamina: Float,
    modifier: Modifier = Modifier,
) {
    val barColor = if (stamina < 0.42f) MarkerRed else SunGold
    Box(
        modifier = modifier
            .width(66.dp)
            .height(7.dp)
            .clip(RoundedCornerShape(50))
            .background(AsphaltEspresso.copy(alpha = 0.72f))
            .border(1.dp, ChalkCream.copy(alpha = 0.4f), RoundedCornerShape(50)),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(stamina.coerceIn(0f, 1f))
                .height(7.dp)
                .clip(RoundedCornerShape(50))
                .background(barColor),
        )
    }
}

@Composable
private fun VirtualJoystick(
    onJoystickChanged: (Float, Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val baseSize = 140.dp
    var thumbOffset by remember { mutableStateOf(Offset.Zero) }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(baseSize)
            .clip(CircleShape)
            .background(AsphaltEspresso.copy(alpha = 0.42f))
            .border(2.dp, ChalkCream.copy(alpha = 0.36f), CircleShape)
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { start ->
                        val maxR = size.width * 0.34f
                        val center = Offset(size.width / 2f, size.height / 2f)
                        val delta = start - center
                        val dist = hypot(delta.x, delta.y)
                        val clamped = if (dist > maxR) delta * (maxR / dist) else delta
                        thumbOffset = clamped
                        onJoystickChanged(clamped.x / maxR, clamped.y / maxR)
                    },
                    onDragEnd = {
                        thumbOffset = Offset.Zero
                        onJoystickChanged(0f, 0f)
                    },
                    onDragCancel = {
                        thumbOffset = Offset.Zero
                        onJoystickChanged(0f, 0f)
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        val maxR = size.width * 0.34f
                        val raw = thumbOffset + dragAmount
                        val dist = hypot(raw.x, raw.y)
                        val clamped = if (dist > maxR) raw * (maxR / dist) else raw
                        thumbOffset = clamped
                        onJoystickChanged(clamped.x / maxR, clamped.y / maxR)
                    },
                )
            },
    ) {
        // Subtle directional crosshair dots
        Box(
            modifier = Modifier
                .size(6.dp)
                .align(Alignment.TopCenter)
                .padding(top = 10.dp)
                .clip(CircleShape)
                .background(ChalkCream.copy(alpha = 0.3f)),
        )
        // Draggable thumb knob
        Box(
            modifier = Modifier
                .offset { IntOffset(thumbOffset.x.roundToInt(), thumbOffset.y.roundToInt()) }
                .size(52.dp)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        listOf(ChalkCream.copy(alpha = 0.65f), ChalkCream.copy(alpha = 0.28f))
                    )
                )
                .border(2.dp, ChalkCream.copy(alpha = 0.72f), CircleShape),
        )
    }
}

@Composable
private fun ActionRoundButton(
    label: String,
    icon: ImageVector,
    accentColor: Color,
    buttonSizeDp: androidx.compose.ui.unit.Dp,
    highlight: Boolean,
    cooldownRatio: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(buttonSizeDp)
            .clip(CircleShape)
            .background(
                if (pressed) accentColor.copy(alpha = 0.78f)
                else accentColor.copy(alpha = if (highlight) 0.52f else 0.34f)
            )
            .border(
                width = if (highlight) 3.dp else 2.dp,
                color = if (highlight) ChalkCream else ChalkCream.copy(alpha = 0.62f),
                shape = CircleShape,
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = cooldownRatio <= 0.01f,
                onClick = onClick,
            ),
    ) {
        if (cooldownRatio > 0.01f) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawArc(
                    color = ChalkCream.copy(alpha = 0.85f),
                    startAngle = -90f,
                    sweepAngle = 360f * (1f - cooldownRatio),
                    useCenter = false,
                    topLeft = Offset(5f, 5f),
                    size = Size(size.width - 10f, size.height - 10f),
                    style = Stroke(width = 6f, cap = StrokeCap.Round),
                )
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (cooldownRatio > 0.01f) ChalkCream.copy(alpha = 0.5f) else ChalkCream,
                modifier = Modifier.size(26.dp),
            )
            Text(
                text = label.uppercase(),
                style = MaterialTheme.typography.labelSmall.copy(
                    color = if (cooldownRatio > 0.01f) ChalkCream.copy(alpha = 0.55f) else ChalkCream,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.6.sp,
                ),
            )
        }
    }
}

@Composable
private fun MatchOverlayCard(
    title: String,
    subtitle: String,
    accentColor: Color,
    primaryText: String,
    primaryIcon: ImageVector,
    onPrimary: () -> Unit,
    secondaryText: String,
    onSecondary: () -> Unit,
    onHome: (() -> Unit)?,
    badgeIcon: ImageVector? = null,
    coinsEarned: Int? = null,
    statsLine: String? = null,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(AsphaltEspresso.copy(alpha = 0.68f))
            .padding(16.dp),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .widthIn(max = 420.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(CardWarmDark)
                .border(2.dp, accentColor.copy(alpha = 0.8f), RoundedCornerShape(24.dp))
                .padding(horizontal = 22.dp, vertical = 16.dp),
        ) {
            if (badgeIcon != null) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(SunGold.copy(alpha = 0.2f))
                        .border(2.dp, SunGold, CircleShape),
                ) {
                    Icon(badgeIcon, contentDescription = null, tint = SunGold, modifier = Modifier.size(28.dp))
                }
                Spacer(modifier = Modifier.height(6.dp))
            }

            Text(
                text = title,
                style = MaterialTheme.typography.displayMedium.copy(
                    color = accentColor,
                    fontSize = 34.sp,
                    letterSpacing = 1.4.sp,
                ),
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyLarge.copy(color = ChalkCream),
            )

            if (coinsEarned != null && coinsEarned > 0) {
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(CardWarmElevated)
                        .border(1.5.dp, SunGold, RoundedCornerShape(50))
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                ) {
                    Icon(Icons.Rounded.MonetizationOn, contentDescription = null, tint = SunGold, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "+$coinsEarned COINS",
                        style = MaterialTheme.typography.titleLarge.copy(color = SunGold, fontSize = 18.sp),
                    )
                }
            }

            if (statsLine != null) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = statsLine,
                    style = MaterialTheme.typography.bodyMedium.copy(color = ChalkMuted),
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            OrangeActionButton(
                text = primaryText,
                icon = primaryIcon,
                onClick = onPrimary,
                modifier = Modifier.fillMaxWidth(),
                testTag = "overlay_primary_button",
            )
            Spacer(modifier = Modifier.height(10.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(CardWarmElevated)
                        .border(1.dp, CardWarmStroke, RoundedCornerShape(14.dp))
                        .clickable(onClick = onSecondary)
                        .testTag("overlay_secondary_button"),
                ) {
                    Text(
                        text = secondaryText.uppercase(),
                        style = MaterialTheme.typography.titleMedium.copy(color = ChalkCream, fontSize = 14.sp),
                    )
                }
                if (onHome != null) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(CardWarmElevated)
                            .border(1.dp, CardWarmStroke, RoundedCornerShape(14.dp))
                            .clickable(onClick = onHome)
                            .testTag("overlay_home_button"),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Home, contentDescription = null, tint = ChalkCream, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "HOME",
                                style = MaterialTheme.typography.titleMedium.copy(color = ChalkCream, fontSize = 14.sp),
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun formatTimer(seconds: Float): String {
    val total = seconds.toInt().coerceAtLeast(0)
    val m = total / 60
    val s = total % 60
    return "$m:${s.toString().padStart(2, '0')}"
}
