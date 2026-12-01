package com.example.ui.ai

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Today
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.ai.AiContextSnapshot
import com.example.ui.theme.AccentAmber
import com.example.ui.theme.AccentEmerald
import com.example.ui.theme.AccentIndigo
import com.example.ui.theme.AccentIndigoLight
import com.example.ui.theme.AccentIndigoMuted
import com.example.ui.theme.AccentRose
import com.example.ui.theme.AccentSky
import com.example.ui.theme.BorderHairline
import com.example.ui.theme.BorderStrong
import com.example.ui.theme.ElevatedSurface
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.TabularMicroTextStyle
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary
import java.util.Locale

@Composable
fun AiPreferencesNoteCard(
    note: String,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    onOpenNoteDialog: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val hasNote = note.isNotBlank()
    InspectableContextCard(
        title = stringResource(R.string.ai_section_note),
        badgeText = if (hasNote) stringResource(R.string.ai_stat_note_set) else stringResource(R.string.ai_stat_note_empty),
        accentColor = if (hasNote) AccentIndigoLight else AccentAmber,
        icon = Icons.Outlined.EditNote,
        expanded = expanded,
        onToggleExpand = onToggleExpand,
        testTag = "ai_section_note_card",
        modifier = modifier,
    ) {
        if (hasNote) {
            Text(
                text = note,
                style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 21.sp),
                color = TextPrimary,
                modifier = Modifier.testTag("ai_note_preview_text"),
            )
        } else {
            Text(
                text = stringResource(R.string.ai_note_empty_hint),
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenNoteDialog)
                    .padding(vertical = 2.dp),
            )
        }
    }
}

