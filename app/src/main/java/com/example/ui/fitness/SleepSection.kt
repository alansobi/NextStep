package com.example.ui.fitness

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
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
import com.example.ui.theme.AccentRose
import com.example.ui.theme.AccentRoseMuted
import com.example.ui.theme.BorderHairline
import com.example.ui.theme.BorderStrong
import com.example.ui.theme.ElevatedSurface
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.TabularMetricTextStyle
import com.example.ui.theme.TabularMicroTextStyle
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary
import java.util.Locale
import kotlin.math.abs

@Composable
fun SleepSection(
    draftHours: Float,
    selectedDateLabel: String?,
    selectedDayLogged: Boolean,
    last7Days: List<SleepDayBarUi>,
    averageLabel: String,
    isTabletWidth: Boolean,
    horizontalPad: Dp,
    onSelectSleepDate: (String) -> Unit,
    onStepHours: (Float) -> Unit,
    onSelectPresetHours: (Float) -> Unit,
    onSaveSleep: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = horizontalPad)
            .padding(bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (isTabletWidth) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.Top,
            ) {
                SleepInputCard(
                    draftHours = draftHours,
                    selectedDateLabel = selectedDateLabel,
                    selectedDayLogged = selectedDayLogged,
                    onStepHours = onStepHours,
                    onSelectPresetHours = onSelectPresetHours,
                    onSaveSleep = onSaveSleep,
                    modifier = Modifier.weight(0.85f),
                )
                SleepConsistencyChartCard(
                    last7Days = last7Days,
                    averageLabel = averageLabel,
                    onSelectSleepDate = onSelectSleepDate,
                    modifier = Modifier.weight(1.35f),
                )
            }
        } else {
            SleepInputCard(
                draftHours = draftHours,
                selectedDateLabel = selectedDateLabel,
                selectedDayLogged = selectedDayLogged,
                onStepHours = onStepHours,
                onSelectPresetHours = onSelectPresetHours,
                onSaveSleep = onSaveSleep,
            )
            SleepConsistencyChartCard(
                last7Days = last7Days,
                averageLabel = averageLabel,
                onSelectSleepDate = onSelectSleepDate,
            )
        }
    }
}

