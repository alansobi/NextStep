package com.example.ui.today

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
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
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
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

        if (uiState.activeAlerts.isNotEmpty()) {
            item(key = "critical_deadline") {
                CriticalDeadlineBanner(
                    alerts = uiState.activeAlerts,
                    isCollapsed = uiState.isDeadlineCollapsed,
                    onToggleCollapse = viewModel::toggleDeadlineBanner,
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
