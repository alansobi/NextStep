package com.example.ui.academics

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.DeadlineCategory
import com.example.ui.theme.AccentIndigo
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
import com.example.util.AcademicFormatters
import java.util.Calendar

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddAcademicEntrySheet(
    activeSegment: AcademicsSegment,
    modalState: AddEntryModalState,
    onDismiss: () -> Unit,
    onDeadlineTitleChange: (String) -> Unit,
    onDeadlineCourseCodeChange: (String) -> Unit,
    onDeadlineCategoryChange: (DeadlineCategory) -> Unit,
    onQuickOffsetHours: (Long) -> Unit,
    onDateSelected: (Long) -> Unit,
    onTimeSelected: (Int, Int) -> Unit,
    onLeadDaysChange: (Int) -> Unit,
    onCourseTitleChange: (String) -> Unit,
    onCourseSourceChange: (String) -> Unit,
    onCourseTotalModulesChange: (String) -> Unit,
    onCourseCompletedModulesChange: (String) -> Unit,
    onCourseHoursLoggedChange: (String) -> Unit,
    onSubmit: () -> Unit,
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
        ) {
            Text(
                text = stringResource(
                    when {
                        activeSegment == AcademicsSegment.STRICT_DEADLINES && modalState.editingDeadlineId != null ->
                            R.string.modal_edit_deadline_title
                        activeSegment == AcademicsSegment.STRICT_DEADLINES ->
                            R.string.modal_add_deadline_title
                        modalState.editingCourseId != null ->
                            R.string.modal_edit_course_title
                        else ->
                            R.string.modal_add_course_title
                    },
                ),
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary,
            )

            Spacer(modifier = Modifier.height(16.dp))

            if (activeSegment == AcademicsSegment.STRICT_DEADLINES) {
                DeadlineModalForm(
                    modalState = modalState,
                    onTitleChange = onDeadlineTitleChange,
                    onCourseCodeChange = onDeadlineCourseCodeChange,
                    onCategoryChange = onDeadlineCategoryChange,
                    onQuickOffsetHours = onQuickOffsetHours,
                    onDateSelected = onDateSelected,
                    onTimeSelected = onTimeSelected,
                    onLeadDaysChange = onLeadDaysChange,
                    onSubmit = onSubmit,
                )
            } else {
                SelfPacedCourseModalForm(
                    modalState = modalState,
                    onTitleChange = onCourseTitleChange,
                    onSourceChange = onCourseSourceChange,
                    onTotalModulesChange = onCourseTotalModulesChange,
                    onCompletedModulesChange = onCourseCompletedModulesChange,
                    onHoursLoggedChange = onCourseHoursLoggedChange,
                    onSubmit = onSubmit,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DeadlineModalForm(
    modalState: AddEntryModalState,
    onTitleChange: (String) -> Unit,
    onCourseCodeChange: (String) -> Unit,
    onCategoryChange: (DeadlineCategory) -> Unit,
    onQuickOffsetHours: (Long) -> Unit,
    onDateSelected: (Long) -> Unit,
    onTimeSelected: (Int, Int) -> Unit,
    onLeadDaysChange: (Int) -> Unit,
    onSubmit: () -> Unit,
) {
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }

    OutlinedTextField(
        value = modalState.deadlineTitle,
        onValueChange = onTitleChange,
        label = { Text(stringResource(R.string.field_title_deadline)) },
        placeholder = { Text(stringResource(R.string.placeholder_title_deadline), color = TextTertiary) },
        singleLine = true,
        colors = obsidianFieldColors(),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("modal_deadline_title_input"),
    )

    Spacer(modifier = Modifier.height(12.dp))

    OutlinedTextField(
        value = modalState.deadlineCourseCode,
        onValueChange = onCourseCodeChange,
        label = { Text(stringResource(R.string.field_course_code)) },
        placeholder = { Text(stringResource(R.string.placeholder_course_code), color = TextTertiary) },
        singleLine = true,
        colors = obsidianFieldColors(),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("modal_deadline_course_input"),
    )

    Spacer(modifier = Modifier.height(14.dp))

    Text(
        text = stringResource(R.string.field_category),
        style = MaterialTheme.typography.labelMedium,
        color = TextSecondary,
    )
    Spacer(modifier = Modifier.height(8.dp))
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        DeadlineCategory.entries.forEach { category ->
            val label = when (category) {
                DeadlineCategory.EXAM -> stringResource(R.string.category_exam)
                DeadlineCategory.ASSIGNMENT -> stringResource(R.string.category_assignment)
                DeadlineCategory.CERTIFIED_COURSE -> stringResource(R.string.category_certified_course)
            }
            SelectableSheetChip(
                label = label,
                selected = modalState.deadlineCategory == category,
                onClick = { onCategoryChange(category) },
            )
        }
    }

    Spacer(modifier = Modifier.height(14.dp))

    Text(
        text = stringResource(R.string.field_due_date_time),
        style = MaterialTheme.typography.labelMedium,
        color = TextSecondary,
    )
    Spacer(modifier = Modifier.height(8.dp))

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        SelectableSheetChip(
            label = stringResource(R.string.preset_24h),
            selected = false,
            onClick = { onQuickOffsetHours(24L) },
            modifier = Modifier.weight(1f),
        )
        SelectableSheetChip(
            label = stringResource(R.string.preset_48h),
            selected = false,
            onClick = { onQuickOffsetHours(48L) },
            modifier = Modifier.weight(1f),
        )
        SelectableSheetChip(
            label = stringResource(R.string.preset_3d),
            selected = false,
            onClick = { onQuickOffsetHours(72L) },
            modifier = Modifier.weight(1f),
        )
        SelectableSheetChip(
            label = stringResource(R.string.preset_7d),
            selected = false,
            onClick = { onQuickOffsetHours(168L) },
            modifier = Modifier.weight(1f),
        )
    }

    Spacer(modifier = Modifier.height(8.dp))

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        OutlinedButton(
            onClick = { showDatePicker = true },
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, BorderHairline),
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = ObsidianBackground,
                contentColor = TextPrimary,
            ),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
            modifier = Modifier
                .weight(1.3f)
                .heightIn(min = 48.dp)
                .testTag("modal_pick_date_button"),
        ) {
            Text(
                text = AcademicFormatters.formatDueDateShort(modalState.deadlineDueAtEpochMs),
                style = TabularMicroTextStyle.copy(fontSize = 12.sp),
            )
        }

        OutlinedButton(
            onClick = { showTimePicker = true },
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, BorderHairline),
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = ObsidianBackground,
                contentColor = TextPrimary,
            ),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 48.dp)
                .testTag("modal_pick_time_button"),
        ) {
            Text(
                text = AcademicFormatters.formatDueTimeShort(modalState.deadlineDueAtEpochMs),
                style = TabularMicroTextStyle.copy(fontSize = 12.sp),
            )
        }
    }

    Spacer(modifier = Modifier.height(14.dp))

    Text(
        text = stringResource(R.string.field_alert_lead_time),
        style = MaterialTheme.typography.labelMedium,
        color = TextSecondary,
    )
    Spacer(modifier = Modifier.height(8.dp))

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        listOf(1, 2, 3, 5, 7).forEach { days ->
            SelectableSheetChip(
                label = "${days}d",
                selected = modalState.deadlineLeadDays == days,
                onClick = { onLeadDaysChange(days) },
                modifier = Modifier.weight(1f),
            )
        }
    }

    Spacer(modifier = Modifier.height(20.dp))

    OutlinedButton(
        onClick = onSubmit,
        enabled = modalState.deadlineTitle.trim().isNotEmpty(),
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(
            1.dp,
            if (modalState.deadlineTitle.trim().isNotEmpty()) AccentIndigo else BorderHairline,
        ),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = if (modalState.deadlineTitle.trim().isNotEmpty()) AccentIndigoMuted else ObsidianBackground,
            contentColor = TextPrimary,
            disabledContainerColor = ObsidianBackground,
            disabledContentColor = TextTertiary,
        ),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .testTag("modal_save_entry_button"),
    ) {
        Text(
            text = stringResource(
                if (modalState.editingDeadlineId != null) R.string.action_save_changes else R.string.action_save_entry,
            ),
            style = MaterialTheme.typography.labelMedium,
        )
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = modalState.deadlineDueAtEpochMs,
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            colors = DatePickerDefaults.colors(containerColor = ElevatedSurface),
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let(onDateSelected)
                        showDatePicker = false
                    },
                ) {
                    Text(stringResource(R.string.action_confirm), color = AccentIndigo)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text(stringResource(R.string.action_cancel), color = TextSecondary)
                }
            },
        ) {
            DatePicker(
                state = datePickerState,
                colors = DatePickerDefaults.colors(
                    containerColor = ElevatedSurface,
                    titleContentColor = TextPrimary,
                    headlineContentColor = TextPrimary,
                    weekdayContentColor = TextSecondary,
                    dayContentColor = TextPrimary,
                    selectedDayContainerColor = AccentIndigo,
                    selectedDayContentColor = TextPrimary,
                    todayContentColor = AccentIndigo,
                    todayDateBorderColor = AccentIndigo,
                ),
            )
        }
    }

    if (showTimePicker) {
        val cal = remember(modalState.deadlineDueAtEpochMs) {
            Calendar.getInstance().apply { timeInMillis = modalState.deadlineDueAtEpochMs }
        }
        val timePickerState = rememberTimePickerState(
            initialHour = cal.get(Calendar.HOUR_OF_DAY),
            initialMinute = cal.get(Calendar.MINUTE),
        )
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            containerColor = ElevatedSurface,
            confirmButton = {
                TextButton(
                    onClick = {
                        onTimeSelected(timePickerState.hour, timePickerState.minute)
                        showTimePicker = false
                    },
                ) {
                    Text(stringResource(R.string.action_confirm), color = AccentIndigo)
                }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) {
                    Text(stringResource(R.string.action_cancel), color = TextSecondary)
                }
            },
            text = {
                TimePicker(
                    state = timePickerState,
                    colors = TimePickerDefaults.colors(
                        clockDialColor = ObsidianBackground,
                        selectorColor = AccentIndigo,
                        containerColor = ElevatedSurface,
                        timeSelectorSelectedContainerColor = AccentIndigoMuted,
                        timeSelectorUnselectedContainerColor = SubtleSurface,
                        timeSelectorSelectedContentColor = TextPrimary,
                        timeSelectorUnselectedContentColor = TextSecondary,
                    ),
                )
            },
        )
    }
}

