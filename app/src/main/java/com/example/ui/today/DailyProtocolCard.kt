package com.example.ui.today

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.HabitEntity
import com.example.ui.theme.AccentEmerald
import com.example.ui.theme.AccentEmeraldMuted
import com.example.ui.theme.AccentIndigo
import com.example.ui.theme.AccentIndigoMuted
import com.example.ui.theme.AccentSky
import com.example.ui.theme.BorderHairline
import com.example.ui.theme.BorderStrong
import com.example.ui.theme.ElevatedSurface
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.SubtleSurface
import com.example.ui.theme.TabularMicroTextStyle
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary

@Composable
fun DailyProtocolCard(
    habits: List<HabitEntity>,
    completedCount: Int,
    totalCount: Int,
    isAddingHabit: Boolean,
    newHabitDraft: String,
    onToggleHabit: (HabitEntity) -> Unit,
    onDeleteHabit: (Int) -> Unit,
    onSetAddingHabit: (Boolean) -> Unit,
    onHabitDraftChanged: (String) -> Unit,
    onSubmitNewHabit: () -> Unit,
    onResetCycle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cardShape = RoundedCornerShape(14.dp)
    val allDone = totalCount > 0 && completedCount >= totalCount
    val progressFraction = if (totalCount > 0) {
        (completedCount.toFloat() / totalCount.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }
    val animatedProgress by animateFloatAsState(
        targetValue = progressFraction,
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "protocol_progress",
    )
    val borderColor by animateColorAsState(
        targetValue = if (allDone) AccentEmerald.copy(alpha = 0.5f) else BorderHairline,
        label = "protocol_border",
    )
    val auraColor = if (allDone) AccentEmeraldMuted else AccentIndigoMuted.copy(alpha = 0.10f)
    val metallicBrush = remember {
        Brush.linearGradient(
            colors = listOf(
                Color(0xFF17171D),
                ElevatedSurface,
                Color(0xFF101014),
            ),
        )
    }
    val barBrush = if (allDone) {
        Brush.horizontalGradient(listOf(AccentEmerald, AccentSky))
    } else {
        Brush.horizontalGradient(listOf(AccentIndigo, AccentSky))
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(metallicBrush)
            .drawBehind {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(auraColor, auraColor.copy(alpha = 0f)),
                        center = Offset(size.width * 0.85f, 24.dp.toPx()),
                        radius = 140.dp.toPx(),
                    ),
                )
            }
            .border(1.dp, borderColor, cardShape)
            .testTag("daily_protocol_card"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 6.dp, top = 8.dp, bottom = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = stringResource(R.string.section_daily_protocol),
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(ObsidianBackground)
                        .border(1.dp, BorderHairline, RoundedCornerShape(6.dp))
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                ) {
                    Text(
                        text = "$completedCount/$totalCount",
                        style = TabularMicroTextStyle.copy(fontSize = 11.sp),
                        color = if (totalCount > 0 && completedCount == totalCount) AccentEmerald else TextPrimary,
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                val resetInteraction = remember { MutableInteractionSource() }
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(
                            interactionSource = resetInteraction,
                            indication = ripple(bounded = true, color = AccentIndigo),
                            enabled = completedCount > 0,
                            onClick = onResetCycle,
                        )
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                        .testTag("reset_cycle_button"),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(R.string.action_reset_cycle),
                        style = MaterialTheme.typography.labelMedium.copy(fontSize = 11.sp),
                        color = if (completedCount > 0) TextSecondary else TextTertiary,
                    )
                }

                IconButton(
                    onClick = { onSetAddingHabit(!isAddingHabit) },
                    modifier = Modifier.testTag("add_habit_toggle_button"),
                ) {
                    Icon(
                        imageVector = if (isAddingHabit) Icons.Rounded.Close else Icons.Rounded.Add,
                        contentDescription = stringResource(
                            if (isAddingHabit) R.string.cd_cancel_add_protocol else R.string.cd_add_protocol,
                        ),
                        tint = TextPrimary,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, bottom = 10.dp)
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

        AnimatedVisibility(
            visible = isAddingHabit,
            enter = expandVertically(animationSpec = spring(stiffness = Spring.StiffnessMediumLow)) + fadeIn(),
            exit = shrinkVertically(animationSpec = spring(stiffness = Spring.StiffnessMediumLow)) + fadeOut(),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                HorizontalDivider(thickness = 1.dp, color = BorderHairline)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(SubtleSurface)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = newHabitDraft,
                        onValueChange = onHabitDraftChanged,
                        placeholder = {
                            Text(
                                text = stringResource(R.string.placeholder_new_protocol),
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextTertiary,
                            )
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = { onSubmitNewHabit() }),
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
                            .testTag("new_habit_input"),
                    )

                    Button(
                        onClick = onSubmitNewHabit,
                        enabled = newHabitDraft.trim().isNotEmpty(),
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AccentIndigo,
                            contentColor = TextPrimary,
                            disabledContainerColor = BorderHairline,
                            disabledContentColor = TextTertiary,
                        ),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("submit_new_habit_button"),
                    ) {
                        Text(
                            text = stringResource(R.string.action_save),
                            style = MaterialTheme.typography.labelMedium,
                        )
                    }
                }
            }
        }

        if (habits.isEmpty()) {
            HorizontalDivider(thickness = 1.dp, color = BorderHairline)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 22.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(R.string.empty_habits_message),
                    style = MaterialTheme.typography.bodySmall,
                    color = TextTertiary,
                )
            }
        } else {
            habits.forEach { habit ->
                HorizontalDivider(thickness = 1.dp, color = BorderHairline)
                HabitProtocolRow(
                    habit = habit,
                    onToggle = { onToggleHabit(habit) },
                    onDelete = { onDeleteHabit(habit.id) },
                )
            }
        }
    }
}

@Composable
private fun HabitProtocolRow(
    habit: HabitEntity,
    onToggle: () -> Unit,
    onDelete: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = true, color = AccentIndigo),
                onClick = onToggle,
            )
            .padding(start = 6.dp, end = 4.dp, top = 4.dp, bottom = 4.dp)
            .testTag("habit_row_${habit.id}"),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(
            checked = habit.isCompleted,
            onCheckedChange = null,
            colors = CheckboxDefaults.colors(
                checkedColor = AccentEmerald,
                uncheckedColor = TextSecondary,
                checkmarkColor = ObsidianBackground,
            ),
        )

        Spacer(modifier = Modifier.width(4.dp))

        Text(
            text = habit.title,
            style = MaterialTheme.typography.bodyMedium.copy(
                textDecoration = if (habit.isCompleted) TextDecoration.LineThrough else TextDecoration.None,
            ),
            color = if (habit.isCompleted) TextTertiary else TextPrimary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )

        IconButton(
            onClick = onDelete,
            modifier = Modifier.testTag("delete_habit_${habit.id}"),
        ) {
            Icon(
                imageVector = Icons.Outlined.Close,
                contentDescription = stringResource(R.string.cd_delete_protocol),
                tint = TextTertiary,
                modifier = Modifier.size(16.dp),
            )
        }
    }
}
