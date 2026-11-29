package com.example.ui.academics

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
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
import com.example.util.DeadlineUrgency

@Composable
fun StrictDeadlineCard(
    item: StrictDeadlineUi,
    onToggleComplete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isChecked = item.isCompleted
    val cardShape = RoundedCornerShape(14.dp)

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

    val stripeColor = when {
        isChecked -> AccentEmerald
        item.urgency == DeadlineUrgency.CRITICAL_WARNING -> AccentRose
        item.urgency == DeadlineUrgency.UPCOMING_SOON -> AccentAmber
        else -> categoryColor
    }
    val borderColor = when {
        isChecked -> AccentEmerald.copy(alpha = 0.45f)
        item.urgency == DeadlineUrgency.CRITICAL_WARNING -> AccentRose.copy(alpha = 0.65f)
        item.urgency == DeadlineUrgency.UPCOMING_SOON -> AccentAmber.copy(alpha = 0.55f)
        else -> BorderHairline
    }
    val auraColor = when {
        isChecked -> AccentEmeraldMuted.copy(alpha = 0.4f)
        item.urgency == DeadlineUrgency.CRITICAL_WARNING -> AccentRoseMuted
        item.urgency == DeadlineUrgency.UPCOMING_SOON -> AccentAmberMuted
        else -> AccentIndigoMuted.copy(alpha = 0.10f)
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

    val checkboxFill by animateColorAsState(
        targetValue = if (isChecked) AccentEmerald else ObsidianBackground,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "deadline_checkbox_fill",
    )
    val checkboxBorder by animateColorAsState(
        targetValue = if (isChecked) AccentEmerald else stripeColor.copy(alpha = 0.8f),
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "deadline_checkbox_border",
    )
    val checkDescription = stringResource(R.string.cd_complete_deadline)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .clip(cardShape)
            .background(ElevatedSurface)
            .drawBehind {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(auraColor, auraColor.copy(alpha = 0f)),
                        center = Offset(size.width * 0.85f, 22.dp.toPx()),
                        radius = 140.dp.toPx(),
                    ),
                )
            }
            .border(1.dp, borderColor, cardShape)
            .testTag("deadline_card_${item.id}"),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .width(3.dp)
                .fillMaxHeight()
                .background(stripeColor),
        )

        Row(
            modifier = Modifier
                .weight(1f)
                .padding(start = 6.dp, end = 14.dp, top = 10.dp, bottom = 12.dp),
            verticalAlignment = Alignment.Top,
        ) {
            val checkInteraction = remember { MutableInteractionSource() }
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(10.dp))
                    .semantics { contentDescription = checkDescription }
                    .clickable(
                        interactionSource = checkInteraction,
                        indication = ripple(bounded = true, color = AccentEmerald),
                        role = Role.Checkbox,
                        onClick = onToggleComplete,
                    )
                    .testTag("complete_deadline_${item.id}"),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(checkboxFill)
                        .border(1.5.dp, checkboxBorder, RoundedCornerShape(6.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    if (isChecked) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            tint = ObsidianBackground,
                            modifier = Modifier.size(14.dp),
                        )
                    }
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
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(categoryBg)
                                    .border(1.dp, categoryColor.copy(alpha = 0.35f), RoundedCornerShape(6.dp))
                                    .padding(horizontal = 7.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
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
                                )
                            }

                            if (item.courseCode.isNotBlank()) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(AccentIndigoMuted)
                                        .border(1.dp, AccentIndigo.copy(alpha = 0.3f), RoundedCornerShape(6.dp))
                                        .padding(horizontal = 7.dp, vertical = 2.dp),
                                ) {
                                    Text(
                                        text = item.courseCode,
                                        style = TabularMicroTextStyle.copy(fontSize = 10.sp),
                                        color = AccentIndigoLight,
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
                            text = if (isChecked) {
                                stringResource(R.string.deadline_done_badge)
                            } else {
                                item.countdownLabel
                            },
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
                    )
                }
            }
        }
    }
}
