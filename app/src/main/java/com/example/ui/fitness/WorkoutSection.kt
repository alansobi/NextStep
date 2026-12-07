package com.example.ui.fitness

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
    scheduledTodaySplitId: Int?,
    exercises: List<WorkoutExerciseUi>,
    isTabletWidth: Boolean,
    horizontalPad: Dp,
    onSelectSplit: (Int) -> Unit,
    onEditSplit: (WorkoutSplitEntity) -> Unit,
    onOpenAddSplit: () -> Unit,
    onOpenAddExercise: () -> Unit,
    onEditExercise: (WorkoutExerciseUi) -> Unit,
    onResetSets: () -> Unit,
    onToggleSet: (Int, Int) -> Unit,
    onDeleteExercise: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val columns = if (isTabletWidth) 2 else 1
    val haptics = LocalHapticFeedback.current

    Column(modifier = modifier.fillMaxSize()) {
        // Row 1: Minimal split selector chips + outlined '+' split icon + dedicated outlined 'Plan' button
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = horizontalPad),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                splits.forEach { split ->
                    val selected = split.id == activeSplitId
                    val isTodayScheduled = split.id == scheduledTodaySplitId
                    val chipBg by animateColorAsState(
                        targetValue = if (selected) AccentIndigoMuted else ElevatedSurface,
                        animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing),
                        label = "split_chip_bg",
                    )
                    val chipBorder by animateColorAsState(
                        targetValue = when {
                            selected -> AccentIndigo.copy(alpha = 0.75f)
                            isTodayScheduled -> AccentEmerald.copy(alpha = 0.45f)
                            else -> BorderHairline
                        },
                        animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing),
                        label = "split_chip_border",
                    )
                    val interaction = remember { MutableInteractionSource() }

                    Row(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(chipBg)
                            .border(1.dp, chipBorder, RoundedCornerShape(10.dp))
                            .combinedClickable(
                                interactionSource = interaction,
                                indication = ripple(bounded = true, color = AccentIndigo),
                                onClick = { onSelectSplit(split.id) },
                                onLongClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onEditSplit(split)
                                },
                            )
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                            .testTag("split_chip_${split.id}"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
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
                            maxLines = 1,
                        )
                    }
                }

                val addSplitInteraction = remember { MutableInteractionSource() }
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(ObsidianBackground)
                        .border(1.dp, BorderStrong, RoundedCornerShape(10.dp))
                        .clickable(
                            interactionSource = addSplitInteraction,
                            indication = ripple(bounded = true, color = AccentIndigo),
                            onClick = onOpenAddSplit,
                        )
                        .testTag("add_split_button"),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = stringResource(R.string.cd_add_split),
                        tint = AccentIndigoLight,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        WorkoutSummaryStrip(
            exercises = exercises,
            modifier = Modifier.padding(horizontal = horizontalPad),
        )

        Spacer(modifier = Modifier.height(10.dp))

        // Row 2: Clean Exercises header with outlined Reset and Add icon buttons
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = horizontalPad),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.workout_section_exercises),
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                )
                Text(
                    text = stringResource(R.string.fitness_long_press_hint),
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = TextTertiary,
                )
            }

            if (splits.isNotEmpty()) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val resetInteraction = remember { MutableInteractionSource() }
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(ObsidianBackground)
                            .border(1.dp, BorderHairline, RoundedCornerShape(10.dp))
                            .clickable(
                                interactionSource = resetInteraction,
                                indication = ripple(bounded = true, color = AccentIndigo),
                                onClick = onResetSets,
                            )
                            .testTag("reset_sets_button"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = stringResource(R.string.cd_reset_sets),
                            tint = TextSecondary,
                            modifier = Modifier.size(18.dp),
                        )
                    }

                    val addExInteraction = remember { MutableInteractionSource() }
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(ObsidianBackground)
                            .border(1.dp, BorderStrong, RoundedCornerShape(10.dp))
                            .clickable(
                                interactionSource = addExInteraction,
                                indication = ripple(bounded = true, color = AccentIndigo),
                                onClick = onOpenAddExercise,
                            )
                            .testTag("add_exercise_button"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = stringResource(R.string.cd_add_exercise),
                            tint = TextPrimary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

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
                            text = stringResource(
                                if (splits.isEmpty()) R.string.fitness_empty_splits else R.string.fitness_empty_exercises,
                            ),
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
                        onEdit = { onEditExercise(exercise) },
                        onDelete = { onDeleteExercise(exercise.id) },
                        modifier = Modifier.animateItem(),
                    )
                }
            }
        }
    }
}

