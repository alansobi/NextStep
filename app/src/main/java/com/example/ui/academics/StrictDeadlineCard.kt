package com.example.ui.academics

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.DeadlineCategory
import com.example.ui.theme.AccentAmber
import com.example.ui.theme.AccentAmberMuted
import com.example.ui.theme.AccentEmerald
import com.example.ui.theme.AccentEmeraldMuted
import com.example.ui.theme.AccentIndigo
import com.example.ui.theme.AccentIndigoLight
import com.example.ui.theme.AccentIndigoMuted
import com.example.ui.theme.AccentRose
import com.example.ui.theme.AccentRoseMuted
import com.example.ui.theme.AccentSky
import com.example.ui.theme.AccentSkyMuted
import com.example.ui.theme.AccentViolet
import com.example.ui.theme.AccentVioletMuted
import com.example.ui.theme.BorderHairline
import com.example.ui.theme.ElevatedSurface
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.TabularMicroTextStyle
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary
import com.example.util.AcademicFormatters
import com.example.util.DeadlineUrgency

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun StrictDeadlineCard(
    item: StrictDeadlineUi,
    onToggleComplete: () -> Unit,
    onLongClick: () -> Unit = {},
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isChecked = item.isCompleted
    val cardShape = RoundedCornerShape(14.dp)
    val haptics = LocalHapticFeedback.current
    val cardInteraction = remember { MutableInteractionSource() }

    val categoryColor = when (item.category) {
        DeadlineCategory.EXAM -> AccentIndigoLight
        DeadlineCategory.ASSIGNMENT -> AccentSky
        DeadlineCategory.CERTIFIED_COURSE -> AccentViolet
    }
    val categoryBg = when (item.category) {
        DeadlineCategory.EXAM -> AccentIndigoMuted
        DeadlineCategory.ASSIGNMENT -> AccentSkyMuted
        DeadlineCategory.CERTIFIED_COURSE -> AccentVioletMuted
    }
    val categoryLabel = when (item.category) {
        DeadlineCategory.EXAM -> stringResource(R.string.category_exam)
        DeadlineCategory.ASSIGNMENT -> stringResource(R.string.category_assignment)
        DeadlineCategory.CERTIFIED_COURSE -> stringResource(R.string.category_certified_course)
    }

    val borderColor = when {
        isChecked -> AccentEmerald.copy(alpha = 0.4f)
        item.urgency == DeadlineUrgency.CRITICAL_WARNING -> AccentRose.copy(alpha = 0.55f)
        item.urgency == DeadlineUrgency.UPCOMING_SOON -> AccentAmber.copy(alpha = 0.45f)
        else -> BorderHairline
    }

    val pillBg = when {
        isChecked -> AccentEmeraldMuted
        item.urgency == DeadlineUrgency.CRITICAL_WARNING -> AccentRoseMuted
        item.urgency == DeadlineUrgency.UPCOMING_SOON -> AccentAmberMuted
        else -> AccentIndigoMuted
    }
    val pillBorder = when {
        isChecked -> AccentEmerald.copy(alpha = 0.45f)
        item.urgency == DeadlineUrgency.CRITICAL_WARNING -> AccentRose.copy(alpha = 0.5f)
        item.urgency == DeadlineUrgency.UPCOMING_SOON -> AccentAmber.copy(alpha = 0.45f)
        else -> AccentIndigo.copy(alpha = 0.35f)
    }
    val pillText = when {
        isChecked -> AccentEmerald
        item.urgency == DeadlineUrgency.CRITICAL_WARNING -> AccentRose
        item.urgency == DeadlineUrgency.UPCOMING_SOON -> AccentAmber
        else -> AccentIndigoLight
    }

    val checkDescription = stringResource(R.string.cd_complete_deadline)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(ElevatedSurface)
            .border(1.dp, borderColor, cardShape)
            .combinedClickable(
                interactionSource = cardInteraction,
                indication = null,
                onClick = {},
                onLongClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    onLongClick()
                },
            )
            .padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 12.dp)
            .testTag("deadline_card_${item.id}"),
    ) {
        // Tier 1: Metadata tags (left) + Countdown badge & delete icon (right)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(categoryBg)
                        .border(1.dp, categoryColor.copy(alpha = 0.35f), RoundedCornerShape(6.dp))
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(5.dp)
                            .clip(CircleShape)
                            .background(categoryColor),
                    )
                    Text(
                        text = categoryLabel,
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                        color = categoryColor,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                val cleanTag = AcademicFormatters.sanitizeCourseTag(item.courseCode)
                if (cleanTag.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(AccentIndigoMuted)
                            .border(1.dp, AccentIndigo.copy(alpha = 0.3f), RoundedCornerShape(6.dp))
                            .padding(horizontal = 8.dp, vertical = 3.dp),
                    ) {
                        Text(
                            text = cleanTag,
                            style = TabularMicroTextStyle.copy(fontSize = 10.sp),
                            color = AccentIndigoLight,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(pillBg)
                        .border(1.dp, pillBorder, RoundedCornerShape(8.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = if (isChecked) {
                            stringResource(R.string.deadline_done_badge)
                        } else {
                            item.countdownLabel
                        },
                        style = TabularMicroTextStyle,
                        color = pillText,
                        maxLines = 1,
                        softWrap = false,
                    )
                }

                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.testTag("delete_deadline_${item.id}"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = stringResource(R.string.cd_delete_deadline),
                        tint = TextTertiary,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }

        // Tier 2: Full-width Title paired with completion checkbox
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(end = 8.dp, top = 2.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Checkbox(
                checked = isChecked,
                onCheckedChange = { onToggleComplete() },
                colors = CheckboxDefaults.colors(
                    checkedColor = AccentEmerald,
                    uncheckedColor = TextSecondary,
                    checkmarkColor = ObsidianBackground,
                ),
                modifier = Modifier
                    .semantics { contentDescription = checkDescription }
                    .testTag("complete_deadline_${item.id}"),
            )

            Spacer(modifier = Modifier.width(4.dp))

            Text(
                text = item.title,
                style = MaterialTheme.typography.titleMedium.copy(
                    textDecoration = if (isChecked) {
                        TextDecoration.LineThrough
                    } else {
                        TextDecoration.None
                    },
                ),
                color = if (isChecked) TextTertiary else TextPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
        }

        HorizontalDivider(
            thickness = 1.dp,
            color = BorderHairline.copy(alpha = 0.7f),
            modifier = Modifier.padding(end = 8.dp),
        )

        Spacer(modifier = Modifier.height(8.dp))

        // Tier 3: Footer due timestamp & alert status
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(end = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = item.dueDateTimeLabel,
                style = TabularMicroTextStyle,
                color = TextSecondary,
                maxLines = 1,
            )

            Text(
                text = when {
                    isChecked -> stringResource(R.string.deadline_done_badge)
                    item.urgency == DeadlineUrgency.CRITICAL_WARNING ->
                        stringResource(R.string.deadline_warning_active)
                    else -> stringResource(R.string.deadline_alert_lead, item.alertLeadTimeDays)
                },
                style = TabularMicroTextStyle.copy(fontSize = 10.sp),
                color = when {
                    isChecked -> AccentEmerald
                    item.urgency == DeadlineUrgency.CRITICAL_WARNING -> AccentRose
                    item.urgency == DeadlineUrgency.UPCOMING_SOON -> AccentAmber
                    else -> categoryColor.copy(alpha = 0.85f)
                },
                maxLines = 1,
            )
        }
    }
}
