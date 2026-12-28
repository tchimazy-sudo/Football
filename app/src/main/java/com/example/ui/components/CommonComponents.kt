package com.example.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.ui.theme.AsphaltEspresso
import com.example.ui.theme.CardWarmDark
import com.example.ui.theme.CardWarmStroke
import com.example.ui.theme.ChalkCream
import com.example.ui.theme.StreetOrange
import com.example.ui.theme.StreetOrangeDark
import com.example.ui.theme.StreetOrangeGlow
import com.example.ui.theme.SunGold

@Composable
fun StreetImage(
    @DrawableRes resId: Int,
    contentDescription: String,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(resId)
    } else {
        null
    }
    AsyncImage(
        model = resId,
        contentDescription = contentDescription,
        placeholder = previewPainter,
        error = previewPainter,
        contentScale = contentScale,
        modifier = modifier,
    )
}

@Composable
fun CoinPill(
    coins: Int,
    modifier: Modifier = Modifier,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(AsphaltEspresso.copy(alpha = 0.84f))
            .border(1.5.dp, SunGold.copy(alpha = 0.72f), RoundedCornerShape(50))
            .padding(horizontal = 12.dp, vertical = 7.dp),
    ) {
        Icon(
            imageVector = Icons.Rounded.MonetizationOn,
            contentDescription = "Coins",
            tint = SunGold,
            modifier = Modifier.size(19.dp),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = coins.toString(),
            style = MaterialTheme.typography.titleLarge.copy(
                fontSize = 20.sp,
                color = SunGold,
                fontWeight = FontWeight.ExtraBold,
            ),
        )
    }
}

@Composable
fun OrangeActionButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    height: Dp = 56.dp,
    enabled: Boolean = true,
    testTag: String = "orange_action_button",
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val bevelOffset by animateDpAsState(
        targetValue = if (pressed) 4.dp else 0.dp,
        animationSpec = spring(stiffness = 700f),
        label = "bevel",
    )
    val shape = RoundedCornerShape(16.dp)

    Box(
        modifier = modifier
            .height(height + 5.dp)
            .testTag(testTag),
    ) {
        // Bottom 3D extruded lip
        Box(
            modifier = Modifier
                .matchParentSize()
                .padding(top = 5.dp)
                .clip(shape)
                .background(if (enabled) StreetOrangeDark else Color(0xFF47372F)),
        )
        // Top glowing surface
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .height(height)
                .offset(y = bevelOffset)
                .clip(shape)
                .background(
                    if (enabled) {
                        Brush.verticalGradient(
                            colors = listOf(StreetOrangeGlow, StreetOrange)
                        )
                    } else {
                        Brush.verticalGradient(
                            colors = listOf(Color(0xFF6B5B53), Color(0xFF554740))
                        )
                    }
                )
                .border(
                    width = 1.dp,
                    color = if (enabled) ChalkCream.copy(alpha = 0.28f) else Color.Transparent,
                    shape = shape,
                )
                .clickable(
                    enabled = enabled,
                    interactionSource = interactionSource,
                    indication = ripple(color = ChalkCream.copy(alpha = 0.25f)),
                    onClick = onClick,
                ),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = ChalkCream,
                        modifier = Modifier.size(24.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text(
                    text = text.uppercase(),
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontSize = 24.sp,
                        letterSpacing = 1.2.sp,
                        color = ChalkCream,
                        fontWeight = FontWeight.ExtraBold,
                    ),
                )
            }
        }
    }
}

@Composable
fun SubScreenTopBar(
    title: String,
    coins: Int,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        IconButton(
            onClick = onBack,
            modifier = Modifier
                .clip(CircleShape)
                .background(CardWarmDark.copy(alpha = 0.9f))
                .border(1.dp, CardWarmStroke, CircleShape)
                .testTag("back_button"),
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = "Back",
                tint = ChalkCream,
                modifier = Modifier.size(22.dp),
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = title.uppercase(),
            style = MaterialTheme.typography.headlineLarge.copy(
                color = ChalkCream,
                letterSpacing = 1.0.sp,
            ),
            modifier = Modifier.weight(1f),
        )
        CoinPill(coins = coins)
    }
}
