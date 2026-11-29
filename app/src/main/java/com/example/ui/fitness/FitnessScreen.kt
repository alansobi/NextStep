package com.example.ui.fitness

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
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
import com.example.ui.theme.AccentIndigo
import com.example.ui.theme.AccentIndigoLight
import com.example.ui.theme.AccentIndigoMuted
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
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    LaunchedEffect(viewModel) {
        viewModel.feedbackEvents.collect { event ->
            val msg = when (event) {
                is FitnessFeedbackEvent.SleepLogged ->
                    context.getString(R.string.feedback_sleep_logged, event.hoursLabel)
                is FitnessFeedbackEvent.PinUpdated ->
                    context.getString(R.string.feedback_pin_updated)
                is FitnessFeedbackEvent.SplitDeleted ->
                    context.getString(R.string.feedback_split_deleted, event.name)
            }
            snackbarHostState.showSnackbar(
                message = msg,
                duration = SnackbarDuration.Short,
            )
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

                if (uiState.activeSplitName.isNotEmpty() && uiState.activeSubTab == FitnessSubTab.WORKOUT) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(AccentIndigoMuted)
                            .border(1.dp, AccentIndigo.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                    ) {
                        Text(
                            text = uiState.activeSplitName.uppercase(),
                            style = TabularMicroTextStyle.copy(fontSize = 11.sp),
                            color = AccentIndigoLight,
                        )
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
                    fadeIn(tween(180)) togetherWith fadeOut(tween(140))
                },
                modifier = Modifier.weight(1f),
                label = "fitness_subtab_content",
            ) { subTab ->
                when (subTab) {
                    FitnessSubTab.WORKOUT -> {
                        WorkoutSection(
                            splits = uiState.splits,
                            activeSplitId = uiState.activeSplitId,
                            exercises = uiState.exercises,
                            isTabletWidth = isTabletWidth,
                            horizontalPad = horizontalPad,
                            onSelectSplit = viewModel::selectSplit,
                            onOpenAddSplit = viewModel::openAddSplitDialog,
                            onDeleteSplit = viewModel::deleteSplit,
                            onOpenAddExercise = viewModel::openAddExerciseModal,
                            onResetSets = viewModel::resetActiveSplitSets,
                            onToggleSet = viewModel::toggleExerciseSet,
                            onDeleteExercise = viewModel::deleteExercise,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }

                    FitnessSubTab.RECOVERY -> {
                        RecoverySection(
                            draftHours = uiState.sleepDraftHours,
                            todayLogged = uiState.sleepTodayLogged,
                            last7Days = uiState.sleepLast7Days,
                            averageLabel = uiState.sleepAverageLabel,
                            isTabletWidth = isTabletWidth,
                            horizontalPad = horizontalPad,
                            onStepHours = viewModel::stepSleepHours,
                            onSelectPresetHours = viewModel::setSleepHours,
                            onSaveSleep = viewModel::saveTodaySleep,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }

                    FitnessSubTab.PHYSIQUE_VAULT -> {
                        PhysiqueVaultSection(
                            uiState = uiState,
                            isTabletWidth = isTabletWidth,
                            horizontalPad = horizontalPad,
                            onAppendPinDigit = viewModel::appendPinDigit,
                            onBackspacePin = viewModel::backspacePinDigit,
                            onLockVault = viewModel::lockVault,
                            onOpenUpdatePin = viewModel::openUpdatePinDialog,
                            onCloseUpdatePin = viewModel::closeUpdatePinDialog,
                            onNewPinDraftChange = viewModel::updateNewPinDraft,
                            onSubmitNewPin = viewModel::submitNewPin,
                            onToggleCompareMode = viewModel::toggleCompareMode,
                            onSelectLeftCompare = viewModel::selectLeftCompareEntry,
                            onSelectRightCompare = viewModel::selectRightCompareEntry,
                            onOpenAddPhoto = viewModel::openAddVaultPhotoModal,
                            onCloseAddPhoto = viewModel::closeAddVaultPhotoModal,
                            onPhotoDataUrlReady = viewModel::updateVaultPhotoDataUrl,
                            onPhotoDateSelected = viewModel::updateVaultPhotoDateMillis,
                            onWeightDraftChange = viewModel::updateVaultWeightDraft,
                            onNotesDraftChange = viewModel::updateVaultNotesDraft,
                            onSubmitVaultPhoto = viewModel::submitVaultPhotoEntry,
                            onDeletePhysiqueEntry = viewModel::deletePhysiqueEntry,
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
            onNameChange = viewModel::updateNewSplitName,
            onDismiss = viewModel::closeAddSplitDialog,
            onConfirm = viewModel::submitNewSplit,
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
            Triple(FitnessSubTab.RECOVERY, R.string.fitness_tab_recovery, "fitness_tab_recovery"),
            Triple(FitnessSubTab.PHYSIQUE_VAULT, R.string.fitness_tab_vault, "fitness_tab_vault"),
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
                    .padding(horizontal = 6.dp, vertical = 10.dp)
                    .testTag(tag),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(labelRes),
                    style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp),
                    color = textColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
