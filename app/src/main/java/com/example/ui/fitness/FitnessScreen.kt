package com.example.ui.fitness

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.local.WorkoutSplitEntity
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
import com.example.ui.theme.SubtleSurface
import com.example.ui.theme.TabularMicroTextStyle
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun FitnessScreen(
    viewModel: FitnessViewModel,
    contentPadding: PaddingValues,
    onOpenRecycleBin: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    var splitToDelete by remember { mutableStateOf<WorkoutSplitEntity?>(null) }

    LaunchedEffect(viewModel) {
        viewModel.feedbackEvents.collect { event ->
            val (msg, actionLabel) = when (event) {
                is FitnessFeedbackEvent.SleepLogged ->
                    context.getString(R.string.feedback_sleep_logged, event.hoursLabel) to null
                is FitnessFeedbackEvent.SplitDeleted ->
                    context.getString(R.string.feedback_moved_to_bin, event.name) to
                        context.getString(R.string.action_view_bin)
                is FitnessFeedbackEvent.CannotDeleteLastSplit ->
                    context.getString(R.string.fitness_last_split_guard) to null
                is FitnessFeedbackEvent.ExerciseMovedToBin ->
                    context.getString(R.string.feedback_moved_to_bin, event.name) to
                        context.getString(R.string.action_view_bin)
            }
            val result = snackbarHostState.showSnackbar(
                message = msg,
                actionLabel = actionLabel,
                duration = SnackbarDuration.Short,
            )
            if (result == SnackbarResult.ActionPerformed) {
                onOpenRecycleBin()
            }
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .padding(
                top = contentPadding.calculateTopPadding() + 12.dp,
                bottom = contentPadding.calculateBottomPadding(),
            ),
    ) {
        val isTabletWidth = maxWidth >= 600.dp
        val horizontalPad = if (isTabletWidth) 24.dp else 16.dp

        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .padding(horizontal = horizontalPad),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.tab_fitness),
                    style = MaterialTheme.typography.headlineMedium,
                    color = TextPrimary,
                    modifier = Modifier.testTag("fitness_header_title"),
                )

                AnimatedVisibility(
                    visible = uiState.activeSubTab == FitnessSubTab.WORKOUT,
                    enter = fadeIn(tween(240, easing = FastOutSlowInEasing)),
                    exit = fadeOut(tween(180, easing = FastOutSlowInEasing)),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        val todaySplitName = uiState.scheduledTodaySplitName
                        val badgeText = if (todaySplitName != null) {
                            stringResource(R.string.fitness_schedule_today_badge, todaySplitName.uppercase())
                        } else {
                            stringResource(R.string.fitness_schedule_rest_today)
                        }
                        val badgeColor = if (todaySplitName != null) AccentIndigoLight else AccentEmerald
                        val badgeBg = if (todaySplitName != null) AccentIndigoMuted else AccentEmeraldMuted
                        Box(
                            modifier = Modifier
                                .weight(1f, fill = false)
                                .clip(RoundedCornerShape(8.dp))
                                .background(badgeBg)
                                .border(1.dp, badgeColor.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                        ) {
                            Text(
                                text = badgeText,
                                style = TabularMicroTextStyle.copy(fontSize = 11.sp),
                                color = badgeColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }

                        OutlinedButton(
                            onClick = viewModel::openPlanDialog,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, BorderStrong),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = ObsidianBackground,
                                contentColor = TextPrimary,
                            ),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("open_plan_dialog_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.DateRange,
                                contentDescription = null,
                                tint = AccentIndigoLight,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.fitness_plan_button),
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            FitnessSubTabSwitcher(
                activeTab = uiState.activeSubTab,
                onSelectTab = viewModel::selectSubTab,
                modifier = Modifier.padding(horizontal = horizontalPad),
            )

            Spacer(modifier = Modifier.height(14.dp))

            AnimatedContent(
                targetState = uiState.activeSubTab,
                transitionSpec = {
                    (fadeIn(tween(260, easing = FastOutSlowInEasing)) +
                        scaleIn(initialScale = 0.985f, animationSpec = tween(260, easing = FastOutSlowInEasing)))
                        .togetherWith(fadeOut(tween(180, easing = FastOutSlowInEasing)))
                },
                modifier = Modifier.weight(1f),
                label = "fitness_subtab_content",
            ) { subTab ->
                when (subTab) {
                    FitnessSubTab.WORKOUT -> {
                        WorkoutSection(
                            splits = uiState.splits,
                            activeSplitId = uiState.activeSplitId,
                            scheduledTodaySplitId = uiState.scheduledTodaySplitId,
                            exercises = uiState.exercises,
                            isTabletWidth = isTabletWidth,
                            horizontalPad = horizontalPad,
                            onSelectSplit = viewModel::selectSplit,
                            onEditSplit = viewModel::openEditSplitDialog,
                            onOpenAddSplit = viewModel::openAddSplitDialog,
                            onOpenAddExercise = viewModel::openAddExerciseModal,
                            onEditExercise = viewModel::openEditExerciseModal,
                            onResetSets = viewModel::resetActiveSplitSets,
                            onToggleSet = viewModel::toggleExerciseSet,
                            onDeleteExercise = viewModel::deleteExercise,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }

                    FitnessSubTab.SLEEP -> {
                        SleepSection(
                            draftHours = uiState.sleepDraftHours,
                            selectedDateLabel = uiState.selectedSleepDateLabel,
                            selectedDayLogged = uiState.selectedSleepLogged,
                            last7Days = uiState.sleepLast7Days,
                            averageLabel = uiState.sleepAverageLabel,
                            isTabletWidth = isTabletWidth,
                            horizontalPad = horizontalPad,
                            onSelectSleepDate = viewModel::selectSleepDate,
                            onStepHours = viewModel::stepSleepHours,
                            onSelectPresetHours = viewModel::setSleepHours,
                            onSaveSleep = viewModel::saveTodaySleep,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = horizontalPad, vertical = 12.dp),
        ) { data ->
            Snackbar(
                containerColor = ElevatedSurface,
                contentColor = TextPrimary,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.border(1.dp, BorderStrong, RoundedCornerShape(10.dp)),
                action = data.visuals.actionLabel?.let { label ->
                    {
                        TextButton(onClick = { data.performAction() }) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                color = AccentIndigoLight,
                            )
                        }
                    }
                },
            ) {
                Text(
                    text = data.visuals.message,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextPrimary,
                )
            }
        }
    }

    if (uiState.isAddSplitDialogOpen) {
        AddSplitDialog(
            nameDraft = uiState.newSplitNameDraft,
            selectedDaysMask = uiState.newSplitDaysMask,
            onNameChange = viewModel::updateNewSplitName,
            onToggleDay = viewModel::toggleNewSplitDay,
            onDismiss = viewModel::closeAddSplitDialog,
            onConfirm = viewModel::submitNewSplit,
        )
    }

    uiState.editingSplitId?.let { editingId ->
        val targetSplit = uiState.splits.firstOrNull { it.id == editingId }
        if (targetSplit != null) {
            EditSplitDialog(
                nameDraft = uiState.editSplitNameDraft,
                selectedDaysMask = uiState.editSplitDaysMask,
                onNameChange = viewModel::updateEditSplitName,
                onToggleDay = viewModel::toggleEditSplitDay,
                onRequestDelete = {
                    if (uiState.splits.size <= 1) {
                        viewModel.deleteSplit(targetSplit.id)
                    } else {
                        viewModel.closeEditSplitDialog()
                        splitToDelete = targetSplit
                    }
                },
                onDismiss = viewModel::closeEditSplitDialog,
                onConfirm = viewModel::submitEditSplit,
            )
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
                OutlinedButton(
                    onClick = {
                        viewModel.deleteSplit(pendingSplit.id)
                        splitToDelete = null
                    },
                    shape = RoundedCornerShape(9.dp),
                    border = BorderStroke(1.dp, AccentRose.copy(alpha = 0.7f)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = ObsidianBackground,
                        contentColor = AccentRose,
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

    if (uiState.isPlanDialogOpen) {
        PlanSplitsDialog(
            splits = uiState.splits,
            todayWeekdayIndex = uiState.todayWeekdayIndex,
            onAssignDay = viewModel::assignDayToSplit,
            onDismiss = viewModel::closePlanDialog,
        )
    }

    if (uiState.addExerciseModal.isOpen) {
        AddExerciseSheet(
            modalState = uiState.addExerciseModal,
            onNameChange = viewModel::updateExerciseName,
            onSetsChange = viewModel::updateExerciseSets,
            onRepsChange = viewModel::updateExerciseReps,
            onWeightChange = viewModel::updateExerciseWeight,
            onDismiss = viewModel::closeAddExerciseModal,
            onSubmit = viewModel::submitNewExercise,
        )
    }
}

@Composable
private fun FitnessSubTabSwitcher(
    activeTab: FitnessSubTab,
    onSelectTab: (FitnessSubTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(ElevatedSurface)
            .border(1.dp, BorderHairline, RoundedCornerShape(10.dp))
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        val tabs = listOf(
            Triple(FitnessSubTab.WORKOUT, R.string.fitness_tab_workout, "fitness_tab_workout"),
            Triple(FitnessSubTab.SLEEP, R.string.fitness_tab_sleep, "fitness_tab_sleep"),
        )
        tabs.forEach { (tab, labelRes, tag) ->
            val selected = activeTab == tab
            val bgColor by animateColorAsState(
                targetValue = if (selected) SubtleSurface else ObsidianBackground.copy(alpha = 0f),
                label = "fitness_tab_bg",
            )
            val textColor by animateColorAsState(
                targetValue = if (selected) TextPrimary else TextSecondary,
                label = "fitness_tab_text",
            )
            val interaction = remember { MutableInteractionSource() }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(bgColor)
                    .then(
                        if (selected) {
                            Modifier
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(
                                            AccentIndigoMuted,
                                            SubtleSurface.copy(alpha = 0.85f),
                                        ),
                                    ),
                                )
                                .border(1.dp, AccentIndigo.copy(alpha = 0.65f), RoundedCornerShape(8.dp))
                        } else {
                            Modifier
                        },
                    )
                    .clickable(
                        interactionSource = interaction,
                        indication = ripple(bounded = true, color = AccentIndigo),
                        onClick = { onSelectTab(tab) },
                    )
                    .padding(horizontal = 4.dp, vertical = 10.dp)
                    .testTag(tag),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(labelRes),
                    style = MaterialTheme.typography.labelMedium.copy(fontSize = 11.sp),
                    color = textColor,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
