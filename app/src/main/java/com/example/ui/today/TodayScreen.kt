package com.example.ui.today

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.max
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.ui.theme.AccentIndigoLight
import com.example.ui.theme.BorderStrong
import com.example.ui.theme.ElevatedSurface
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun TodayScreen(
    viewModel: TodayViewModel,
    contentPadding: PaddingValues,
    onOpenMenu: () -> Unit,
    onOpenFitness: () -> Unit,
    onOpenSleep: () -> Unit,
    onOpenAcademics: () -> Unit,
    onOpenRecycleBin: () -> Unit,
    onOpenWishlist: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    LaunchedEffect(viewModel) {
        viewModel.feedbackEvents.collect { event ->
            when (event) {
                is TodayFeedbackEvent.TaskMovedToBin -> {
                    val result = snackbarHostState.showSnackbar(
                        message = context.getString(R.string.feedback_moved_to_bin, event.title),
                        actionLabel = context.getString(R.string.action_view_bin),
                        duration = SnackbarDuration.Short,
                    )
                    if (result == SnackbarResult.ActionPerformed) {
                        onOpenRecycleBin()
                    }
                }

                is TodayFeedbackEvent.BackupExported -> {
                    snackbarHostState.showSnackbar(
                        message = context.getString(R.string.feedback_backup_exported, event.totalRecords),
                        duration = SnackbarDuration.Short,
                    )
                }

                is TodayFeedbackEvent.BackupImported -> {
                    snackbarHostState.showSnackbar(
                        message = context.getString(R.string.feedback_backup_imported, event.totalRecords),
                        duration = SnackbarDuration.Short,
                    )
                }

                is TodayFeedbackEvent.BackupError -> {
                    snackbarHostState.showSnackbar(
                        message = event.message,
                        duration = SnackbarDuration.Long,
                    )
                }
            }
        }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isTabletWidth = maxWidth >= 600.dp
        val horizontalPad = if (isTabletWidth) 24.dp else 16.dp
        val visibleSplitSummary = uiState.activeSplitSummary?.takeUnless { it.isSessionComplete || it.isRestDay }
        val showSleepCard = !uiState.sleepSummary.isLogged
        val hasAnyTelemetryCard = visibleSplitSummary != null || showSleepCard
        val density = LocalDensity.current
        val imeBottom = with(density) { WindowInsets.ime.getBottom(this).toDp() }
        val bottomClearance = max(contentPadding.calculateBottomPadding() + 20.dp, imeBottom + 16.dp)

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = horizontalPad,
                end = horizontalPad,
                top = contentPadding.calculateTopPadding() + 12.dp,
                bottom = bottomClearance,
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item(key = "today_header") {
                TodayHeader(
                    wishlistCount = uiState.wishlistCount,
                    onMenuClick = onOpenMenu,
                    onWishlistClick = onOpenWishlist,
                )
            }

            if (uiState.isBackupBusy) {
                item(key = "backup_progress") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .animateItem(),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.backup_in_progress_label),
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary,
                        )
                        LinearProgressIndicator(
                            modifier = Modifier.fillMaxWidth(),
                            color = AccentIndigoLight,
                            trackColor = ElevatedSurface,
                        )
                    }
                }
            }

            if (hasAnyTelemetryCard) {
                item(key = "fitness_sleep_telemetry_row") {
                    if (isTabletWidth) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .animateItem(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            visibleSplitSummary?.let { splitSummary ->
                                ActiveSplitSummaryCard(
                                    summary = splitSummary,
                                    onClick = onOpenFitness,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            if (showSleepCard) {
                                TodaySleepSummaryCard(
                                    sleepSummary = uiState.sleepSummary,
                                    onClick = onOpenSleep,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    } else {
                        Column(
                            modifier = Modifier.animateItem(),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            AnimatedVisibility(
                                visible = visibleSplitSummary != null,
                                enter = expandVertically(tween(280, easing = FastOutSlowInEasing)) +
                                    fadeIn(tween(260, easing = FastOutSlowInEasing)),
                                exit = shrinkVertically(tween(260, easing = FastOutSlowInEasing)) +
                                    fadeOut(tween(200, easing = FastOutSlowInEasing)),
                            ) {
                                visibleSplitSummary?.let { splitSummary ->
                                    ActiveSplitSummaryCard(
                                        summary = splitSummary,
                                        onClick = onOpenFitness,
                                    )
                                }
                            }
                            AnimatedVisibility(
                                visible = showSleepCard,
                                enter = expandVertically(tween(280, easing = FastOutSlowInEasing)) +
                                    fadeIn(tween(260, easing = FastOutSlowInEasing)),
                                exit = shrinkVertically(tween(260, easing = FastOutSlowInEasing)) +
                                    fadeOut(tween(200, easing = FastOutSlowInEasing)),
                            ) {
                                TodaySleepSummaryCard(
                                    sleepSummary = uiState.sleepSummary,
                                    onClick = onOpenSleep,
                                )
                            }
                        }
                    }
                }
            }

            if (uiState.isWaterTrackerEnabled) {
                item(key = "water_tracker") {
                    WaterTrackerCard(
                        checkedMask = uiState.waterCheckedMask,
                        onToggleSlot = viewModel::toggleWaterSlot,
                        modifier = Modifier.animateItem(),
                    )
                }
            }

            if (isTabletWidth && uiState.activeAlerts.isNotEmpty()) {
                item(key = "tablet_two_column_body") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .animateItem(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        Column(modifier = Modifier.weight(0.95f)) {
                            CriticalDeadlineBanner(
                                alerts = uiState.activeAlerts,
                                isCollapsed = uiState.isDeadlineCollapsed,
                                onToggleCollapse = viewModel::toggleDeadlineBanner,
                                onOpenAcademics = onOpenAcademics,
                            )
                        }
                        Column(modifier = Modifier.weight(1.25f)) {
                            DailyTasksCard(
                                pendingTasks = uiState.pendingTasks,
                                todayTasks = uiState.todayTasks,
                                isAddingTask = uiState.isAddingTask,
                                newTaskDraft = uiState.newTaskDraft,
                                onToggleTask = viewModel::toggleTask,
                                onEditTask = viewModel::openEditTaskModal,
                                onDeleteTask = viewModel::deleteTask,
                                onSetAddingTask = viewModel::setAddingTask,
                                onTaskDraftChanged = viewModel::updateTaskDraft,
                                onSubmitNewTask = viewModel::submitNewTask,
                            )
                        }
                    }
                }
            } else {
                if (uiState.activeAlerts.isNotEmpty()) {
                    item(key = "critical_deadline") {
                        CriticalDeadlineBanner(
                            alerts = uiState.activeAlerts,
                            isCollapsed = uiState.isDeadlineCollapsed,
                            onToggleCollapse = viewModel::toggleDeadlineBanner,
                            onOpenAcademics = onOpenAcademics,
                            modifier = Modifier.animateItem(),
                        )
                    }
                }

                item(key = "daily_tasks") {
                    DailyTasksCard(
                        pendingTasks = uiState.pendingTasks,
                        todayTasks = uiState.todayTasks,
                        isAddingTask = uiState.isAddingTask,
                        newTaskDraft = uiState.newTaskDraft,
                        onToggleTask = viewModel::toggleTask,
                        onEditTask = viewModel::openEditTaskModal,
                        onDeleteTask = viewModel::deleteTask,
                        onSetAddingTask = viewModel::setAddingTask,
                        onTaskDraftChanged = viewModel::updateTaskDraft,
                        onSubmitNewTask = viewModel::submitNewTask,
                        modifier = Modifier.animateItem(),
                    )
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(
                    start = horizontalPad,
                    end = horizontalPad,
                    bottom = contentPadding.calculateBottomPadding() + 12.dp,
                ),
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

        uiState.pendingBackupImport?.let { preview ->
            BackupImportConfirmationDialog(
                preview = preview,
                onConfirm = viewModel::confirmPendingBackupImport,
                onDismiss = viewModel::dismissPendingBackupImport,
            )
        }

        uiState.editTaskModal?.let { modal ->
            EditTaskDialog(
                modal = modal,
                onTitleChanged = viewModel::updateEditTaskTitle,
                onDateKeyChanged = viewModel::updateEditTaskDateKey,
                onConfirm = viewModel::submitEditTask,
                onDismiss = viewModel::closeEditTaskModal,
            )
        }
    }
}
