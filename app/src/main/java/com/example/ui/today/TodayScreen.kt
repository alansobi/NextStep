package com.example.ui.today

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.ui.theme.AccentIndigoLight
import com.example.ui.theme.BorderStrong
import com.example.ui.theme.ElevatedSurface
import com.example.ui.theme.TextPrimary

@Composable
fun TodayScreen(
    viewModel: TodayViewModel,
    contentPadding: PaddingValues,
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
                is TodayFeedbackEvent.HabitMovedToBin -> {
                    val result = snackbarHostState.showSnackbar(
                        message = context.getString(R.string.feedback_moved_to_bin, event.title),
                        actionLabel = context.getString(R.string.action_view_bin),
                        duration = SnackbarDuration.Short,
                    )
                    if (result == SnackbarResult.ActionPerformed) {
                        onOpenRecycleBin()
                    }
                }

                is TodayFeedbackEvent.AiPlaceholderTapped -> {
                    snackbarHostState.showSnackbar(
                        message = context.getString(R.string.feedback_ai_coming_soon),
                        duration = SnackbarDuration.Short,
                    )
                }
            }
        }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isTabletWidth = maxWidth >= 600.dp
        val horizontalPad = if (isTabletWidth) 24.dp else 16.dp

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = horizontalPad,
                end = horizontalPad,
                top = contentPadding.calculateTopPadding() + 12.dp,
                bottom = contentPadding.calculateBottomPadding() + 20.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item(key = "today_header") {
                TodayHeader(
                    completionPercent = uiState.completionPercent,
                    completionFraction = uiState.completionFraction,
                    wishlistCount = uiState.wishlistCount,
                    onAiClick = viewModel::onAiPlaceholderClick,
                    onWishlistClick = onOpenWishlist,
                )
            }

            item(key = "fitness_sleep_telemetry_row") {
                if (isTabletWidth) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        uiState.activeSplitSummary?.let { splitSummary ->
                            ActiveSplitSummaryCard(
                                summary = splitSummary,
                                onClick = onOpenFitness,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        if (!uiState.sleepSummary.isLogged) {
                            TodaySleepSummaryCard(
                                sleepSummary = uiState.sleepSummary,
                                onClick = onOpenSleep,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        uiState.activeSplitSummary?.let { splitSummary ->
                            ActiveSplitSummaryCard(
                                summary = splitSummary,
                                onClick = onOpenFitness,
                            )
                        }
                        AnimatedVisibility(
                            visible = !uiState.sleepSummary.isLogged,
                            enter = expandVertically() + fadeIn(),
                            exit = shrinkVertically() + fadeOut(),
                        ) {
                            TodaySleepSummaryCard(
                                sleepSummary = uiState.sleepSummary,
                                onClick = onOpenSleep,
                            )
                        }
                    }
                }
            }

            if (isTabletWidth && uiState.activeAlerts.isNotEmpty()) {
                item(key = "tablet_two_column_body") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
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
                            DailyProtocolCard(
                                habits = uiState.habits,
                                completedCount = uiState.completedCount,
                                totalCount = uiState.totalCount,
                                isAddingHabit = uiState.isAddingHabit,
                                newHabitDraft = uiState.newHabitDraft,
                                onToggleHabit = viewModel::toggleHabit,
                                onDeleteHabit = viewModel::deleteHabit,
                                onSetAddingHabit = viewModel::setAddingHabit,
                                onHabitDraftChanged = viewModel::updateHabitDraft,
                                onSubmitNewHabit = viewModel::submitNewHabit,
                                onResetCycle = viewModel::resetHabitCycle,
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
                        )
                    }
                }

                item(key = "daily_protocol") {
                    DailyProtocolCard(
                        habits = uiState.habits,
                        completedCount = uiState.completedCount,
                        totalCount = uiState.totalCount,
                        isAddingHabit = uiState.isAddingHabit,
                        newHabitDraft = uiState.newHabitDraft,
                        onToggleHabit = viewModel::toggleHabit,
                        onDeleteHabit = viewModel::deleteHabit,
                        onSetAddingHabit = viewModel::setAddingHabit,
                        onHabitDraftChanged = viewModel::updateHabitDraft,
                        onSubmitNewHabit = viewModel::submitNewHabit,
                        onResetCycle = viewModel::resetHabitCycle,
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
    }
}