@Composable
private fun SleepInputCard(
    draftHours: Float,
    selectedDateLabel: String?,
    selectedDayLogged: Boolean,
    onStepHours: (Float) -> Unit,
    onSelectPresetHours: (Float) -> Unit,
    onSaveSleep: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cardShape = RoundedCornerShape(14.dp)
    val valueColor = when {
        draftHours >= 8.0f -> AccentEmerald
        draftHours >= 6.5f -> AccentAmber
        else -> AccentRose
    }
    val valueAura = when {
        draftHours >= 8.0f -> AccentEmeraldMuted
        draftHours >= 6.5f -> AccentAmberMuted
        else -> AccentRoseMuted
    }
    val statusLabel = when {
        draftHours >= 8.0f -> stringResource(R.string.sleep_status_optimal)
        draftHours >= 6.5f -> stringResource(R.string.sleep_status_moderate)
        else -> stringResource(R.string.sleep_status_low)
    }
    val animatedValueColor by animateColorAsState(
        targetValue = valueColor,
        animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
        label = "sleep_value_color",
    )
    val animatedAuraColor by animateColorAsState(
        targetValue = valueAura,
        animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
        label = "sleep_aura_color",
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(ElevatedSurface)
            .border(1.dp, BorderHairline, cardShape)
            .padding(horizontal = 14.dp, vertical = 12.dp)
            .testTag("sleep_input_card"),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = if (selectedDateLabel == null) {
                    stringResource(R.string.sleep_today_title)
                } else {
                    stringResource(R.string.sleep_selected_day_title, selectedDateLabel)
                },
                style = MaterialTheme.typography.labelSmall,
                color = if (selectedDateLabel == null) TextSecondary else AccentIndigoLight,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(animatedAuraColor)
                        .border(1.dp, animatedValueColor.copy(alpha = 0.35f), RoundedCornerShape(6.dp))
                        .padding(horizontal = 7.dp, vertical = 2.dp),
                ) {
                    Text(
                        text = statusLabel,
                        style = TabularMicroTextStyle.copy(fontSize = 10.sp),
                        color = animatedValueColor,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
                if (selectedDayLogged) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(AccentEmeraldMuted)
                            .border(1.dp, AccentEmerald.copy(alpha = 0.4f), RoundedCornerShape(6.dp))
                            .padding(horizontal = 7.dp, vertical = 2.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.sleep_logged_badge),
                            style = TabularMicroTextStyle.copy(fontSize = 10.sp),
                            color = AccentEmerald,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedButton(
                onClick = { onStepHours(-0.5f) },
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, BorderStrong),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = ObsidianBackground,
                    contentColor = TextPrimary,
                ),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("sleep_minus_button"),
            ) {
                Text("-0.5h", style = TabularMetricTextStyle)
            }

            Text(
                text = String.format(Locale.US, "%.1fh", draftHours),
                style = TabularMetricTextStyle.copy(fontSize = 30.sp, lineHeight = 36.sp),
                color = animatedValueColor,
                modifier = Modifier.testTag("sleep_draft_value"),
            )

            OutlinedButton(
                onClick = { onStepHours(0.5f) },
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, BorderStrong),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = ObsidianBackground,
                    contentColor = TextPrimary,
                ),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("sleep_plus_button"),
            ) {
                Text("+0.5h", style = TabularMetricTextStyle)
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        val presets = listOf(6.5f, 7.5f, 8.0f, 8.5f)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            presets.forEach { preset ->
                val isSelected = abs(draftHours - preset) < 0.05f
                val chipBg by animateColorAsState(
                    targetValue = if (isSelected) AccentIndigoMuted else ObsidianBackground,
                    animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
                    label = "preset_bg",
                )
                val chipBorder by animateColorAsState(
                    targetValue = if (isSelected) AccentIndigo.copy(alpha = 0.6f) else BorderHairline,
                    animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
                    label = "preset_border",
                )
                val interaction = remember { MutableInteractionSource() }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 36.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(chipBg)
                        .border(1.dp, chipBorder, RoundedCornerShape(8.dp))
                        .clickable(
                            interactionSource = interaction,
                            indication = ripple(bounded = true, color = AccentIndigo),
                            onClick = { onSelectPresetHours(preset) },
                        )
                        .padding(vertical = 7.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = String.format(Locale.US, "%.1fh", preset),
                        style = TabularMicroTextStyle.copy(fontSize = 11.sp),
                        color = if (isSelected) AccentIndigoLight else TextSecondary,
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        OutlinedButton(
            onClick = onSaveSleep,
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, AccentIndigo),
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = AccentIndigoMuted,
                contentColor = TextPrimary,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("save_sleep_button"),
        ) {
            Icon(
                imageVector = Icons.Outlined.Bedtime,
                contentDescription = null,
                tint = AccentIndigoLight,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = stringResource(
                    if (selectedDayLogged) R.string.sleep_update_button else R.string.sleep_log_button,
                ),
                style = MaterialTheme.typography.labelMedium,
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SleepConsistencyChartCard(
    last7Days: List<SleepDayBarUi>,
    averageLabel: String,
    onSelectSleepDate: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    val cardShape = RoundedCornerShape(14.dp)

    val animatedBarHours = last7Days.map { day ->
        animateFloatAsState(
            targetValue = day.hours,
            animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing),
            label = "sleep_bar_${day.dayLabel}",
        ).value
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(ElevatedSurface)
            .border(1.dp, BorderHairline, cardShape)
            .padding(14.dp)
            .testTag("sleep_chart_card"),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.sleep_chart_title),
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.sleep_avg_label, averageLabel),
                style = TabularMicroTextStyle.copy(fontSize = 11.sp),
                color = TextPrimary,
                maxLines = 1,
                softWrap = false,
            )
        }

        Spacer(modifier = Modifier.height(6.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(AccentIndigoMuted)
                    .border(1.dp, AccentIndigo.copy(alpha = 0.35f), RoundedCornerShape(6.dp))
                    .padding(horizontal = 7.dp, vertical = 2.dp),
            ) {
                Text(
                    text = stringResource(R.string.sleep_target_label),
                    style = TabularMicroTextStyle.copy(fontSize = 10.sp),
                    color = AccentIndigoLight,
                    maxLines = 1,
                    softWrap = false,
                )
            }
            Text(
                text = stringResource(R.string.sleep_chart_tap_hint),
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = TextTertiary,
                maxLines = 1,
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(132.dp),
        ) {
            val maxScaleHours = 10f
            val targetHours = 8f

            Canvas(modifier = Modifier.fillMaxSize()) {
                val count = last7Days.size.coerceAtLeast(1)
                val slotWidth = size.width / count.toFloat()
                val barWidth = (slotWidth * 0.44f).coerceAtMost(32.dp.toPx())
                val chartHeight = size.height

                // Dashed 8h target line
                val targetY = chartHeight * (1f - (targetHours / maxScaleHours))
                drawLine(
                    color = AccentIndigoLight.copy(alpha = 0.65f),
                    start = Offset(0f, targetY),
                    end = Offset(size.width, targetY),
                    strokeWidth = 1.5.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f),
                )

                last7Days.forEachIndexed { index, bar ->
                    val hoursValue = animatedBarHours.getOrElse(index) { bar.hours }
                    val clampedHours = hoursValue.coerceIn(0f, maxScaleHours)
                    val barHeight = (clampedHours / maxScaleHours) * chartHeight
                    val centerX = slotWidth * index + slotWidth / 2f
                    val left = centerX - barWidth / 2f

                    // Subtle background slot track
                    drawRoundRect(
                        color = ObsidianBackground,
                        topLeft = Offset(left, 0f),
                        size = Size(barWidth, chartHeight),
                        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
                    )

                    if (hoursValue > 0.01f) {
                        val barColor = when {
                            bar.hours >= 8.0f -> AccentEmerald
                            bar.hours >= 6.5f -> AccentAmber
                            else -> AccentRose
                        }
                        val barTop = chartHeight - barHeight
                        drawRoundRect(
                            brush = Brush.verticalGradient(
                                colors = listOf(barColor, barColor.copy(alpha = 0.42f)),
                                startY = barTop,
                                endY = chartHeight,
                            ),
                            topLeft = Offset(left, barTop),
                            size = Size(barWidth, barHeight),
                            cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
                        )
                    }

                    if (bar.isSelected) {
                        drawRoundRect(
                            color = AccentIndigoLight,
                            topLeft = Offset(left, 0f),
                            size = Size(barWidth, chartHeight),
                            cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
                            style = Stroke(width = 1.5.dp.toPx()),
                        )
                    }
                }
            }

            Row(modifier = Modifier.fillMaxSize()) {
                last7Days.forEach { day ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .combinedClickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = ripple(bounded = true, color = AccentIndigo),
                                onClick = { onSelectSleepDate(day.dateKey) },
                                onLongClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onSelectSleepDate(day.dateKey)
                                },
                            )
                            .testTag("sleep_bar_${day.dateKey}"),
                    )
                }
            }

            Text(
                text = stringResource(R.string.sleep_target_short),
                style = TabularMicroTextStyle.copy(fontSize = 9.sp),
                color = AccentIndigoLight,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 8.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(ElevatedSurface.copy(alpha = 0.9f))
                    .padding(horizontal = 4.dp, vertical = 1.dp),
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceAround,
        ) {
            last7Days.forEach { day ->
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .then(
                            if (day.isSelected) {
                                Modifier
                                    .background(AccentIndigoMuted)
                                    .border(1.dp, AccentIndigo.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                            } else {
                                Modifier
                            },
                        )
                        .combinedClickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = ripple(bounded = true, color = AccentIndigo),
                            onClick = { onSelectSleepDate(day.dateKey) },
                            onLongClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                onSelectSleepDate(day.dateKey)
                            },
                        )
                        .padding(vertical = 4.dp)
                        .testTag("sleep_day_${day.dateKey}"),
                ) {
                    Text(
                        text = if (day.hours > 0f) String.format(Locale.US, "%.1f", day.hours) else "—",
                        style = TabularMicroTextStyle.copy(fontSize = 10.sp),
                        color = if (day.hours > 0f) TextPrimary else TextTertiary,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = day.dayLabel,
                        style = TabularMicroTextStyle.copy(fontSize = 10.sp),
                        color = when {
                            day.isSelected -> TextPrimary
                            day.isToday -> AccentIndigoLight
                            else -> TextSecondary
                        },
                    )
                    if (day.isToday || day.isSelected) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Box(
                            modifier = Modifier
                                .width(14.dp)
                                .height(2.dp)
                                .clip(RoundedCornerShape(1.dp))
                                .background(if (day.isSelected) AccentIndigoLight else AccentIndigo.copy(alpha = 0.55f)),
                        )
                    }
                }
            }
        }
    }
}
