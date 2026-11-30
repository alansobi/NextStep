package com.example.ui.today

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.AccentAmber
import com.example.ui.theme.AccentAmberMuted
import com.example.ui.theme.AccentEmerald
import com.example.ui.theme.AccentEmeraldMuted
import com.example.ui.theme.AccentIndigo
import com.example.ui.theme.AccentIndigoLight
import com.example.ui.theme.AccentIndigoMuted
import com.example.ui.theme.AccentSky
import com.example.ui.theme.AccentSkyMuted
import com.example.ui.theme.BorderHairline
import com.example.ui.theme.ElevatedSurface
import com.example.ui.theme.TabularMicroTextStyle
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun ActiveSplitSummaryCard(
    summary: ActiveSplitSummaryUi,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(12.dp)
    val isDone = summary.isSessionComplete
    val accentColor = when {
        summary.isRestDay -> AccentEmerald
        isDone -> AccentEmerald
        else -> AccentIndigoLight
    }
    val badgeBg = when {
        summary.isRestDay -> AccentEmeraldMuted
        isDone -> AccentEmeraldMuted
        else -> AccentIndigoMuted
    }
    val borderBrush = Brush.linearGradient(
        colors = listOf(
            accentColor.copy(alpha = 0.48f),
            BorderHairline,
        ),
    )
    val cardBrush = Brush.linearGradient(
        colors = listOf(
            Color(0xFF17171D),
            ElevatedSurface,
        ),
    )
    val interactionSource = remember { MutableInteractionSource() }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clip(shape)
            .background(cardBrush)
            .drawBehind {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(badgeBg, badgeBg.copy(alpha = 0f)),
                        center = Offset(28.dp.toPx(), size.height / 2f),
                        radius = 110.dp.toPx(),
                    ),
                )
            }
            .border(1.dp, borderBrush, shape)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = true, color = AccentIndigo),
                onClick = onClick,
            )
            .padding(horizontal = 14.dp, vertical = 10.dp)
            .testTag("active_split_summary_card"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f),
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(badgeBg)
                    .border(1.dp, accentColor.copy(alpha = 0.3f), RoundedCornerShape(8.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.FitnessCenter,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(16.dp),
                )
            }

            Spacer(modifier = Modifier.width(10.dp))

            Text(
                text = stringResource(R.string.section_active_split),
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = TextSecondary,
                maxLines = 1,
            )

            Spacer(modifier = Modifier.width(8.dp))

            Text(
                text = if (summary.isRestDay) {
                    stringResource(R.string.today_rest_day_title)
                } else {
                    summary.splitName
                },
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Spacer(modifier = Modifier.width(8.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(badgeBg)
                    .border(1.dp, accentColor.copy(alpha = 0.35f), RoundedCornerShape(6.dp))
                    .padding(horizontal = 8.dp, vertical = 3.dp),
            ) {
                Text(
                    text = when {
                        summary.isRestDay -> stringResource(R.string.today_rest_day_badge)
                        isDone -> stringResource(R.string.today_split_complete)
                        else -> stringResource(
                            R.string.today_split_status,
                            summary.completedExercises,
                            summary.totalExercises,
                            summary.completedSets,
                            summary.totalSets,
                        )
                    },
                    style = TabularMicroTextStyle.copy(fontSize = 11.sp),
                    color = accentColor,
                )
            }

            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = TextSecondary,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Composable
fun TodayRecoverySummaryCard(
    sleepSummary: TodaySleepSummaryUi,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(12.dp)
    val accentColor = when {
        sleepSummary.isLogged && sleepSummary.isOptimal -> AccentEmerald
        sleepSummary.isLogged -> AccentAmber
        else -> AccentSky
    }
    val badgeBg = when {
        sleepSummary.isLogged && sleepSummary.isOptimal -> AccentEmeraldMuted
        sleepSummary.isLogged -> AccentAmberMuted
        else -> AccentSkyMuted
    }
    val borderBrush = Brush.linearGradient(
        colors = listOf(
            accentColor.copy(alpha = 0.42f),
            BorderHairline,
        ),
    )
    val cardBrush = Brush.linearGradient(
        colors = listOf(
            Color(0xFF17171D),
            ElevatedSurface,
        ),
    )
    val interactionSource = remember { MutableInteractionSource() }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clip(shape)
            .background(cardBrush)
            .drawBehind {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(badgeBg, badgeBg.copy(alpha = 0f)),
                        center = Offset(28.dp.toPx(), size.height / 2f),
                        radius = 110.dp.toPx(),
                    ),
                )
            }
            .border(1.dp, borderBrush, shape)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = true, color = accentColor),
                onClick = onClick,
            )
            .padding(horizontal = 14.dp, vertical = 10.dp)
            .testTag("today_recovery_summary_card"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f),
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(badgeBg)
                    .border(1.dp, accentColor.copy(alpha = 0.3f), RoundedCornerShape(8.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Bedtime,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(16.dp),
                )
            }

            Spacer(modifier = Modifier.width(10.dp))

            Text(
                text = stringResource(R.string.section_today_recovery),
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Spacer(modifier = Modifier.width(8.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(badgeBg)
                    .border(1.dp, accentColor.copy(alpha = 0.35f), RoundedCornerShape(6.dp))
                    .padding(horizontal = 8.dp, vertical = 3.dp),
            ) {
                Text(
                    text = if (sleepSummary.isLogged && sleepSummary.hoursLabel != null) {
                        stringResource(R.string.today_sleep_logged, sleepSummary.hoursLabel)
                    } else {
                        stringResource(R.string.today_sleep_unlogged)
                    },
                    style = TabularMicroTextStyle.copy(fontSize = 11.sp),
                    color = accentColor,
                )
            }

            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = TextSecondary,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}
