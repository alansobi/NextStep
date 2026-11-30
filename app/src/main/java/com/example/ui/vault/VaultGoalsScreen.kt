package com.example.ui.vault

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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import com.example.ui.theme.AccentIndigoMuted
import com.example.ui.theme.AccentSky
import com.example.ui.theme.BorderHairline
import com.example.ui.theme.BorderStrong
import com.example.ui.theme.ElevatedSurface
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.SubtleSurface
import com.example.ui.theme.TabularMetricTextStyle
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary

@Composable
fun VaultGoalsScreen(
    viewModel: VaultGoalsViewModel,
    contentPadding: PaddingValues,
    onOpenToday: () -> Unit,
    onOpenAcademicsVelocity: () -> Unit,
    onOpenAcademicsDeadlines: () -> Unit,
    onOpenRecycleBin: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    LaunchedEffect(viewModel) {
        viewModel.feedbackEvents.collect { event ->
            val (msg, actionLabel) = when (event) {
                is VaultFeedbackEvent.BookPromoted ->
                    context.getString(R.string.feedback_promoted_book, event.title) to
                        context.getString(R.string.action_open)
                is VaultFeedbackEvent.YouTubePromoted ->
                    context.getString(R.string.feedback_promoted_youtube, event.title) to
                        context.getString(R.string.action_open)
                is VaultFeedbackEvent.ProjectPromoted ->
                    context.getString(R.string.feedback_promoted_project, event.title) to
                        context.getString(R.string.action_open)
                is VaultFeedbackEvent.ItemMovedToBin ->
                    context.getString(R.string.feedback_moved_to_bin, event.title) to
                        context.getString(R.string.action_view_bin)
            }
            val result = snackbarHostState.showSnackbar(
                message = msg,
                actionLabel = actionLabel,
                duration = SnackbarDuration.Short,
            )
            if (result == SnackbarResult.ActionPerformed) {
                when (event) {
                    is VaultFeedbackEvent.BookPromoted -> onOpenToday()
                    is VaultFeedbackEvent.YouTubePromoted -> onOpenAcademicsVelocity()
                    is VaultFeedbackEvent.ProjectPromoted -> onOpenAcademicsDeadlines()
                    is VaultFeedbackEvent.ItemMovedToBin -> onOpenRecycleBin()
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

                Button(
                    onClick = {
                        if (uiState.selectedSegment == VaultGoalsSegment.TROPHY_ROOM) {
                            viewModel.openAddMilestoneModal()
                        } else {
                            viewModel.openAddWishlistModal()
                        }
                    },
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AccentIndigo,
                        contentColor = TextPrimary,
                    ),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("vault_goals_primary_action"),
                ) {
                    Text(
                        text = stringResource(
                            if (uiState.selectedSegment == VaultGoalsSegment.TROPHY_ROOM) {
                                R.string.vault_log_milestone
                            } else {
                                R.string.vault_add_wishlist
                            },
                        ),
                        style = MaterialTheme.typography.labelMedium,
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (isTabletWidth) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = horizontalPad),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    VaultSegmentedControl(
                        selectedSegment = uiState.selectedSegment,
                        onSelectSegment = viewModel::selectSegment,
                        modifier = Modifier.weight(1f),
                    )
                    VaultSummaryStrip(
                        uiState = uiState,
                        modifier = Modifier.weight(1f),
                    )
                }
            } else {
                VaultSegmentedControl(
                    selectedSegment = uiState.selectedSegment,
                    onSelectSegment = viewModel::selectSegment,
                    modifier = Modifier.padding(horizontal = horizontalPad),
                )
                Spacer(modifier = Modifier.height(10.dp))
                VaultSummaryStrip(
                    uiState = uiState,
                    modifier = Modifier.padding(horizontal = horizontalPad),
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            AnimatedContent(
                targetState = uiState.selectedSegment,
                transitionSpec = {
                    fadeIn(tween(180)) togetherWith fadeOut(tween(140))
                },
                modifier = Modifier.weight(1f),
                label = "vault_goals_segment_content",
            ) { segment ->
                when (segment) {
                    VaultGoalsSegment.TROPHY_ROOM -> {
                        TrophyRoomSection(
                            trophies = uiState.trophies,
                            isTabletWidth = isTabletWidth,
                            horizontalPad = horizontalPad,
                            onDeleteTrophy = viewModel::deleteTrophy,
                        )
                    }

                    VaultGoalsSegment.BACKLOG_WISHLIST -> {
                        WishlistSection(
                            items = uiState.wishlistItems,
                            activeFilter = uiState.wishlistFilter,
                            isTabletWidth = isTabletWidth,
                            horizontalPad = horizontalPad,
                            onSelectFilter = viewModel::selectWishlistFilter,
                            onPromoteItem = viewModel::onPromoteWishlistItemClicked,
                            onDeleteItem = viewModel::deleteWishlistItem,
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

    if (uiState.addWishlistModal.isOpen) {
        AddWishlistItemSheet(
            modalState = uiState.addWishlistModal,
            onTitleChange = viewModel::updateWishlistTitle,
            onCategoryChange = viewModel::updateWishlistCategory,
            onNotesChange = viewModel::updateWishlistNotes,
            onDismiss = viewModel::closeAddWishlistModal,
            onSubmit = viewModel::submitWishlistItem,
        )
    }

    if (uiState.promoteYouTubeModal.isOpen) {
        PromoteYouTubeSheet(
            modalState = uiState.promoteYouTubeModal,
            onModulesChange = viewModel::updatePromoteYouTubeModules,
            onHoursChange = viewModel::updatePromoteYouTubeHours,
            onDismiss = viewModel::closePromoteYouTubeModal,
            onSubmit = viewModel::submitPromoteYouTube,
        )
    }

    if (uiState.promoteProjectModal.isOpen) {
        PromoteProjectSheet(
            modalState = uiState.promoteProjectModal,
            onQuickOffsetDays = viewModel::applyPromoteProjectOffsetDays,
            onDateSelected = viewModel::updatePromoteProjectDateMillis,
            onTimeSelected = viewModel::updatePromoteProjectTime,
            onLeadDaysChange = viewModel::updatePromoteProjectLeadDays,
            onDismiss = viewModel::closePromoteProjectModal,
            onSubmit = viewModel::submitPromoteProject,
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
        if (uiState.selectedSegment == VaultGoalsSegment.TROPHY_ROOM) {
            val total = uiState.trophies.size
            val autoCount = uiState.trophies.count { it.isAutomated }
            val manualCount = total - autoCount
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
        } else {
            VaultStatCell(
                label = stringResource(R.string.vault_stat_queued),
                value = uiState.totalWishlistCount.toString(),
                valueColor = AccentIndigoLight,
            )
            VaultStatCell(
                label = stringResource(R.string.vault_stat_books),
                value = uiState.wishlistBooksCount.toString(),
                valueColor = AccentSky,
            )
            VaultStatCell(
                label = stringResource(R.string.vault_stat_courses_projects),
                value = uiState.wishlistBuildAndCourseCount.toString(),
                valueColor = AccentAmber,
            )
        }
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

@Composable
private fun VaultSegmentedControl(
    selectedSegment: VaultGoalsSegment,
    onSelectSegment: (VaultGoalsSegment) -> Unit,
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
        VaultSegmentTabItem(
            label = stringResource(R.string.vault_segment_trophies),
            selected = selectedSegment == VaultGoalsSegment.TROPHY_ROOM,
            onClick = { onSelectSegment(VaultGoalsSegment.TROPHY_ROOM) },
            modifier = Modifier
                .weight(1f)
                .testTag("segment_trophy_room"),
        )
        VaultSegmentTabItem(
            label = stringResource(R.string.vault_segment_wishlist),
            selected = selectedSegment == VaultGoalsSegment.BACKLOG_WISHLIST,
            onClick = { onSelectSegment(VaultGoalsSegment.BACKLOG_WISHLIST) },
            modifier = Modifier
                .weight(1f)
                .testTag("segment_backlog_wishlist"),
        )
    }
}

@Composable
private fun VaultSegmentTabItem(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val bgColor by animateColorAsState(
        targetValue = if (selected) SubtleSurface else ObsidianBackground.copy(alpha = 0f),
        label = "vault_segment_bg",
    )
    val textColor by animateColorAsState(
        targetValue = if (selected) TextPrimary else TextSecondary,
        label = "vault_segment_text",
    )
    val interactionSource = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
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
                interactionSource = interactionSource,
                indication = ripple(bounded = true, color = AccentIndigo),
                onClick = onClick,
            )
            .padding(horizontal = 8.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp),
            color = textColor,
            maxLines = 1,
        )
    }
}
