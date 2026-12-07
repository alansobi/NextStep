package com.example.ui.today

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.AccentAmber
import com.example.ui.theme.AccentAmberMuted
import com.example.ui.theme.AccentEmerald
import com.example.ui.theme.AccentIndigo
import com.example.ui.theme.AccentIndigoLight
import com.example.ui.theme.AccentIndigoMuted
import com.example.ui.theme.BorderHairline
import com.example.ui.theme.BorderStrong
import com.example.ui.theme.ElevatedSurface
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.SubtleSurface
import com.example.ui.theme.TabularMicroTextStyle
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary
import com.example.util.WeekdaySchedule
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DailyTasksCard(
    pendingTasks: List<DailyTaskUi>,
    todayTasks: List<DailyTaskUi>,
    isAddingTask: Boolean,
    newTaskDraft: String,
    onToggleTask: (DailyTaskUi) -> Unit,
    onEditTask: (DailyTaskUi) -> Unit,
    onDeleteTask: (Int) -> Unit,
    onSetAddingTask: (Boolean) -> Unit,
    onTaskDraftChanged: (String) -> Unit,
    onSubmitNewTask: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cardShape = RoundedCornerShape(14.dp)
    val todayDoneCount = todayTasks.count { it.isCompleted }
    val todayTotalCount = todayTasks.size

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(ElevatedSurface)
            .border(1.dp, BorderHairline, cardShape)
            .testTag("daily_tasks_card"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 12.dp, top = 10.dp, bottom = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            FlowRow(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = stringResource(R.string.section_daily_tasks),
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                    modifier = Modifier.align(Alignment.CenterVertically),
                )

                if (todayTotalCount > 0) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterVertically)
                            .clip(RoundedCornerShape(6.dp))
                            .background(ObsidianBackground)
                            .border(1.dp, BorderHairline, RoundedCornerShape(6.dp))
                            .padding(horizontal = 7.dp, vertical = 2.dp),
                    ) {
                        Text(
                            text = "$todayDoneCount/$todayTotalCount",
                            style = TabularMicroTextStyle.copy(fontSize = 11.sp),
                            color = if (todayDoneCount == todayTotalCount) AccentEmerald else TextPrimary,
                        )
                    }
                }

                if (pendingTasks.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterVertically)
                            .clip(RoundedCornerShape(6.dp))
                            .background(AccentAmberMuted)
                            .border(1.dp, AccentAmber.copy(alpha = 0.4f), RoundedCornerShape(6.dp))
                            .padding(horizontal = 7.dp, vertical = 2.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.tasks_section_pending, pendingTasks.size),
                            style = TabularMicroTextStyle.copy(fontSize = 10.sp),
                            color = AccentAmber,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            val addInteraction = remember { MutableInteractionSource() }
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(ObsidianBackground)
                    .border(1.dp, BorderStrong, RoundedCornerShape(10.dp))
                    .clickable(
                        interactionSource = addInteraction,
                        indication = ripple(bounded = true, color = AccentIndigo),
                        onClick = { onSetAddingTask(!isAddingTask) },
                    )
                    .testTag("add_task_toggle_button"),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (isAddingTask) Icons.Rounded.Close else Icons.Rounded.Add,
                    contentDescription = stringResource(
                        if (isAddingTask) R.string.cd_cancel_add_task else R.string.cd_add_task,
                    ),
                    tint = TextPrimary,
                    modifier = Modifier.size(20.dp),
                )
            }
        }

        AnimatedVisibility(
            visible = isAddingTask,
            enter = expandVertically(
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow,
                ),
            ) + fadeIn(animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing)),
            exit = shrinkVertically(
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow,
                ),
            ) + fadeOut(animationSpec = tween(durationMillis = 150, easing = FastOutSlowInEasing)),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                HorizontalDivider(thickness = 1.dp, color = BorderHairline)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(SubtleSurface)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedTextField(
                        value = newTaskDraft,
                        onValueChange = onTaskDraftChanged,
                        placeholder = {
                            Text(
                                text = stringResource(R.string.placeholder_new_task),
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextTertiary,
                            )
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Sentences,
                            imeAction = ImeAction.Done,
                        ),
                        keyboardActions = KeyboardActions(onDone = { onSubmitNewTask() }),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = AccentIndigo,
                            unfocusedBorderColor = BorderStrong,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary,
                            cursorColor = AccentIndigo,
                            focusedContainerColor = ObsidianBackground,
                            unfocusedContainerColor = ObsidianBackground,
                        ),
                        textStyle = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("new_task_input"),
                    )

                    val canSaveTask = newTaskDraft.trim().isNotEmpty()
                    val saveInteraction = remember { MutableInteractionSource() }
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (canSaveTask) AccentIndigoMuted else ObsidianBackground)
                            .border(
                                1.dp,
                                if (canSaveTask) AccentIndigo else BorderHairline,
                                RoundedCornerShape(10.dp),
                            )
                            .clickable(
                                interactionSource = saveInteraction,
                                indication = ripple(bounded = true, color = AccentIndigo),
                                enabled = canSaveTask,
                                onClick = onSubmitNewTask,
                            )
                            .testTag("submit_new_task_button"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = stringResource(R.string.cd_save_task),
                            tint = if (canSaveTask) TextPrimary else TextTertiary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        }

        if (pendingTasks.isEmpty() && todayTasks.isEmpty()) {
            HorizontalDivider(thickness = 1.dp, color = BorderHairline)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 24.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(R.string.empty_tasks_message),
                    style = MaterialTheme.typography.bodySmall,
                    color = TextTertiary,
                )
            }
        } else {
            if (pendingTasks.isNotEmpty()) {
                HorizontalDivider(thickness = 1.dp, color = BorderHairline)
                Text(
                    text = stringResource(R.string.tasks_section_pending, pendingTasks.size),
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = AccentAmber,
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 8.dp),
                )
                HorizontalDivider(
                    thickness = 1.dp,
                    color = BorderHairline.copy(alpha = 0.7f),
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
                pendingTasks.forEachIndexed { index, task ->
                    if (index > 0) {
                        HorizontalDivider(
                            thickness = 1.dp,
                            color = BorderHairline.copy(alpha = 0.7f),
                            modifier = Modifier.padding(horizontal = 16.dp),
                        )
                    }
                    DailyTaskRow(
                        task = task,
                        isPending = true,
                        onToggle = { onToggleTask(task) },
                        onEdit = { onEditTask(task) },
                        onDelete = { onDeleteTask(task.id) },
                    )
                }
            }

            if (todayTasks.isNotEmpty()) {
                HorizontalDivider(thickness = 1.dp, color = BorderHairline)
                if (pendingTasks.isNotEmpty()) {
                    Text(
                        text = stringResource(R.string.tasks_section_today),
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = TextSecondary,
                        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 8.dp),
                    )
                    HorizontalDivider(
                        thickness = 1.dp,
                        color = BorderHairline.copy(alpha = 0.7f),
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                }
                todayTasks.forEachIndexed { index, task ->
                    if (index > 0) {
                        HorizontalDivider(
                            thickness = 1.dp,
                            color = BorderHairline.copy(alpha = 0.7f),
                            modifier = Modifier.padding(horizontal = 16.dp),
                        )
                    }
                    DailyTaskRow(
                        task = task,
                        isPending = false,
                        onToggle = { onToggleTask(task) },
                        onEdit = { onEditTask(task) },
                        onDelete = { onDeleteTask(task.id) },
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DailyTaskRow(
    task: DailyTaskUi,
    isPending: Boolean,
    onToggle: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val rowInteraction = remember { MutableInteractionSource() }
    val deleteInteraction = remember { MutableInteractionSource() }
    val haptics = LocalHapticFeedback.current

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 54.dp)
            .combinedClickable(
                interactionSource = rowInteraction,
                indication = ripple(bounded = true, color = AccentIndigo),
                onClick = onToggle,
                onLongClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    onEdit()
                },
            )
            .padding(start = 16.dp, end = 12.dp)
            .testTag("task_row_${task.id}"),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .padding(vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Checkbox(
                checked = task.isCompleted,
                onCheckedChange = null,
                colors = CheckboxDefaults.colors(
                    checkedColor = AccentEmerald,
                    uncheckedColor = if (isPending) AccentAmber else TextSecondary,
                    checkmarkColor = ObsidianBackground,
                ),
                modifier = Modifier.size(20.dp),
            )

            Spacer(modifier = Modifier.width(12.dp))

            Text(
                text = task.title,
                style = MaterialTheme.typography.bodyMedium.copy(
                    lineHeight = 20.sp,
                    textDecoration = if (task.isCompleted) TextDecoration.LineThrough else TextDecoration.None,
                ),
                color = if (task.isCompleted) TextTertiary else TextPrimary,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )

            if (isPending && task.dueDateLabel.isNotBlank()) {
                Spacer(modifier = Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(AccentAmberMuted)
                        .border(1.dp, AccentAmber.copy(alpha = 0.35f), RoundedCornerShape(6.dp))
                        .padding(horizontal = 7.dp, vertical = 3.dp),
                ) {
                    Text(
                        text = task.dueDateLabel,
                        style = TabularMicroTextStyle.copy(fontSize = 10.sp),
                        color = AccentAmber,
                        maxLines = 1,
                    )
                }
            }
        }

        Spacer(modifier = Modifier.width(4.dp))

        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(10.dp))
                .clickable(
                    interactionSource = deleteInteraction,
                    indication = ripple(bounded = true, color = AccentIndigo),
                    role = Role.Button,
                    onClick = onDelete,
                )
                .testTag("delete_task_${task.id}"),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Outlined.Close,
                contentDescription = stringResource(R.string.cd_delete_task),
                tint = TextTertiary,
                modifier = Modifier.size(16.dp),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun EditTaskDialog(
    modal: EditTaskModalState,
    onTitleChanged: (String) -> Unit,
    onDateKeyChanged: (String) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val todayKey = remember { WeekdaySchedule.todayDateKey() }
    val tomorrowKey = remember {
        Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, 1) }.let {
            WeekdaySchedule.todayDateKey(it.timeInMillis)
        }
    }
    var showDatePicker by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ElevatedSurface,
        titleContentColor = TextPrimary,
        textContentColor = TextSecondary,
        shape = RoundedCornerShape(16.dp),
        title = {
            Text(
                text = stringResource(R.string.today_dialog_edit_task_title),
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = stringResource(R.string.today_field_task_title),
                    style = MaterialTheme.typography.labelMedium,
                    color = TextSecondary,
                )
                OutlinedTextField(
                    value = modal.titleDraft,
                    onValueChange = onTitleChanged,
                    placeholder = {
                        Text(
                            text = stringResource(R.string.placeholder_new_task),
                            color = TextTertiary,
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences,
                        imeAction = ImeAction.Done,
                    ),
                    keyboardActions = KeyboardActions(onDone = { onConfirm() }),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = AccentIndigo,
                        unfocusedBorderColor = BorderStrong,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        cursorColor = AccentIndigo,
                        focusedContainerColor = ObsidianBackground,
                        unfocusedContainerColor = ObsidianBackground,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_task_title_input"),
                )

                Text(
                    text = stringResource(R.string.today_field_task_date),
                    style = MaterialTheme.typography.labelMedium,
                    color = TextSecondary,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    TaskDateOptionChip(
                        label = stringResource(R.string.task_due_today_chip),
                        selected = modal.dueDateKey == todayKey,
                        onClick = { onDateKeyChanged(todayKey) },
                        testTag = "edit_task_today_chip",
                    )
                    TaskDateOptionChip(
                        label = stringResource(R.string.task_due_tomorrow_chip),
                        selected = modal.dueDateKey == tomorrowKey,
                        onClick = { onDateKeyChanged(tomorrowKey) },
                        testTag = "edit_task_tomorrow_chip",
                    )
                    Row(
                        modifier = Modifier
                            .heightIn(min = 40.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(
                                if (modal.dueDateKey != todayKey && modal.dueDateKey != tomorrowKey) {
                                    AccentIndigoMuted
                                } else {
                                    ObsidianBackground
                                },
                            )
                            .border(
                                1.dp,
                                if (modal.dueDateKey != todayKey && modal.dueDateKey != tomorrowKey) {
                                    AccentIndigo
                                } else {
                                    BorderHairline
                                },
                                RoundedCornerShape(8.dp),
                            )
                            .clickable { showDatePicker = true }
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                            .testTag("edit_task_pick_date_button"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CalendarToday,
                            contentDescription = null,
                            tint = AccentIndigoLight,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = modal.dueDateKey,
                            style = TabularMicroTextStyle.copy(fontSize = 11.sp),
                            color = TextPrimary,
                        )
                    }
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("edit_task_cancel_button"),
            ) {
                Text(
                    text = stringResource(R.string.action_cancel),
                    color = TextSecondary,
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = onConfirm,
                enabled = modal.titleDraft.trim().isNotEmpty(),
                colors = ButtonDefaults.textButtonColors(
                    contentColor = AccentIndigoLight,
                    disabledContentColor = TextTertiary,
                ),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("edit_task_save_button"),
            ) {
                Text(text = stringResource(R.string.action_save_changes))
            }
        },
    )

    if (showDatePicker) {
        val initialUtcMillis = remember(modal.dueDateKey) {
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
                timeZone = TimeZone.getTimeZone("UTC")
            }
            runCatching { sdf.parse(modal.dueDateKey)?.time }.getOrNull() ?: System.currentTimeMillis()
        }
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialUtcMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            colors = DatePickerDefaults.colors(containerColor = ElevatedSurface),
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { utcMillis ->
                            val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                                timeInMillis = utcMillis
                            }
                            val pickedKey = String.format(
                                Locale.US,
                                "%04d-%02d-%02d",
                                utcCal.get(Calendar.YEAR),
                                utcCal.get(Calendar.MONTH) + 1,
                                utcCal.get(Calendar.DAY_OF_MONTH),
                            )
                            onDateKeyChanged(pickedKey)
                        }
                        showDatePicker = false
                    },
                ) {
                    Text(stringResource(R.string.action_confirm), color = AccentIndigoLight)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text(stringResource(R.string.action_cancel), color = TextSecondary)
                }
            },
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

@Composable
private fun TaskDateOptionChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
) {
    Box(
        modifier = Modifier
            .heightIn(min = 40.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(if (selected) AccentIndigoMuted else ObsidianBackground)
            .border(1.dp, if (selected) AccentIndigo else BorderHairline, RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .testTag(testTag),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) AccentIndigoLight else TextSecondary,
        )
    }
}
