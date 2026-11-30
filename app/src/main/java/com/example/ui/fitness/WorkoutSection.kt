package com.example.ui.fitness

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.WorkoutSplitEntity
import com.example.ui.theme.AccentAmber
import com.example.ui.theme.AccentAmberMuted
import com.example.ui.theme.AccentEmerald
import com.example.ui.theme.AccentEmeraldMuted
import com.example.ui.theme.AccentIndigo
import com.example.ui.theme.AccentIndigoLight
import com.example.ui.theme.AccentIndigoMuted
import com.example.ui.theme.AccentRose
import com.example.ui.theme.AccentSky
import com.example.ui.theme.AccentSkyMuted
import com.example.ui.theme.BorderHairline
import com.example.ui.theme.BorderStrong
import com.example.ui.theme.ElevatedSurface
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.SubtleSurface
import com.example.ui.theme.TabularMetricTextStyle
import com.example.ui.theme.TabularMicroTextStyle
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary
import com.example.util.WeekdaySchedule
import kotlin.math.roundToInt

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun WorkoutSection(
    splits: List<WorkoutSplitEntity>,
    activeSplitId: Int,
    todayWeekdayIndex: Int,
    scheduledTodaySplitId: Int?,
    isViewingTodaysSplit: Boolean,
    exercises: List<WorkoutExerciseUi>,
    isTabletWidth: Boolean,
    horizontalPad: Dp,
    onSelectSplit: (Int) -> Unit,
    onJumpToTodaysSplit: () -> Unit,
    onOpenScheduleSheet: () -> Unit,
    onOpenAddSplit: () -> Unit,
    onDeleteSplit: (Int) -> Unit,
    onCannotDeleteLastSplit: () -> Unit,
    onOpenAddExercise: () -> Unit,
    onResetSets: () -> Unit,
    onToggleSet: (Int, Int) -> Unit,
    onDeleteExercise: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val columns = if (isTabletWidth) 2 else 1
    var splitToDelete by remember { mutableStateOf<WorkoutSplitEntity?>(null) }
    val haptics = LocalHapticFeedback.current

    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = horizontalPad),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            splits.forEach { split ->
                val selected = split.id == activeSplitId
                val isTodayScheduled = split.id == scheduledTodaySplitId
                val daySummary = WeekdaySchedule.formatAssignedDays(split.assignedDaysMask)
                val interaction = remember { MutableInteractionSource() }

                Column(
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (selected) AccentIndigoMuted else ElevatedSurface)
                        .border(
                            1.dp,
                            when {
                                selected -> AccentIndigo.copy(alpha = 0.75f)
                                isTodayScheduled -> AccentEmerald.copy(alpha = 0.45f)
                                else -> BorderHairline
                            },
                            RoundedCornerShape(10.dp),
                        )
                        .combinedClickable(
                            interactionSource = interaction,
                            indication = ripple(bounded = true, color = AccentIndigo),
                            onClick = { onSelectSplit(split.id) },
                            onLongClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                if (splits.size <= 1) {
                                    onCannotDeleteLastSplit()
                                } else {
                                    splitToDelete = split
                                }
                            },
                        )
                        .padding(horizontal = 14.dp, vertical = 7.dp)
                        .testTag("split_chip_${split.id}"),
                    horizontalAlignment = Alignment.Start,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        if (isTodayScheduled) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(AccentEmerald),
                            )
                        }
                        Text(
                            text = split.name,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (selected) TextPrimary else TextSecondary,
                        )
                    }
                    if (split.assignedDaysMask != 0) {
                        Text(
                            text = daySummary,
                            style = TabularMicroTextStyle.copy(fontSize = 9.sp),
                            color = if (selected) AccentIndigoLight else TextTertiary,
                        )
                    }
                }
            }

            OutlinedButton(
                onClick = onOpenAddSplit,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, BorderStrong),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = ObsidianBackground,
                    contentColor = AccentIndigoLight,
                ),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("add_split_button"),
            ) {
                Text(
                    text = stringResource(R.string.fitness_new_split),
                    style = MaterialTheme.typography.labelMedium,
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = horizontalPad),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.fitness_long_press_hint),
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                color = TextTertiary,
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (scheduledTodaySplitId != null && !isViewingTodaysSplit) {
                    val interaction = remember { MutableInteractionSource() }
                    Row(
                        modifier = Modifier
                            .heightIn(min = 32.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(AccentEmeraldMuted)
                            .border(1.dp, AccentEmerald.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
                            .clickable(
                                interactionSource = interaction,
                                indication = ripple(bounded = true, color = AccentEmerald),
                                onClick = onJumpToTodaysSplit,
                            )
                            .padding(horizontal = 9.dp, vertical = 5.dp)
                            .testTag("jump_today_split_button"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Today,
                            contentDescription = null,
                            tint = AccentEmerald,
                            modifier = Modifier.size(13.dp),
                        )
                        Text(
                            text = stringResource(R.string.fitness_jump_to_today),
                            style = TabularMicroTextStyle.copy(fontSize = 10.sp),
                            color = AccentEmerald,
                        )
                    }
                }

                val schedInteraction = remember { MutableInteractionSource() }
                Row(
                    modifier = Modifier
                        .heightIn(min = 32.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(ElevatedSurface)
                        .border(1.dp, BorderStrong, RoundedCornerShape(8.dp))
                        .clickable(
                            interactionSource = schedInteraction,
                            indication = ripple(bounded = true, color = AccentIndigo),
                            onClick = onOpenScheduleSheet,
                        )
                        .padding(horizontal = 9.dp, vertical = 5.dp)
                        .testTag("open_schedule_button"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CalendarMonth,
                        contentDescription = null,
                        tint = AccentIndigoLight,
                        modifier = Modifier.size(13.dp),
                    )
                    Text(
                        text = stringResource(R.string.fitness_schedule_button),
                        style = TabularMicroTextStyle.copy(fontSize = 10.sp),
                        color = TextPrimary,
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        WeeklyScheduleStrip(
            splits = splits,
            activeSplitId = activeSplitId,
            todayWeekdayIndex = todayWeekdayIndex,
            onOpenSchedule = onOpenScheduleSheet,
            modifier = Modifier.padding(horizontal = horizontalPad),
        )

        Spacer(modifier = Modifier.height(10.dp))

        WorkoutSummaryStrip(
            exercises = exercises,
            modifier = Modifier.padding(horizontal = horizontalPad),
        )

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = horizontalPad),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedButton(
                onClick = onResetSets,
                shape = RoundedCornerShape(9.dp),
                border = BorderStroke(1.dp, BorderHairline),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = ElevatedSurface,
                    contentColor = TextSecondary,
                ),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("reset_sets_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.fitness_reset_sets),
                    style = MaterialTheme.typography.labelMedium,
                )
            }

            Button(
                onClick = onOpenAddExercise,
                shape = RoundedCornerShape(9.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = AccentIndigo,
                    contentColor = TextPrimary,
                ),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("add_exercise_button"),
            ) {
                Text(
                    text = stringResource(R.string.fitness_add_exercise),
                    style = MaterialTheme.typography.labelMedium,
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        LazyVerticalGrid(
            columns = GridCells.Fixed(columns),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = horizontalPad,
                end = horizontalPad,
                bottom = 20.dp,
            ),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (exercises.isEmpty()) {
                item(
                    key = "empty_exercises",
                    span = { GridItemSpan(maxLineSpan) },
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(ElevatedSurface)
                            .border(1.dp, BorderHairline, RoundedCornerShape(14.dp))
                            .padding(horizontal = 20.dp, vertical = 28.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = stringResource(R.string.fitness_empty_exercises),
                            style = MaterialTheme.typography.bodySmall,
                            color = TextTertiary,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            } else {
                items(
                    items = exercises,
                    key = { "exercise_${it.id}" },
                ) { exercise ->
                    ExerciseCard(
                        exercise = exercise,
                        onToggleSet = { setIdx -> onToggleSet(exercise.id, setIdx) },
                        onDelete = { onDeleteExercise(exercise.id) },
                    )
                }
            }
        }
    }

    splitToDelete?.let { pendingSplit ->
        AlertDialog(
            onDismissRequest = { splitToDelete = null },
            containerColor = ElevatedSurface,
            title = {
                Text(
                    text = stringResource(R.string.fitness_delete_split_title, pendingSplit.name),
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary,
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.fitness_delete_split_recycle_note),
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteSplit(pendingSplit.id)
                        splitToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AccentRose,
                        contentColor = TextPrimary,
                    ),
                ) {
                    Text(stringResource(R.string.action_delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { splitToDelete = null }) {
                    Text(stringResource(R.string.action_cancel), color = TextSecondary)
                }
            },
        )
    }
}

@Composable
private fun WeeklyScheduleStrip(
    splits: List<WorkoutSplitEntity>,
    activeSplitId: Int,
    todayWeekdayIndex: Int,
    onOpenSchedule: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interaction = remember { MutableInteractionSource() }
    val stripBrush = remember {
        Brush.linearGradient(colors = listOf(Color(0xFF17171D), ElevatedSurface))
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(stripBrush)
            .border(1.dp, BorderHairline, RoundedCornerShape(10.dp))
            .clickable(
                interactionSource = interaction,
                indication = ripple(bounded = true, color = AccentIndigo),
                onClick = onOpenSchedule,
            )
            .padding(horizontal = 6.dp, vertical = 6.dp)
            .testTag("weekly_schedule_strip"),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        for (dayIdx in 0 until WeekdaySchedule.ALL_DAYS_COUNT) {
            val isToday = dayIdx == todayWeekdayIndex
            val assignedSplit = splits.firstOrNull {
                WeekdaySchedule.isDayAssigned(it.assignedDaysMask, dayIdx)
            }
            val isSelectedSplitDay = assignedSplit != null && assignedSplit.id == activeSplitId
            val cellBg = when {
                isToday && assignedSplit != null -> AccentEmeraldMuted
                isSelectedSplitDay -> AccentIndigoMuted
                else -> ObsidianBackground
            }
            val cellBorder = when {
                isToday -> AccentEmerald.copy(alpha = 0.7f)
                isSelectedSplitDay -> AccentIndigo.copy(alpha = 0.6f)
                else -> BorderHairline
            }
            val splitCode = assignedSplit?.name?.trim()?.take(4)?.uppercase()
                ?: stringResource(R.string.fitness_schedule_rest)

            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(7.dp))
                    .background(cellBg)
                    .border(1.dp, cellBorder, RoundedCornerShape(7.dp))
                    .padding(vertical = 5.dp, horizontal = 2.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = WeekdaySchedule.shortName(dayIdx).uppercase(),
                    style = TabularMicroTextStyle.copy(fontSize = 9.sp),
                    color = if (isToday) AccentEmerald else TextTertiary,
                    maxLines = 1,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = splitCode,
                    style = TabularMicroTextStyle.copy(fontSize = 9.sp),
                    color = when {
                        assignedSplit == null -> TextTertiary
                        isToday -> AccentEmerald
                        isSelectedSplitDay -> AccentIndigoLight
                        else -> TextSecondary
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Clip,
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun WeeklyScheduleSheet(
    splits: List<WorkoutSplitEntity>,
    todayWeekdayIndex: Int,
    onAssignDay: (Int, Int?) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        sheetMaxWidth = 560.dp,
        containerColor = ElevatedSurface,
        contentColor = TextPrimary,
        scrimColor = Color.Black.copy(alpha = 0.72f),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = stringResource(R.string.fitness_dialog_schedule_title),
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary,
            )
            Text(
                text = stringResource(R.string.fitness_dialog_schedule_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
            )

            Spacer(modifier = Modifier.height(2.dp))

            for (dayIdx in 0 until WeekdaySchedule.ALL_DAYS_COUNT) {
                val isToday = dayIdx == todayWeekdayIndex
                val assignedSplit = splits.firstOrNull {
                    WeekdaySchedule.isDayAssigned(it.assignedDaysMask, dayIdx)
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(ObsidianBackground)
                        .border(
                            1.dp,
                            if (isToday) AccentEmerald.copy(alpha = 0.5f) else BorderHairline,
                            RoundedCornerShape(12.dp),
                        )
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = WeekdaySchedule.fullName(dayIdx),
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                            )
                            if (isToday) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(5.dp))
                                        .background(AccentEmeraldMuted)
                                        .border(1.dp, AccentEmerald.copy(alpha = 0.4f), RoundedCornerShape(5.dp))
                                        .padding(horizontal = 6.dp, vertical = 2.dp),
                                ) {
                                    Text(
                                        text = stringResource(R.string.today_scheduled_badge),
                                        style = TabularMicroTextStyle.copy(fontSize = 9.sp),
                                        color = AccentEmerald,
                                    )
                                }
                            }
                        }

                        Text(
                            text = assignedSplit?.name ?: stringResource(R.string.fitness_schedule_rest),
                            style = TabularMicroTextStyle.copy(fontSize = 11.sp),
                            color = if (assignedSplit != null) AccentIndigoLight else TextTertiary,
                        )
                    }

                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        splits.forEach { split ->
                            val isSelected = assignedSplit?.id == split.id
                            val interaction = remember { MutableInteractionSource() }
                            Box(
                                modifier = Modifier
                                    .heightIn(min = 38.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (isSelected) AccentIndigoMuted else ElevatedSurface)
                                    .border(
                                        1.dp,
                                        if (isSelected) AccentIndigo else BorderHairline,
                                        RoundedCornerShape(8.dp),
                                    )
                                    .clickable(
                                        interactionSource = interaction,
                                        indication = ripple(bounded = true, color = AccentIndigo),
                                        onClick = { onAssignDay(dayIdx, split.id) },
                                    )
                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                                    .testTag("schedule_day_${dayIdx}_split_${split.id}"),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = split.name,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (isSelected) TextPrimary else TextSecondary,
                                )
                            }
                        }

                        val isRest = assignedSplit == null
                        val restInteraction = remember { MutableInteractionSource() }
                        Box(
                            modifier = Modifier
                                .heightIn(min = 38.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isRest) AccentEmeraldMuted else ElevatedSurface)
                                .border(
                                    1.dp,
                                    if (isRest) AccentEmerald else BorderHairline,
                                    RoundedCornerShape(8.dp),
                                )
                                .clickable(
                                    interactionSource = restInteraction,
                                    indication = ripple(bounded = true, color = AccentEmerald),
                                    onClick = { onAssignDay(dayIdx, null) },
                                )
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                                .testTag("schedule_day_${dayIdx}_rest"),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = stringResource(R.string.fitness_schedule_rest),
                                style = MaterialTheme.typography.labelMedium,
                                color = if (isRest) AccentEmerald else TextSecondary,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WorkoutSummaryStrip(
    exercises: List<WorkoutExerciseUi>,
    modifier: Modifier = Modifier,
) {
    val totalExercises = exercises.size
    val completedExercises = exercises.count { it.isAllSetsDone }
    val totalSets = exercises.sumOf { it.sets }
    val completedSets = exercises.sumOf { it.completedCount }
    val progress = if (totalSets > 0) (completedSets.toFloat() / totalSets.toFloat()).coerceIn(0f, 1f) else 0f
    val pct = (progress * 100f).roundToInt()
    val animatedProgress by animateFloatAsState(
        targetValue = progress,
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "workout_strip_progress",
    )
    val allDone = totalSets > 0 && completedSets >= totalSets
    val stripBrush = remember {
        Brush.linearGradient(colors = listOf(Color(0xFF17171D), ElevatedSurface))
    }
    val barBrush = if (allDone) {
        Brush.horizontalGradient(listOf(AccentEmerald, AccentSky))
    } else {
        Brush.horizontalGradient(listOf(AccentIndigo, AccentSky))
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(stripBrush)
            .border(
                1.dp,
                if (allDone) AccentEmerald.copy(alpha = 0.45f) else BorderHairline,
                RoundedCornerShape(10.dp),
            )
            .padding(horizontal = 12.dp, vertical = 9.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            WorkoutStatCell(
                label = stringResource(R.string.workout_stat_exercises),
                value = "$completedExercises/$totalExercises",
                color = if (totalExercises > 0 && completedExercises == totalExercises) AccentEmerald else AccentSky,
            )
            WorkoutStatCell(
                label = stringResource(R.string.workout_stat_sets),
                value = "$completedSets/$totalSets",
                color = if (allDone) AccentEmerald else TextPrimary,
            )
            WorkoutStatCell(
                label = stringResource(R.string.workout_stat_completion),
                value = "$pct%",
                color = if (allDone) AccentEmerald else AccentIndigoLight,
            )
        }
        Spacer(modifier = Modifier.height(7.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(3.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(BorderHairline),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction = animatedProgress)
                    .fillMaxHeight()
                    .background(barBrush),
            )
        }
    }
}

@Composable
private fun WorkoutStatCell(
    label: String,
    value: String,
    color: Color,
) {
    Column(horizontalAlignment = Alignment.Start) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
            color = TextTertiary,
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            style = TabularMetricTextStyle.copy(fontSize = 13.sp),
            color = color,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ExerciseCard(
    exercise: WorkoutExerciseUi,
    onToggleSet: (Int) -> Unit,
    onDelete: () -> Unit,
) {
    val cardShape = RoundedCornerShape(14.dp)
    val borderColor by animateColorAsState(
        targetValue = if (exercise.isAllSetsDone) AccentEmerald.copy(alpha = 0.6f) else BorderHairline,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "exercise_border",
    )
    val auraColor = if (exercise.isAllSetsDone) AccentEmeraldMuted else AccentSkyMuted.copy(alpha = 0.08f)
    val metallicBrush = remember {
        Brush.linearGradient(
            colors = listOf(Color(0xFF17171D), ElevatedSurface, Color(0xFF101014)),
        )
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(metallicBrush)
            .drawBehind {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(auraColor, auraColor.copy(alpha = 0f)),
                        center = Offset(size.width * 0.85f, 24.dp.toPx()),
                        radius = 120.dp.toPx(),
                    ),
                )
            }
            .border(1.dp, borderColor, cardShape)
            .padding(start = 14.dp, end = 6.dp, top = 12.dp, bottom = 14.dp)
            .testTag("exercise_card_${exercise.id}"),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = exercise.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    maxLines = 1,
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
                            .background(AccentSkyMuted)
                            .border(1.dp, AccentSky.copy(alpha = 0.35f), RoundedCornerShape(6.dp))
                            .padding(horizontal = 8.dp, vertical = 3.dp),
                    ) {
                        Text(
                            text = "${exercise.sets} × ${exercise.reps}",
                            style = TabularMicroTextStyle,
                            color = AccentSky,
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(AccentAmberMuted)
                            .border(1.dp, AccentAmber.copy(alpha = 0.35f), RoundedCornerShape(6.dp))
                            .padding(horizontal = 8.dp, vertical = 3.dp),
                    ) {
                        Text(
                            text = exercise.targetWeight,
                            style = TabularMicroTextStyle,
                            color = AccentAmber,
                        )
                    }
                }
            }

            IconButton(
                onClick = onDelete,
                modifier = Modifier.testTag("delete_exercise_${exercise.id}"),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Close,
                    contentDescription = stringResource(R.string.cd_delete_exercise),
                    tint = TextTertiary,
                    modifier = Modifier.size(16.dp),
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        FlowRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(end = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            exercise.completedSets.forEachIndexed { index, isDone ->
                val bgColor by animateColorAsState(
                    targetValue = if (isDone) AccentEmeraldMuted else ObsidianBackground,
                    label = "set_pill_bg",
                )
                val pillBorder by animateColorAsState(
                    targetValue = if (isDone) AccentEmerald else BorderStrong,
                    label = "set_pill_border",
                )
                val textColor by animateColorAsState(
                    targetValue = if (isDone) AccentEmerald else TextSecondary,
                    label = "set_pill_text",
                )
                val interaction = remember { MutableInteractionSource() }

                Row(
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(bgColor)
                        .border(1.dp, pillBorder, RoundedCornerShape(8.dp))
                        .clickable(
                            interactionSource = interaction,
                            indication = ripple(bounded = true, color = AccentEmerald),
                            onClick = { onToggleSet(index) },
                        )
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                        .testTag("set_toggle_${exercise.id}_$index"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    if (isDone) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            tint = AccentEmerald,
                            modifier = Modifier.size(14.dp),
                        )
                    }
                    Text(
                        text = "S${index + 1}",
                        style = TabularMicroTextStyle.copy(fontSize = 12.sp),
                        color = textColor,
                    )
                }
            }
        }
    }
}

@Composable
fun AddSplitDialog(
    nameDraft: String,
    selectedDaysMask: Int,
    onNameChange: (String) -> Unit,
    onToggleDay: (Int) -> Unit,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ElevatedSurface,
        title = {
            Text(
                text = stringResource(R.string.fitness_dialog_new_split),
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = nameDraft,
                    onValueChange = onNameChange,
                    placeholder = { Text(stringResource(R.string.fitness_placeholder_split), color = TextTertiary) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = AccentIndigo,
                        unfocusedBorderColor = BorderStrong,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        cursorColor = AccentIndigo,
                        focusedContainerColor = ObsidianBackground,
                        unfocusedContainerColor = ObsidianBackground,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )

                Text(
                    text = stringResource(R.string.fitness_assign_days_label),
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    for (dayIdx in 0 until WeekdaySchedule.ALL_DAYS_COUNT) {
                        val isSelected = WeekdaySchedule.isDayAssigned(selectedDaysMask, dayIdx)
                        val interaction = remember { MutableInteractionSource() }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 40.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isSelected) AccentIndigoMuted else ObsidianBackground)
                                .border(
                                    1.dp,
                                    if (isSelected) AccentIndigo else BorderHairline,
                                    RoundedCornerShape(8.dp),
                                )
                                .clickable(
                                    interactionSource = interaction,
                                    indication = ripple(bounded = true, color = AccentIndigo),
                                    onClick = { onToggleDay(dayIdx) },
                                )
                                .testTag("new_split_day_$dayIdx"),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = WeekdaySchedule.singleCharLabel(dayIdx),
                                style = TabularMicroTextStyle.copy(fontSize = 11.sp),
                                color = if (isSelected) AccentIndigoLight else TextSecondary,
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                enabled = nameDraft.trim().isNotEmpty(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = AccentIndigo,
                    contentColor = TextPrimary,
                ),
            ) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel), color = TextSecondary)
            }
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddExerciseSheet(
    modalState: AddExerciseModalState,
    onNameChange: (String) -> Unit,
    onSetsChange: (String) -> Unit,
    onRepsChange: (String) -> Unit,
    onWeightChange: (String) -> Unit,
    onDismiss: () -> Unit,
    onSubmit: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val setsInt = modalState.sets.toIntOrNull() ?: 0
    val repsInt = modalState.reps.toIntOrNull() ?: 0
    val isValid = modalState.name.trim().isNotEmpty() && setsInt > 0 && repsInt > 0

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        sheetMaxWidth = 560.dp,
        containerColor = ElevatedSurface,
        contentColor = TextPrimary,
        scrimColor = Color.Black.copy(alpha = 0.72f),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
        ) {
            Text(
                text = stringResource(R.string.fitness_dialog_new_exercise),
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary,
            )
            Spacer(modifier = Modifier.height(16.dp))

            OutlinedTextField(
                value = modalState.name,
                onValueChange = onNameChange,
                label = { Text(stringResource(R.string.fitness_field_exercise_name)) },
                placeholder = { Text(stringResource(R.string.fitness_placeholder_exercise), color = TextTertiary) },
                singleLine = true,
                colors = modalFieldColors(),
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = modalState.sets,
                    onValueChange = onSetsChange,
                    label = { Text(stringResource(R.string.fitness_field_sets)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = modalFieldColors(),
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = modalState.reps,
                    onValueChange = onRepsChange,
                    label = { Text(stringResource(R.string.fitness_field_reps)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = modalFieldColors(),
                    modifier = Modifier.weight(1f),
                )
            }
            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = modalState.targetWeight,
                onValueChange = onWeightChange,
                label = { Text(stringResource(R.string.fitness_field_target_weight)) },
                placeholder = { Text(stringResource(R.string.fitness_placeholder_weight), color = TextTertiary) },
                singleLine = true,
                colors = modalFieldColors(),
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(modifier = Modifier.height(20.dp))

            Button(
                onClick = onSubmit,
                enabled = isValid,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = AccentIndigo,
                    contentColor = TextPrimary,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp),
            ) {
                Text(stringResource(R.string.action_save_entry))
            }
        }
    }
}

@Composable
private fun modalFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = AccentIndigo,
    unfocusedBorderColor = BorderStrong,
    focusedTextColor = TextPrimary,
    unfocusedTextColor = TextPrimary,
    cursorColor = AccentIndigo,
    focusedLabelColor = AccentIndigo,
    unfocusedLabelColor = TextSecondary,
    focusedContainerColor = ObsidianBackground,
    unfocusedContainerColor = ObsidianBackground,
)
