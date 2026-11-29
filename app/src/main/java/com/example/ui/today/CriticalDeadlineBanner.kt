package com.example.ui.today

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.DeadlineCategory
import com.example.ui.theme.AccentAmber
import com.example.ui.theme.AccentAmberMuted
import com.example.ui.theme.AccentRose
import com.example.ui.theme.AccentRoseMuted
import com.example.ui.theme.BorderHairline
import com.example.ui.theme.ElevatedSurface
import com.example.ui.theme.TabularMicroTextStyle
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun CriticalDeadlineBanner(
    alerts: List<CriticalDeadlineAlertUi>,
    isCollapsed: Boolean,
    onToggleCollapse: () -> Unit,
    onOpenAcademics: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (alerts.isEmpty()) return

    val primaryAlert = alerts.first()
    val shape = RoundedCornerShape(12.dp)
    val glowBorderBrush = remember {
        Brush.linearGradient(
            colors = listOf(
                AccentRose.copy(alpha = 0.65f),
                AccentAmber.copy(alpha = 0.45f),
            ),
        )
    }
    val interactionSource = remember { MutableInteractionSource() }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(ElevatedSurface)
            .drawBehind {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            AccentRoseMuted,
                            AccentRose.copy(alpha = 0f),
                        ),
                        center = Offset(36.dp.toPx(), 24.dp.toPx()),
                        radius = 120.dp.toPx(),
                    ),
                )
            }
            .border(width = 1.dp, brush = glowBorderBrush, shape = shape)
            .testTag("critical_deadline_banner"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clickable(
                    interactionSource = interactionSource,
                    indication = ripple(bounded = true, color = AccentRose),
                    onClick = onToggleCollapse,
                )
                .padding(horizontal = 14.dp, vertical = 10.dp)
                .testTag("deadline_banner_toggle"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f),
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(AccentRose),
                )
                Text(
                    text = if (alerts.size > 1) {
                        stringResource(R.string.section_critical_deadlines_count, alerts.size)
                    } else {
                        stringResource(R.string.section_critical_deadline)
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = AccentRose,
                )
                if (isCollapsed) {
                    Text(
                        text = "· ${primaryAlert.title}",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (primaryAlert.isOverdue) AccentRoseMuted else AccentAmberMuted)
                        .border(
                            1.dp,
                            (if (primaryAlert.isOverdue) AccentRose else AccentAmber).copy(alpha = 0.4f),
                            RoundedCornerShape(6.dp),
                        )
                        .padding(horizontal = 7.dp, vertical = 2.dp),
                ) {
                    Text(
                        text = primaryAlert.countdownLabel,
                        style = TabularMicroTextStyle,
                        color = if (primaryAlert.isOverdue) AccentRose else AccentAmber,
                    )
                }
                Icon(
                    imageVector = if (isCollapsed) Icons.Rounded.ExpandMore else Icons.Rounded.ExpandLess,
                    contentDescription = stringResource(
                        if (isCollapsed) R.string.cd_expand_deadline else R.string.cd_collapse_deadline,
                    ),
                    tint = TextSecondary,
                    modifier = Modifier.size(20.dp),
                )
            }
        }

        AnimatedVisibility(
            visible = !isCollapsed,
            enter = expandVertically(animationSpec = spring(stiffness = Spring.StiffnessMediumLow)) + fadeIn(),
            exit = shrinkVertically(animationSpec = spring(stiffness = Spring.StiffnessMediumLow)) + fadeOut(),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                alerts.forEach { alert ->
                    HorizontalDivider(thickness = 1.dp, color = BorderHairline)
                    AlertBannerRow(
                        alert = alert,
                        onClick = onOpenAcademics,
                    )
                }
            }
        }
    }
}

@Composable
private fun AlertBannerRow(
    alert: CriticalDeadlineAlertUi,
    onClick: () -> Unit,
) {
    val categoryLabel = when (alert.category) {
        DeadlineCategory.EXAM -> stringResource(R.string.category_exam)
        DeadlineCategory.ASSIGNMENT -> stringResource(R.string.category_assignment)
        DeadlineCategory.CERTIFIED_COURSE -> stringResource(R.string.category_certified_course)
    }
    val subLabel = buildString {
        if (alert.courseCode.isNotBlank()) {
            append(alert.courseCode)
            append(" · ")
        }
        append(categoryLabel)
    }

    val rowInteraction = remember { MutableInteractionSource() }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clickable(
                interactionSource = rowInteraction,
                indication = ripple(bounded = true, color = AccentRose),
                onClick = onClick,
            )
            .padding(horizontal = 14.dp, vertical = 11.dp)
            .testTag("critical_alert_row_${alert.id}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(
            imageVector = Icons.Rounded.WarningAmber,
            contentDescription = null,
            tint = if (alert.isOverdue) AccentRose else AccentAmber,
            modifier = Modifier.size(18.dp),
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = alert.title,
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subLabel,
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
            )
        }
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(6.dp))
                .background(AccentRoseMuted)
                .border(1.dp, AccentRose.copy(alpha = 0.35f), RoundedCornerShape(6.dp))
                .padding(horizontal = 7.dp, vertical = 3.dp),
        ) {
            Text(
                text = alert.countdownLabel,
                style = TabularMicroTextStyle,
                color = AccentRose,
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