@Composable
private fun SelfPacedCourseModalForm(
    modalState: AddEntryModalState,
    onTitleChange: (String) -> Unit,
    onSourceChange: (String) -> Unit,
    onTotalModulesChange: (String) -> Unit,
    onCompletedModulesChange: (String) -> Unit,
    onHoursLoggedChange: (String) -> Unit,
    onSubmit: () -> Unit,
) {
    val totalInt = modalState.courseTotalModules.toIntOrNull() ?: 0
    val isValid = modalState.courseTitle.trim().isNotEmpty() && totalInt > 0

    OutlinedTextField(
        value = modalState.courseTitle,
        onValueChange = onTitleChange,
        label = { Text(stringResource(R.string.field_course_title)) },
        placeholder = { Text(stringResource(R.string.placeholder_course_title), color = TextTertiary) },
        singleLine = true,
        colors = obsidianFieldColors(),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("modal_course_title_input"),
    )

    Spacer(modifier = Modifier.height(14.dp))

    Text(
        text = stringResource(R.string.field_source),
        style = MaterialTheme.typography.labelMedium,
        color = TextSecondary,
    )
    Spacer(modifier = Modifier.height(8.dp))

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        listOf("YouTube", "Coursera", "Docs", "Udemy", "Book").forEach { src ->
            SelectableSheetChip(
                label = src,
                selected = modalState.courseSource == src,
                onClick = { onSourceChange(src) },
            )
        }
    }

    Spacer(modifier = Modifier.height(14.dp))

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        OutlinedTextField(
            value = modalState.courseTotalModules,
            onValueChange = onTotalModulesChange,
            label = { Text(stringResource(R.string.field_total_modules)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            colors = obsidianFieldColors(),
            modifier = Modifier
                .weight(1f)
                .testTag("modal_course_total_input"),
        )
        OutlinedTextField(
            value = modalState.courseCompletedModules,
            onValueChange = onCompletedModulesChange,
            label = { Text(stringResource(R.string.field_completed_modules)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            colors = obsidianFieldColors(),
            modifier = Modifier.weight(1f),
        )
    }

    Spacer(modifier = Modifier.height(12.dp))

    OutlinedTextField(
        value = modalState.courseHoursLogged,
        onValueChange = onHoursLoggedChange,
        label = { Text(stringResource(R.string.field_hours_logged)) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        colors = obsidianFieldColors(),
        modifier = Modifier.fillMaxWidth(),
    )

    Spacer(modifier = Modifier.height(20.dp))

    OutlinedButton(
        onClick = onSubmit,
        enabled = isValid,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(
            1.dp,
            if (isValid) AccentIndigo else BorderHairline,
        ),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = if (isValid) AccentIndigoMuted else ObsidianBackground,
            contentColor = TextPrimary,
            disabledContainerColor = ObsidianBackground,
            disabledContentColor = TextTertiary,
        ),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .testTag("modal_save_entry_button"),
    ) {
        Text(
            text = stringResource(
                if (modalState.editingCourseId != null) R.string.action_save_changes else R.string.action_save_entry,
            ),
            style = MaterialTheme.typography.labelMedium,
        )
    }
}

@Composable
private fun SelectableSheetChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val bgColor = if (selected) AccentIndigoMuted else ObsidianBackground
    val borderColor = if (selected) AccentIndigo.copy(alpha = 0.7f) else BorderHairline
    val textColor = if (selected) TextPrimary else TextSecondary
    val interactionSource = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(bgColor)
            .border(1.dp, borderColor, RoundedCornerShape(8.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = true, color = AccentIndigo),
                onClick = onClick,
            )
            .padding(horizontal = 12.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = TabularMicroTextStyle.copy(fontSize = 12.sp),
            color = textColor,
            maxLines = 1,
        )
    }
}

@Composable
private fun obsidianFieldColors() = OutlinedTextFieldDefaults.colors(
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
