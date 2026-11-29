package com.example.ui.fitness

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.AccentAmber
import com.example.ui.theme.AccentEmerald
import com.example.ui.theme.AccentEmeraldMuted
import com.example.ui.theme.AccentIndigo
import com.example.ui.theme.AccentIndigoLight
import com.example.ui.theme.AccentIndigoMuted
import com.example.ui.theme.AccentRose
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

@Composable
fun RecoverySection(
    draftHours: Float,
    todayLogged: Boolean,
    last7Days: List<SleepDayBarUi>,
    averageLabel: String,
    isTabletWidth: Boolean,
    horizontalPad: Dp,
    onStepHours: (Float) -> Unit,
    onSaveSleep: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = horizontalPad)
            .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        if (isTabletWidth) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.Top,
            ) {
                SleepInputCard(
                    draftHours = draftHours,
                    todayLogged = todayLogged,
                    onStepHours = onStepHours,
                    onSaveSleep = onSaveSleep,
                    modifier = Modifier.weight(0.85f),
                )
                SleepConsistencyChartCard(
                    last7Days = last7Days,
                    averageLabel = averageLabel,
                    modifier = Modifier.weight(1.35f),
                )
            }
        } else {
            SleepInputCard(
                draftHours = draftHours,
                todayLogged = todayLogged,
                onStepHours = onStepHours,
                onSaveSleep = onSaveSleep,
            )
            SleepConsistencyChartCard(
                last7Days = last7Days,
                averageLabel = averageLabel,
            )
        }
    }
}

@Composable
private fun SleepInputCard(
    draftHours: Float,
    todayLogged: Boolean,
    onStepHours: (Float) -> Unit,
    onSaveSleep: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cardShape = RoundedCornerShape(14.dp)
    val valueColor = when {
        draftHours >= 8.0f -> AccentEmerald
        draftHours >= 6.5f -> AccentAmber
        else -> AccentRose
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(ElevatedSurface)
            .border(1.dp, BorderHairline, cardShape)
            .padding(16.dp)
            .testTag("sleep_input_card"),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.recovery_today_title),
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary,
            )
            if (todayLogged) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(AccentEmeraldMuted)
                        .border(1.dp, AccentEmerald.copy(alpha = 0.4f), RoundedCornerShape(6.dp))
                        .padding(horizontal = 7.dp, vertical = 2.dp),
                ) {
                    Text(
                        text = stringResource(R.string.recovery_logged_badge),
                        style = TabularMicroTextStyle.copy(fontSize = 10.sp),
                        color = AccentEmerald,
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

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
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("sleep_minus_button"),
            ) {
                Text("-0.5h", style = TabularMetricTextStyle)
            }

            Text(
                text = String.format(Locale.US, "%.1fh", draftHours),
                style = TabularMetricTextStyle.copy(fontSize = 32.sp, lineHeight = 38.sp),
                color = valueColor,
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
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("sleep_plus_button"),
            ) {
                Text("+0.5h", style = TabularMetricTextStyle)
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Button(
            onClick = onSaveSleep,
            shape = RoundedCornerShape(10.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = AccentIndigo,
                contentColor = TextPrimary,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("save_sleep_button"),
        ) {
            Text(
                text = stringResource(R.string.recovery_log_button),
                style = MaterialTheme.typography.labelMedium,
            )
        }
    }
}

@Composable
private fun SleepConsistencyChartCard(
    last7Days: List<SleepDayBarUi>,
    averageLabel: String,
    modifier: Modifier = Modifier,
) {
    val cardShape = RoundedCornerShape(14.dp)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(ElevatedSurface)
            .border(1.dp, BorderHairline, cardShape)
            .padding(16.dp)
            .testTag("sleep_chart_card"),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.recovery_chart_title),
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary,
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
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
                        text = stringResource(R.string.recovery_target_label),
                        style = TabularMicroTextStyle.copy(fontSize = 10.sp),
                        color = AccentIndigoLight,
                    )
                }
                Text(
                    text = stringResource(R.string.recovery_avg_label, averageLabel),
                    style = TabularMicroTextStyle.copy(fontSize = 11.sp),
                    color = TextPrimary,
                )
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(148.dp),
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
                    color = AccentIndigo.copy(alpha = 0.7f),
                    start = Offset(0f, targetY),
                    end = Offset(size.width, targetY),
                    strokeWidth = 1.5.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f),
                )

                last7Days.forEachIndexed { index, bar ->
                    val clampedHours = bar.hours.coerceIn(0f, maxScaleHours)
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

                    if (bar.hours > 0f) {
                        val barColor = when {
                            bar.hours >= 8.0f -> AccentEmerald
                            bar.hours >= 6.5f -> AccentAmber
                            else -> AccentRose
                        }
                        drawRoundRect(
                            color = barColor,
                            topLeft = Offset(left, chartHeight - barHeight),
                            size = Size(barWidth, barHeight),
                            cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceAround,
        ) {
            last7Days.forEach { day ->
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.weight(1f),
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
                        color = if (day.isToday) AccentIndigoLight else TextSecondary,
                    )
                }
            }
        }
    }
}
