package com.example.ui.fitness

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Refresh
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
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
import kotlin.math.roundToInt

@Composable
fun WorkoutSection(
    splits: List<WorkoutSplitEntity>,
    activeSplitId: Int,
    exercises: List<WorkoutExerciseUi>,
    isTabletWidth: Boolean,
    horizontalPad: androidx.compose.ui.unit.Dp,
    onSelectSplit: (Int) -> Unit,
    onOpenAddSplit: () -> Unit,
    onDeleteSplit: (Int) -> Unit,
    onOpenAddExercise: () -> Unit,
    onResetSets: () -> Unit,
    onToggleSet: (Int, Int) -> Unit,
    onDeleteExercise: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val columns = if (isTabletWidth) 2 else 1
    var splitToDelete by remember { mutableStateOf<WorkoutSplitEntity?>(null) }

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
                val interaction = remember { MutableInteractionSource() }
                Row(
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (selected) AccentIndigoMuted else ElevatedSurface)
                        .border(
                            1.dp,
                            if (selected) AccentIndigo.copy(alpha = 0.7f) else BorderHairline,
                            RoundedCornerShape(10.dp),
                        )
                        .clickable(
                            interactionSource = interaction,
                            indication = ripple(bounded = true, color = AccentIndigo),
                            onClick = { onSelectSplit(split.id) },
                        )
                        .padding(
                            start = 16.dp,
                            end = if (selected && splits.size > 1) 8.dp else 16.dp,
                            top = 8.dp,
                            bottom = 8.dp,
                        )
                        .testTag("split_chip_${split.id}"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = split.name,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (selected) TextPrimary else TextSecondary,
                    )
                    if (selected && splits.size > 1) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .clickable { splitToDelete = split }
                                .testTag("delete_split_${split.id}"),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = stringResource(R.string.cd_delete_split),
                                tint = TextSecondary,
                                modifier = Modifier.size(14.dp),
                            )
                        }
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
                    text = stringResource(R.string.fitness_delete_split_message),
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
    onNameChange: (String) -> Unit,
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
