package com.example.ui.today

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Composable
fun TodayScreen(
    viewModel: TodayViewModel,
    contentPadding: PaddingValues,
    onOpenFitness: () -> Unit,
    onOpenRecovery: () -> Unit,
    onOpenAcademics: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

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
                    dateReadout = uiState.dateReadout,
                    completionPercent = uiState.completionPercent,
                    completionFraction = uiState.completionFraction,
                )
            }

            item(key = "fitness_recovery_telemetry_row") {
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
                        TodayRecoverySummaryCard(
                            sleepSummary = uiState.sleepSummary,
                            onClick = onOpenRecovery,
                            modifier = Modifier.weight(1f),
                        )
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        uiState.activeSplitSummary?.let { splitSummary ->
                            ActiveSplitSummaryCard(
                                summary = splitSummary,
                                onClick = onOpenFitness,
                            )
                        }
                        TodayRecoverySummaryCard(
                            sleepSummary = uiState.sleepSummary,
                            onClick = onOpenRecovery,
                        )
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
    }
}
