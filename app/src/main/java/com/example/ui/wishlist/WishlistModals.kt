package com.example.ui.wishlist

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
import com.example.data.local.WishlistCategory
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
fun AddWishlistItemSheet(
    modalState: AddWishlistModalState,
    onTitleChange: (String) -> Unit,
    onCategoryChange: (WishlistCategory) -> Unit,
    onLinkUrlChange: (String) -> Unit,
    onNotesChange: (String) -> Unit,
    onDismiss: () -> Unit,
    onSubmit: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val isEditing = modalState.editingItemId != null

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
                    if (isEditing) R.string.modal_edit_wishlist_title else R.string.modal_add_wishlist_title,
                ),
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary,
            )
            Spacer(modifier = Modifier.height(16.dp))

            OutlinedTextField(
                value = modalState.title,
                onValueChange = onTitleChange,
                label = { Text(stringResource(R.string.field_wishlist_title)) },
                placeholder = { Text(stringResource(R.string.placeholder_wishlist_title), color = TextTertiary) },
                singleLine = true,
                colors = wishlistFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("modal_wishlist_title_input"),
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
                WishlistCategory.entries.forEach { category ->
                    val labelRes = when (category) {
                        WishlistCategory.BOOK -> R.string.wishlist_cat_book
                        WishlistCategory.YOUTUBE_COURSE -> R.string.wishlist_cat_youtube
                        WishlistCategory.BUILD_PROJECT -> R.string.wishlist_cat_project
                    }
                    WishlistModalChip(
                        label = stringResource(labelRes),
                        selected = modalState.category == category,
                        onClick = { onCategoryChange(category) },
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = modalState.linkUrl,
                onValueChange = onLinkUrlChange,
                label = { Text(stringResource(R.string.field_wishlist_link)) },
                placeholder = { Text(stringResource(R.string.placeholder_wishlist_link), color = TextTertiary) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                colors = wishlistFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("modal_wishlist_link_input"),
            )

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = modalState.notes,
                onValueChange = onNotesChange,
                label = { Text(stringResource(R.string.field_wishlist_notes)) },
                placeholder = { Text(stringResource(R.string.placeholder_wishlist_notes), color = TextTertiary) },
                maxLines = 3,
                colors = wishlistFieldColors(),
                modifier = Modifier.fillMaxWidth(),
            )

            Spacer(modifier = Modifier.height(20.dp))

            val canSave = modalState.title.trim().isNotEmpty()
            OutlinedButton(
                onClick = onSubmit,
                enabled = canSave,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, if (canSave) AccentIndigo else BorderHairline),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = if (canSave) AccentIndigoMuted else ObsidianBackground,
                    contentColor = TextPrimary,
                    disabledContainerColor = ObsidianBackground,
                    disabledContentColor = TextTertiary,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("modal_save_wishlist_button"),
            ) {
                Text(
                    text = stringResource(
                        if (isEditing) R.string.action_save_changes else R.string.action_save_wishlist,
                    ),
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PromoteYouTubeSheet(
    modalState: PromoteYouTubeModalState,
    onModulesChange: (String) -> Unit,
    onHoursChange: (String) -> Unit,
    onDismiss: () -> Unit,
    onSubmit: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val totalModulesInt = modalState.totalModules.toIntOrNull() ?: 0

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
                text = stringResource(R.string.modal_promote_youtube_title),
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = modalState.title,
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
            )
            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = modalState.totalModules,
                    onValueChange = onModulesChange,
                    label = { Text(stringResource(R.string.field_total_modules)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = wishlistFieldColors(),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("promote_youtube_modules_input"),
                )
                OutlinedTextField(
                    value = modalState.initialHours,
                    onValueChange = onHoursChange,
                    label = { Text(stringResource(R.string.field_hours_logged)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    colors = wishlistFieldColors(),
                    modifier = Modifier.weight(1f),
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            val canPromote = totalModulesInt > 0
            OutlinedButton(
                onClick = onSubmit,
                enabled = canPromote,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, if (canPromote) AccentIndigo else BorderHairline),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = if (canPromote) AccentIndigoMuted else ObsidianBackground,
                    contentColor = TextPrimary,
                    disabledContainerColor = ObsidianBackground,
                    disabledContentColor = TextTertiary,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("confirm_promote_youtube_button"),
            ) {
                Text(stringResource(R.string.action_promote_course))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PromoteProjectSheet(
    modalState: PromoteProjectModalState,
    onQuickOffsetDays: (Long) -> Unit,
    onDateSelected: (Long) -> Unit,
    onTimeSelected: (Int, Int) -> Unit,
    onLeadDaysChange: (Int) -> Unit,
    onDismiss: () -> Unit,
    onSubmit: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }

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
                text = stringResource(R.string.modal_promote_project_title),
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = modalState.title,
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
            )
            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = stringResource(R.string.promote_target_due),
                style = MaterialTheme.typography.labelMedium,
                color = TextSecondary,
            )
            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                WishlistModalChip(
                    label = stringResource(R.string.preset_3d),
                    selected = false,
                    onClick = { onQuickOffsetDays(3L) },
                    modifier = Modifier.weight(1f),
                )
                WishlistModalChip(
                    label = stringResource(R.string.preset_7d),
                    selected = false,
                    onClick = { onQuickOffsetDays(7L) },
                    modifier = Modifier.weight(1f),
                )
                WishlistModalChip(
                    label = stringResource(R.string.preset_14d),
                    selected = false,
                    onClick = { onQuickOffsetDays(14L) },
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
                    modifier = Modifier
                        .weight(1.3f)
                        .heightIn(min = 48.dp),
                ) {
                    Text(
                        text = AcademicFormatters.formatDueDateShort(modalState.dueAtEpochMs),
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
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp),
                ) {
                    Text(
                        text = AcademicFormatters.formatDueTimeShort(modalState.dueAtEpochMs),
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
                    WishlistModalChip(
                        label = "${days}d",
                        selected = modalState.alertLeadDays == days,
                        onClick = { onLeadDaysChange(days) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            OutlinedButton(
                onClick = onSubmit,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, AccentIndigo),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = AccentIndigoMuted,
                    contentColor = TextPrimary,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("confirm_promote_project_button"),
            ) {
                Text(stringResource(R.string.action_promote_project))
            }
        }
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = modalState.dueAtEpochMs,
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
        val cal = remember(modalState.dueAtEpochMs) {
            Calendar.getInstance().apply { timeInMillis = modalState.dueAtEpochMs }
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
private fun WishlistModalChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(if (selected) AccentIndigoMuted else ObsidianBackground)
            .border(
                1.dp,
                if (selected) AccentIndigo.copy(alpha = 0.7f) else BorderHairline,
                RoundedCornerShape(8.dp),
            )
            .clickable(
                interactionSource = interaction,
                indication = ripple(bounded = true, color = AccentIndigo),
                onClick = onClick,
            )
            .padding(horizontal = 12.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = TabularMicroTextStyle.copy(fontSize = 12.sp),
            color = if (selected) TextPrimary else TextSecondary,
            maxLines = 1,
        )
    }
}

@Composable
private fun wishlistFieldColors() = OutlinedTextFieldDefaults.colors(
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