@Composable
fun AiTodayHydrationCard(
    snapshot: AiContextSnapshot,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val openToday = snapshot.todayTasks.count { !it.isCompleted }
    val badge = "${String.format(Locale.US, "%.1f", snapshot.waterLitersConsumed)}L · ${openToday + snapshot.pendingTasks.size} open"
    InspectableContextCard(
        title = stringResource(R.string.ai_section_today),
        badgeText = badge,
        accentColor = AccentSky,
        icon = Icons.Outlined.Today,
        expanded = expanded,
        onToggleExpand = onToggleExpand,
        testTag = "ai_section_today_card",
        modifier = modifier,
    ) {
        ContextKeyValueLine(
            label = stringResource(R.string.ai_label_water),
            value = "${String.format(Locale.US, "%.1f", snapshot.waterLitersConsumed)} / ${String.format(Locale.US, "%.1f", snapshot.waterTargetLiters)} L (${snapshot.waterCheckedSlots}/6)",
            valueColor = if (snapshot.waterCheckedSlots >= 6) AccentEmerald else AccentSky,
        )

        Spacer(modifier = Modifier.height(8.dp))
        ContextSubheader(stringResource(R.string.ai_label_pending_tasks, snapshot.pendingTasks.size))
        if (snapshot.pendingTasks.isEmpty()) {
            ContextEmptyLine()
        } else {
            snapshot.pendingTasks.forEach { task ->
                ContextBulletLine(
                    text = "${task.title} (${task.dueDateKey})",
                    accentColor = AccentAmber,
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
        ContextSubheader(stringResource(R.string.ai_label_today_tasks, snapshot.todayTasks.size))
        if (snapshot.todayTasks.isEmpty()) {
            ContextEmptyLine()
        } else {
            snapshot.todayTasks.forEach { task ->
                val prefix = if (task.isCompleted) "✓ " else "• "
                ContextBulletLine(
                    text = "$prefix${task.title}",
                    accentColor = if (task.isCompleted) AccentEmerald else TextPrimary,
                )
            }
        }
    }
}

@Composable
fun AiAcademicsCard(
    snapshot: AiContextSnapshot,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val badge = "${snapshot.strictDeadlines.size} due · ${snapshot.selfPacedCourses.size} courses"
    InspectableContextCard(
        title = stringResource(R.string.ai_section_academics),
        badgeText = badge,
        accentColor = if (snapshot.strictDeadlines.any { it.isAlertActive }) AccentRose else AccentIndigoLight,
        icon = Icons.Outlined.School,
        expanded = expanded,
        onToggleExpand = onToggleExpand,
        testTag = "ai_section_academics_card",
        modifier = modifier,
    ) {
        ContextSubheader(stringResource(R.string.ai_label_deadlines, snapshot.strictDeadlines.size))
        if (snapshot.strictDeadlines.isEmpty()) {
            ContextEmptyLine()
        } else {
            snapshot.strictDeadlines.forEach { d ->
                val tag = if (d.courseCode.isNotBlank()) " [${d.courseCode}]" else ""
                ContextBulletLine(
                    text = "${d.title}$tag — ${d.countdownLabel} (${d.dueAtLabel})",
                    accentColor = if (d.isAlertActive) AccentRose else TextPrimary,
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
        ContextSubheader(stringResource(R.string.ai_label_courses, snapshot.selfPacedCourses.size))
        if (snapshot.selfPacedCourses.isEmpty()) {
            ContextEmptyLine()
        } else {
            snapshot.selfPacedCourses.forEach { c ->
                ContextBulletLine(
                    text = "${c.title} (${c.source}) — ${c.completedModules}/${c.totalModules} (${c.progressPercent}%), ${c.hoursLoggedLabel}",
                    accentColor = AccentSky,
                )
            }
        }
    }
}

@Composable
fun AiFitnessSleepCard(
    snapshot: AiContextSnapshot,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val splitLabel = snapshot.todayScheduledSplitName ?: stringResource(R.string.fitness_schedule_rest)
    val sleepLabel = snapshot.todaySleepHours?.let { String.format(Locale.US, "%.1fh", it) } ?: "—"
    InspectableContextCard(
        title = stringResource(R.string.ai_section_fitness),
        badgeText = "$splitLabel · Sleep $sleepLabel",
        accentColor = AccentEmerald,
        icon = Icons.Outlined.FitnessCenter,
        expanded = expanded,
        onToggleExpand = onToggleExpand,
        testTag = "ai_section_fitness_card",
        modifier = modifier,
    ) {
        ContextKeyValueLine(
            label = stringResource(R.string.ai_label_today_split),
            value = snapshot.todayScheduledSplitName ?: stringResource(R.string.today_rest_day_title),
            valueColor = if (snapshot.todayScheduledSplitName != null) AccentIndigoLight else AccentEmerald,
        )

        if (snapshot.weeklySchedule.isNotEmpty()) {
            Spacer(modifier = Modifier.height(6.dp))
            ContextSubheader(stringResource(R.string.ai_label_weekly_plan))
            Text(
                text = snapshot.weeklySchedule.joinToString(" · ") { day ->
                    val shortDay = day.weekdayName.take(3)
                    "$shortDay: ${day.splitName ?: "Rest"}"
                },
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
            )
        }

        Spacer(modifier = Modifier.height(8.dp))
        ContextSubheader(stringResource(R.string.ai_label_splits, snapshot.workoutSplits.size))
        if (snapshot.workoutSplits.isEmpty()) {
            ContextEmptyLine()
        } else {
            snapshot.workoutSplits.forEach { split ->
                val doneEx = split.exercises.count { it.sets > 0 && it.completedSets >= it.sets }
                val exSummary = if (split.exercises.isEmpty()) {
                    "No exercises"
                } else {
                    "$doneEx/${split.exercises.size} exercises done (${split.exercises.joinToString(", ") { it.name }})"
                }
                ContextBulletLine(
                    text = "${split.name} (${split.assignedDaysLabel}): $exSummary",
                    accentColor = if (split.isTodayScheduled) AccentEmerald else TextPrimary,
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
        ContextSubheader(stringResource(R.string.ai_label_sleep))
        val todaySleep = snapshot.todaySleepHours?.let { String.format(Locale.US, "%.1fh", it) } ?: "Unlogged"
        val avgSleep = snapshot.sleepSevenDayAverage?.let { String.format(Locale.US, "%.1fh", it) } ?: "—"
        ContextKeyValueLine(
            label = "Today / 7d Avg",
            value = "$todaySleep / $avgSleep (${snapshot.recentSleepLogs.size} logs)",
            valueColor = AccentAmber,
        )
    }
}

@Composable
fun AiVaultWishlistCard(
    snapshot: AiContextSnapshot,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val badge = "${snapshot.trophies.size} trophies · ${snapshot.wishlistItems.size} queued"
    InspectableContextCard(
        title = stringResource(R.string.ai_section_vault_wishlist),
        badgeText = badge,
        accentColor = AccentAmber,
        icon = Icons.Outlined.BookmarkBorder,
        expanded = expanded,
        onToggleExpand = onToggleExpand,
        testTag = "ai_section_vault_wishlist_card",
        modifier = modifier,
    ) {
        ContextSubheader(stringResource(R.string.ai_label_trophies, snapshot.trophies.size))
        if (snapshot.trophies.isEmpty()) {
            ContextEmptyLine()
        } else {
            snapshot.trophies.forEach { t ->
                ContextBulletLine(
                    text = "${t.title} · ${t.completedDateLabel}",
                    accentColor = AccentEmerald,
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
        ContextSubheader(stringResource(R.string.ai_label_wishlist, snapshot.wishlistItems.size))
        if (snapshot.wishlistItems.isEmpty()) {
            ContextEmptyLine()
        } else {
            snapshot.wishlistItems.forEach { w ->
                val linkTag = if (w.linkUrl.isNotBlank()) " · Link saved" else ""
                ContextBulletLine(
                    text = "${w.title} (${w.category.name.lowercase().replace('_', ' ')})$linkTag",
                    accentColor = AccentSky,
                )
            }
        }
    }
}

@Composable
fun AiPreferencesNoteDialog(
    draft: String,
    hasSavedNote: Boolean,
    onDraftChange: (String) -> Unit,
    onClear: () -> Unit,
    onDismiss: () -> Unit,
    onSave: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ElevatedSurface,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = stringResource(R.string.ai_note_dialog_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary,
                )
                Text(
                    text = stringResource(R.string.ai_note_dialog_subtitle),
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
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = draft,
                    onValueChange = onDraftChange,
                    placeholder = {
                        Text(
                            text = stringResource(R.string.ai_note_field_placeholder),
                            style = MaterialTheme.typography.bodySmall,
                            color = TextTertiary,
                        )
                    },
                    singleLine = false,
                    minLines = 7,
                    maxLines = 14,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(lineHeight = 20.sp),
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
                        .testTag("ai_note_input"),
                )

                if (hasSavedNote || draft.isNotBlank()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                    ) {
                        TextButton(
                            onClick = onClear,
                            modifier = Modifier.testTag("ai_note_clear_button"),
                        ) {
                            Text(
                                text = stringResource(R.string.ai_note_clear),
                                style = MaterialTheme.typography.labelMedium,
                                color = AccentRose,
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            OutlinedButton(
                onClick = onSave,
                shape = RoundedCornerShape(9.dp),
                border = BorderStroke(1.dp, AccentIndigo),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = AccentIndigoMuted,
                    contentColor = TextPrimary,
                ),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("ai_note_save_button"),
            ) {
                Text(stringResource(R.string.ai_note_save))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Text(stringResource(R.string.action_cancel), color = TextSecondary)
            }
        },
    )
}

@Composable
private fun InspectableContextCard(
    title: String,
    badgeText: String,
    accentColor: Color,
    icon: ImageVector,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val cardShape = RoundedCornerShape(14.dp)
    val interaction = remember { MutableInteractionSource() }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(ElevatedSurface)
            .border(1.dp, BorderHairline, cardShape)
            .animateContentSize(
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow,
                ),
            )
            .testTag(testTag),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .clickable(
                    interactionSource = interaction,
                    indication = ripple(bounded = true, color = accentColor),
                    onClick = onToggleExpand,
                )
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f),
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(accentColor),
                )
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(accentColor.copy(alpha = 0.14f))
                        .border(1.dp, accentColor.copy(alpha = 0.35f), RoundedCornerShape(6.dp))
                        .padding(horizontal = 7.dp, vertical = 2.dp),
                ) {
                    Text(
                        text = badgeText,
                        style = TabularMicroTextStyle.copy(fontSize = 10.sp),
                        color = accentColor,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = null,
                    tint = TextSecondary,
                    modifier = Modifier.size(18.dp),
                )
            }
        }

        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically(tween(240, easing = FastOutSlowInEasing)) +
                fadeIn(tween(220, easing = FastOutSlowInEasing)),
            exit = shrinkVertically(tween(220, easing = FastOutSlowInEasing)) +
                fadeOut(tween(180, easing = FastOutSlowInEasing)),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                HorizontalDivider(thickness = 1.dp, color = BorderHairline)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    content = content,
                )
            }
        }
    }
}

@Composable
private fun ContextSubheader(label: String) {
    Text(
        text = label,
        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
        color = TextTertiary,
        modifier = Modifier.padding(bottom = 4.dp),
    )
}

@Composable
private fun ContextKeyValueLine(
    label: String,
    value: String,
    valueColor: Color,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary,
        )
        Text(
            text = value,
            style = TabularMicroTextStyle.copy(fontSize = 11.sp),
            color = valueColor,
        )
    }
}

@Composable
private fun ContextBulletLine(
    text: String,
    accentColor: Color,
) {
    Text(
        text = "• $text",
        style = MaterialTheme.typography.bodySmall,
        color = accentColor,
        modifier = Modifier.padding(vertical = 2.dp),
    )
}

@Composable
private fun ContextEmptyLine() {
    Text(
        text = stringResource(R.string.ai_none_recorded),
        style = MaterialTheme.typography.bodySmall,
        color = TextTertiary,
    )
}
