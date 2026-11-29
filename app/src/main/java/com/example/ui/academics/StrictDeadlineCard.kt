package com.example.ui.academics

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.DeadlineCategory
import com.example.ui.theme.AccentAmber
import com.example.ui.theme.AccentAmberMuted
import com.example.ui.theme.AccentEmerald
import com.example.ui.theme.AccentRose
import com.example.ui.theme.AccentRoseMuted
import com.example.ui.theme.BorderHairline
import com.example.ui.theme.BorderStrong
import com.example.ui.theme.ElevatedSurface
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.SubtleSurface
import com.example.ui.theme.TabularMicroTextStyle
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary
import com.example.util.DeadlineUrgency

@Composable
fun StrictDeadlineCard(
    item: StrictDeadlineUi,
    onComplete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cardShape = RoundedCornerShape(14.dp)
    val borderColor = when (item.urgency) {
        DeadlineUrgency.CRITICAL_WARNING -> AccentRose.copy(alpha = 0.6f)
        DeadlineUrgency.UPCOMING_SOON -> AccentAmber.copy(alpha = 0.5f)
        DeadlineUrgency.STANDARD -> BorderHairline
    }
    val pillBg = when (item.urgency) {
        DeadlineUrgency.CRITICAL_WARNING -> AccentRoseMuted
        DeadlineUrgency.UPCOMING_SOON -> AccentAmberMuted
        DeadlineUrgency.STANDARD -> SubtleSurface
    }
    val pillBorder = when (item.urgency) {
        DeadlineUrgency.CRITICAL_WARNING -> AccentRose.copy(alpha = 0.45f)
        DeadlineUrgency.UPCOMING_SOON -> AccentAmber.copy(alpha = 0.4f)
        DeadlineUrgency.STANDARD -> BorderStrong
    }
    val pillText = when (item.urgency) {
        DeadlineUrgency.CRITICAL_WARNING -> AccentRose
        DeadlineUrgency.UPCOMING_SOON -> AccentAmber
        DeadlineUrgency.STANDARD -> TextSecondary
    }
    val categoryLabel = when (item.category) {
        DeadlineCategory.EXAM -> stringResource(R.string.category_exam)
        DeadlineCategory.ASSIGNMENT -> stringResource(R.string.category_assignment)
        DeadlineCategory.CERTIFIED_COURSE -> stringResource(R.string.category_certified_course)
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(ElevatedSurface)
            .border(1.dp, borderColor, cardShape)
            .padding(start = 6.dp, end = 14.dp, top = 10.dp, bottom = 12.dp)
            .testTag("deadline_card_${item.id}"),
        verticalAlignment = Alignment.Top,
    ) {
        val checkInteraction = remember { MutableInteractionSource() }
        Box(
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .clip(RoundedCornerShape(10.dp))
                .clickable(
                    interactionSource = checkInteraction,
                    indication = ripple(bounded = true, color = AccentEmerald),
                    onClick = onComplete,
                )
                .testTag("complete_deadline_${item.id}"),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(20.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(ObsidianBackground)
                    .border(1.dp, BorderStrong, RoundedCornerShape(6.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = stringResource(R.string.cd_complete_deadline),
                    tint = TextTertiary.copy(alpha = 0.35f),
                    modifier = Modifier.size(13.dp),
                )
            }
        }

        Spacer(modifier = Modifier.width(4.dp))

        Column(modifier = Modifier.weight(1f)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(ObsidianBackground)
                                .border(1.dp, BorderHairline, RoundedCornerShape(6.dp))
                                .padding(horizontal = 7.dp, vertical = 2.dp),
                        ) {
                            Text(
                                text = categoryLabel,
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                                color = TextSecondary,
                            )
                        }

                        if (item.courseCode.isNotBlank()) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(SubtleSurface)
                                    .border(1.dp, BorderHairline, RoundedCornerShape(6.dp))
                                    .padding(horizontal = 7.dp, vertical = 2.dp),
                            ) {
                                Text(
                                    text = item.courseCode,
                                    style = TabularMicroTextStyle.copy(fontSize = 10.sp),
                                    color = TextPrimary,
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(pillBg)
                        .border(1.dp, pillBorder, RoundedCornerShape(8.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = item.countdownLabel,
                        style = TabularMicroTextStyle,
                        color = pillText,
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = item.dueDateTimeLabel,
                    style = TabularMicroTextStyle,
                    color = TextSecondary,
                )

                Text(
                    text = if (item.urgency == DeadlineUrgency.CRITICAL_WARNING) {
                        stringResource(R.string.deadline_warning_active)
                    } else {
                        stringResource(R.string.deadline_alert_lead, item.alertLeadTimeDays)
                    },
                    style = TabularMicroTextStyle.copy(fontSize = 10.sp),
                    color = if (item.urgency == DeadlineUrgency.CRITICAL_WARNING) AccentRose else TextTertiary,
                )
            }
        }
    }
}
