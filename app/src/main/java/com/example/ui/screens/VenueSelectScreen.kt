package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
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
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.SportsSoccer
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.VenueType
import com.example.ui.components.OrangeActionButton
import com.example.ui.components.StreetImage
import com.example.ui.components.SubScreenTopBar
import com.example.ui.theme.AsphaltEspresso
import com.example.ui.theme.CardWarmDark
import com.example.ui.theme.CardWarmStroke
import com.example.ui.theme.ChalkCream
import com.example.ui.theme.ChalkMuted
import com.example.ui.theme.StreetOrange
import com.example.ui.theme.SunGold

@Composable
fun VenueSelectScreen(
    selectedVenue: VenueType,
    coins: Int,
    onSelectVenue: (VenueType) -> Unit,
    onStartClicked: () -> Unit,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)

    Box(modifier = Modifier.fillMaxSize()) {
        StreetImage(
            resId = R.drawable.img_home_backdrop_1798463781085,
            contentDescription = stringResource(R.string.cd_home_backdrop),
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            AsphaltEspresso.copy(alpha = 0.85f),
                            AsphaltEspresso.copy(alpha = 0.78f),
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
            SubScreenTopBar(
                title = stringResource(R.string.venue_select_title),
                coins = coins,
                onBack = onBack,
            )

            Column(
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 6.dp),
            ) {
                Text(
                    text = "Choose where the squad plays today:",
                    style = MaterialTheme.typography.bodyLarge.copy(color = ChalkMuted),
                )

                VenueCard(
                    number = "1",
                    venue = VenueType.BEHIND_THE_HOUSE,
                    imageRes = R.drawable.img_venue_house_1798463765184,
                    description = stringResource(R.string.venue_house_desc),
                    isSelected = selectedVenue == VenueType.BEHIND_THE_HOUSE,
                    testTag = "venue_card_house",
                    onClick = { onSelectVenue(VenueType.BEHIND_THE_HOUSE) },
                )

                VenueCard(
                    number = "2",
                    venue = VenueType.IN_THE_NEIGHBOURHOOD,
                    imageRes = R.drawable.img_venue_neighbourhood_1798463765895,
                    description = stringResource(R.string.venue_neighbourhood_desc),
                    isSelected = selectedVenue == VenueType.IN_THE_NEIGHBOURHOOD,
                    testTag = "venue_card_neighbourhood",
                    onClick = { onSelectVenue(VenueType.IN_THE_NEIGHBOURHOOD) },
                )
            }

            // Bottom Start button
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(AsphaltEspresso.copy(alpha = 0.94f))
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 10.dp),
                ) {
                    Text(
                        text = "SELECTED PITCH",
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = ChalkMuted,
                            letterSpacing = 1.0.sp,
                        ),
                    )
                    Text(
                        text = selectedVenue.title,
                        style = MaterialTheme.typography.titleMedium.copy(
                            color = SunGold,
                            fontWeight = FontWeight.Bold,
                        ),
                    )
                }
                OrangeActionButton(
                    text = stringResource(R.string.action_start),
                    icon = Icons.Rounded.SportsSoccer,
                    onClick = onStartClicked,
                    height = 60.dp,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "start_match_button",
                )
            }
        }
    }
}

@Composable
private fun VenueCard(
    number: String,
    venue: VenueType,
    imageRes: Int,
    description: String,
    isSelected: Boolean,
    testTag: String,
    onClick: () -> Unit,
) {
    val borderColor by animateColorAsState(
        targetValue = if (isSelected) StreetOrange else CardWarmStroke,
        label = "venue_border",
    )
    val shape = RoundedCornerShape(22.dp)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(CardWarmDark)
            .border(width = if (isSelected) 2.5.dp else 1.dp, color = borderColor, shape = shape)
            .clickable(onClick = onClick)
            .testTag(testTag),
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp),
            ) {
                StreetImage(
                    resId = imageRes,
                    contentDescription = venue.title,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color.Transparent,
                                    AsphaltEspresso.copy(alpha = 0.25f),
                                    CardWarmDark.copy(alpha = 0.94f),
                                )
                            )
                        )
                )

                // Number pill + tagline
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(12.dp),
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(if (isSelected) StreetOrange else AsphaltEspresso.copy(alpha = 0.8f)),
                    ) {
                        Text(
                            text = number,
                            style = MaterialTheme.typography.titleMedium.copy(
                                color = ChalkCream,
                                fontWeight = FontWeight.ExtraBold,
                            ),
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(AsphaltEspresso.copy(alpha = 0.78f))
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                    ) {
                        Text(
                            text = venue.tagline,
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = SunGold,
                                fontSize = 10.sp,
                            ),
                        )
                    }
                }

                // Selected check badge
                if (isSelected) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(12.dp)
                            .clip(RoundedCornerShape(50))
                            .background(StreetOrange)
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = "Selected",
                            tint = ChalkCream,
                            modifier = Modifier.size(14.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "SELECTED",
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = ChalkCream,
                                fontSize = 10.sp,
                            ),
                        )
                    }
                }
            }

            Column(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            ) {
                Text(
                    text = venue.title.uppercase(),
                    style = MaterialTheme.typography.headlineMedium.copy(
                        color = ChalkCream,
                        fontSize = 26.sp,
                    ),
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        color = ChalkMuted,
                    ),
                )
            }
        }
    }
}