@Composable
fun PlanSplitsDialog(
    splits: List<WorkoutSplitEntity>,
    todayWeekdayIndex: Int,
    onAssignDay: (Int, Int?) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ElevatedSurface,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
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
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                for (dayIdx in 0 until WeekdaySchedule.ALL_DAYS_COUNT) {
                    val isToday = dayIdx == todayWeekdayIndex
                    val assignedSplit = splits.firstOrNull {
                        WeekdaySchedule.isDayAssigned(it.assignedDaysMask, dayIdx)
                    }
                    var menuExpanded by remember(dayIdx) { mutableStateOf(false) }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(ObsidianBackground)
                            .border(
                                1.dp,
                                if (isToday) AccentEmerald.copy(alpha = 0.45f) else BorderHairline,
                                RoundedCornerShape(10.dp),
                            )
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f),
                        ) {
                            Text(
                                text = WeekdaySchedule.fullName(dayIdx),
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextPrimary,
                                maxLines = 1,
                            )
                            if (isToday) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(AccentEmeraldMuted)
                                        .border(
                                            1.dp,
                                            AccentEmerald.copy(alpha = 0.4f),
                                            RoundedCornerShape(4.dp),
                                        )
                                        .padding(horizontal = 5.dp, vertical = 1.dp),
                                ) {
                                    Text(
                                        text = stringResource(R.string.today_scheduled_badge),
                                        style = TabularMicroTextStyle.copy(fontSize = 8.sp),
                                        color = AccentEmerald,
                                    )
                                }
                            }
                        }

                        Box {
                            val pickerInteraction = remember { MutableInteractionSource() }
                            Row(
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (assignedSplit != null) AccentIndigoMuted else ElevatedSurface)
                                    .border(
                                        1.dp,
                                        if (assignedSplit != null) AccentIndigo.copy(alpha = 0.6f) else BorderStrong,
                                        RoundedCornerShape(8.dp),
                                    )
                                    .clickable(
                                        interactionSource = pickerInteraction,
                                        indication = ripple(bounded = true, color = AccentIndigo),
                                        onClick = { menuExpanded = true },
                                    )
                                    .padding(start = 10.dp, top = 6.dp, end = 6.dp, bottom = 6.dp)
                                    .testTag("plan_day_${dayIdx}_picker"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(
                                    text = assignedSplit?.name ?: stringResource(R.string.fitness_schedule_rest),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (assignedSplit != null) TextPrimary else TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Icon(
                                    imageVector = Icons.Rounded.ArrowDropDown,
                                    contentDescription = null,
                                    tint = TextSecondary,
                                    modifier = Modifier.size(18.dp),
                                )
                            }

                            DropdownMenu(
                                expanded = menuExpanded,
                                onDismissRequest = { menuExpanded = false },
                                modifier = Modifier.background(ElevatedSurface),
                            ) {
                                splits.forEach { split ->
                                    val isSelected = assignedSplit?.id == split.id
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = split.name,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = if (isSelected) AccentIndigoLight else TextPrimary,
                                            )
                                        },
                                        onClick = {
                                            onAssignDay(dayIdx, split.id)
                                            menuExpanded = false
                                        },
                                    )
                                }
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = stringResource(R.string.fitness_schedule_rest),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = if (assignedSplit == null) AccentEmerald else TextSecondary,
                                        )
                                    },
                                    onClick = {
                                        onAssignDay(dayIdx, null)
                                        menuExpanded = false
                                    },
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            OutlinedButton(
                onClick = onDismiss,
                shape = RoundedCornerShape(9.dp),
                border = BorderStroke(1.dp, AccentIndigo),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = AccentIndigoMuted,
                    contentColor = TextPrimary,
                ),
                modifier = Modifier.testTag("plan_dialog_done_button"),
            ) {
                Text(stringResource(R.string.action_done))
            }
        },
    )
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
    val barBrush = if (allDone) {
        Brush.horizontalGradient(listOf(AccentEmerald, AccentSky))
    } else {
        Brush.horizontalGradient(listOf(AccentIndigo, AccentSky))
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(ElevatedSurface)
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

@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
private fun ExerciseCard(
    exercise: WorkoutExerciseUi,
    onToggleSet: (Int) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    val cardShape = RoundedCornerShape(14.dp)
    val borderColor by animateColorAsState(
        targetValue = if (exercise.isAllSetsDone) AccentEmerald.copy(alpha = 0.55f) else BorderHairline,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "exercise_border",
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(ElevatedSurface)
            .border(1.dp, borderColor, cardShape)
            .combinedClickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = true, color = AccentIndigo),
                onClick = {},
                onLongClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    onEdit()
                },
            )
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
                    if (exercise.targetWeight.isNotBlank()) {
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
            val enabled = nameDraft.trim().isNotEmpty()
            OutlinedButton(
                onClick = onConfirm,
                enabled = enabled,
                shape = RoundedCornerShape(9.dp),
                border = BorderStroke(1.dp, if (enabled) AccentIndigo else BorderHairline),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = if (enabled) AccentIndigoMuted else ObsidianBackground,
                    contentColor = TextPrimary,
                    disabledContainerColor = ObsidianBackground,
                    disabledContentColor = TextTertiary,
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

@Composable
fun EditSplitDialog(
    nameDraft: String,
    selectedDaysMask: Int,
    onNameChange: (String) -> Unit,
    onToggleDay: (Int) -> Unit,
    onRequestDelete: () -> Unit,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ElevatedSurface,
        title = {
            Text(
                text = stringResource(R.string.fitness_dialog_edit_split),
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = nameDraft,
                    onValueChange = onNameChange,
                    label = { Text(stringResource(R.string.fitness_field_split_name)) },
                    placeholder = { Text(stringResource(R.string.fitness_placeholder_split), color = TextTertiary) },
                    singleLine = true,
                    colors = modalFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_split_name_input"),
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
                                .testTag("edit_split_day_$dayIdx"),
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

                OutlinedButton(
                    onClick = onRequestDelete,
                    shape = RoundedCornerShape(9.dp),
                    border = BorderStroke(1.dp, AccentRose.copy(alpha = 0.65f)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = ObsidianBackground,
                        contentColor = AccentRose,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("edit_split_delete_button"),
                ) {
                    Text(stringResource(R.string.action_move_to_bin))
                }
            }
        },
        confirmButton = {
            val enabled = nameDraft.trim().isNotEmpty()
            OutlinedButton(
                onClick = onConfirm,
                enabled = enabled,
                shape = RoundedCornerShape(9.dp),
                border = BorderStroke(1.dp, if (enabled) AccentIndigo else BorderHairline),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = if (enabled) AccentIndigoMuted else ObsidianBackground,
                    contentColor = TextPrimary,
                    disabledContainerColor = ObsidianBackground,
                    disabledContentColor = TextTertiary,
                ),
                modifier = Modifier.testTag("save_edit_split_button"),
            ) {
                Text(stringResource(R.string.action_save_changes))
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
    val isEditing = modalState.editingExerciseId != null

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
                text = stringResource(
                    if (isEditing) R.string.fitness_dialog_edit_exercise else R.string.fitness_dialog_new_exercise,
                ),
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

            OutlinedButton(
                onClick = onSubmit,
                enabled = isValid,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, if (isValid) AccentIndigo else BorderHairline),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = if (isValid) AccentIndigoMuted else ObsidianBackground,
                    contentColor = TextPrimary,
                    disabledContainerColor = ObsidianBackground,
                    disabledContentColor = TextTertiary,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp),
            ) {
                Text(
                    text = stringResource(
                        if (isEditing) R.string.action_save_changes else R.string.action_save_entry,
                    ),
                )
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
