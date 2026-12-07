package com.example.ui.vault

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.ui.theme.AccentAmber
import com.example.ui.theme.AccentEmerald
import com.example.ui.theme.AccentIndigo
import com.example.ui.theme.AccentIndigoLight
import com.example.ui.theme.AccentSky
import com.example.ui.theme.BorderHairline
import com.example.ui.theme.BorderStrong
import com.example.ui.theme.ElevatedSurface
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.TabularMetricTextStyle
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextTertiary

@Composable
fun VaultGoalsScreen(
    viewModel: VaultGoalsViewModel,
    contentPadding: PaddingValues,
    onOpenRecycleBin: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    LaunchedEffect(viewModel) {
        viewModel.feedbackEvents.collect { event ->
            when (event) {
                is VaultFeedbackEvent.ItemMovedToBin -> {
                    val result = snackbarHostState.showSnackbar(
                        message = context.getString(R.string.feedback_moved_to_bin, event.title),
                        actionLabel = context.getString(R.string.action_view_bin),
                        duration = SnackbarDuration.Short,
                    )
                    if (result == SnackbarResult.ActionPerformed) {
                        onOpenRecycleBin()
                    }
                }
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
                    text = stringResource(R.string.tab_vault_goals),
                    style = MaterialTheme.typography.headlineMedium,
                    color = TextPrimary,
                    modifier = Modifier.testTag("vault_goals_header_title"),
                )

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
                            onClick = viewModel::openAddMilestoneModal,
                        )
                        .testTag("vault_goals_primary_action"),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = stringResource(R.string.cd_log_milestone),
                        tint = TextPrimary,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            VaultSummaryStrip(
                uiState = uiState,
                modifier = Modifier.padding(horizontal = horizontalPad),
            )

            Spacer(modifier = Modifier.height(14.dp))

            TrophyRoomSection(
                trophies = uiState.trophies,
                isTabletWidth = isTabletWidth,
                horizontalPad = horizontalPad,
                onEditTrophy = viewModel::openEditMilestoneModal,
                onDeleteTrophy = viewModel::deleteTrophy,
                modifier = Modifier.weight(1f),
            )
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
                action = {
                    data.visuals.actionLabel?.let { actionLabel ->
                        TextButton(onClick = { data.performAction() }) {
                            Text(
                                text = actionLabel,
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

    if (uiState.addMilestoneModal.isOpen) {
        AddMilestoneSheet(
            modalState = uiState.addMilestoneModal,
            onTitleChange = viewModel::updateMilestoneTitle,
            onCategoryChange = viewModel::updateMilestoneCategory,
            onDateSelected = viewModel::updateMilestoneDateMillis,
            onNotesChange = viewModel::updateMilestoneNotes,
            onDismiss = viewModel::closeAddMilestoneModal,
            onSubmit = viewModel::submitMilestone,
        )
    }
}

@Composable
private fun VaultSummaryStrip(
    uiState: VaultGoalsUiState,
    modifier: Modifier = Modifier,
) {
    val stripBrush = remember {
        Brush.linearGradient(
            colors = listOf(Color(0xFF17171D), ElevatedSurface),
        )
    }

    val total = uiState.trophies.size
    val autoCount = uiState.trophies.count { it.isAutomated }
    val manualCount = total - autoCount

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(stripBrush)
            .border(1.dp, BorderHairline, RoundedCornerShape(10.dp))
            .padding(horizontal = 12.dp, vertical = 9.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        VaultStatCell(
            label = stringResource(R.string.vault_stat_trophies),
            value = total.toString(),
            valueColor = AccentAmber,
        )
        VaultStatCell(
            label = stringResource(R.string.vault_stat_automated),
            value = autoCount.toString(),
            valueColor = AccentEmerald,
        )
        VaultStatCell(
            label = stringResource(R.string.vault_stat_manual),
            value = manualCount.toString(),
            valueColor = AccentSky,
        )
    }
}

@Composable
private fun VaultStatCell(
    label: String,
    value: String,
    valueColor: Color,
) {
    Column(horizontalAlignment = Alignment.Start) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
            color = TextTertiary,
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            style = TabularMetricTextStyle.copy(fontSize = 13.sp),
            color = valueColor,
        )
    }
}
