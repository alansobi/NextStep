package com.example.ui.wishlist

import android.content.Intent
import android.net.Uri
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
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
import androidx.compose.runtime.rememberCoroutineScope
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
import kotlinx.coroutines.launch

@Composable
fun WishlistScreen(
    viewModel: WishlistViewModel,
    contentPadding: PaddingValues,
    onBack: () -> Unit,
    onOpenToday: () -> Unit,
    onOpenAcademicsVelocity: () -> Unit,
    onOpenAcademicsDeadlines: () -> Unit,
    onOpenRecycleBin: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    LaunchedEffect(viewModel) {
        viewModel.feedbackEvents.collect { event ->
            val (msg, actionLabel) = when (event) {
                is WishlistFeedbackEvent.PromotedToToday ->
                    context.getString(R.string.feedback_promoted_today, event.title) to
                        context.getString(R.string.action_open)
                is WishlistFeedbackEvent.PromotedToCourse ->
                    context.getString(R.string.feedback_promoted_course, event.title) to
                        context.getString(R.string.action_open)
                is WishlistFeedbackEvent.PromotedToDeadline ->
                    context.getString(R.string.feedback_promoted_deadline, event.title) to
                        context.getString(R.string.action_open)
                is WishlistFeedbackEvent.ItemMovedToBin ->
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
                    is WishlistFeedbackEvent.PromotedToToday -> onOpenToday()
                    is WishlistFeedbackEvent.PromotedToCourse -> onOpenAcademicsVelocity()
                    is WishlistFeedbackEvent.PromotedToDeadline -> onOpenAcademicsDeadlines()
                    is WishlistFeedbackEvent.ItemMovedToBin -> onOpenRecycleBin()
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    val backInteraction = remember { MutableInteractionSource() }
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(ObsidianBackground)
                            .border(1.dp, BorderHairline, RoundedCornerShape(10.dp))
                            .clickable(
                                interactionSource = backInteraction,
                                indication = ripple(bounded = true, color = AccentIndigo),
                                onClick = onBack,
                            )
                            .testTag("wishlist_back_button"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.cd_navigate_back),
                            tint = TextPrimary,
                            modifier = Modifier.size(20.dp),
                        )
                    }

                    Text(
                        text = stringResource(R.string.tab_wishlist),
                        style = MaterialTheme.typography.headlineMedium,
                        color = TextPrimary,
                        modifier = Modifier.testTag("wishlist_header_title"),
                    )
                }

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
                            onClick = viewModel::openAddWishlistModal,
                        )
                        .testTag("wishlist_add_button"),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = stringResource(R.string.cd_add_wishlist),
                        tint = TextPrimary,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            WishlistSummaryStrip(
                uiState = uiState,
                modifier = Modifier.padding(horizontal = horizontalPad),
            )

            Spacer(modifier = Modifier.height(14.dp))

            WishlistSection(
                items = uiState.wishlistItems,
                availableTags = uiState.availableTags,
                activeFilter = uiState.wishlistFilter,
                isTabletWidth = isTabletWidth,
                horizontalPad = horizontalPad,
                onSelectFilter = viewModel::selectWishlistFilter,
                onOpenAddTag = viewModel::openAddTagDialog,
                onRequestDeleteTag = viewModel::requestDeleteTag,
                onOpenLink = { rawUrl ->
                    val trimmed = rawUrl.trim()
                    if (trimmed.isEmpty()) return@WishlistSection
                    val normalized = if (trimmed.contains("://") || trimmed.startsWith("mailto:")) {
                        trimmed
                    } else {
                        "https://$trimmed"
                    }
                    try {
                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(normalized))
                        context.startActivity(intent)
                    } catch (_: Exception) {
                        coroutineScope.launch {
                            snackbarHostState.showSnackbar(
                                message = context.getString(R.string.feedback_invalid_link),
                                duration = SnackbarDuration.Short,
                            )
                        }
                    }
                },
                onEditItem = viewModel::openEditWishlistModal,
                onPromoteItem = viewModel::onPromoteWishlistItemClicked,
                onDeleteItem = viewModel::deleteWishlistItem,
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

    if (uiState.addWishlistModal.isOpen) {
        AddWishlistItemSheet(
            modalState = uiState.addWishlistModal,
            availableTags = uiState.availableTags,
            onTitleChange = viewModel::updateWishlistTitle,
            onSelectTag = viewModel::selectWishlistModalTag,
            onToggleInlineAddTag = viewModel::toggleInlineAddTag,
            onInlineTagDraftChange = viewModel::updateInlineTagDraft,
            onSubmitInlineTag = viewModel::submitInlineTag,
            onRequestDeleteTag = viewModel::requestDeleteTag,
            onLinkUrlChange = viewModel::updateWishlistLinkUrl,
            onNotesChange = viewModel::updateWishlistNotes,
            onDismiss = viewModel::closeAddWishlistModal,
            onSubmit = viewModel::submitWishlistItem,
        )
    }

    if (uiState.addTagDialog.isOpen) {
        AddWishlistTagDialog(
            dialogState = uiState.addTagDialog,
            onTagNameChange = viewModel::updateNewTagName,
            onDismiss = viewModel::closeAddTagDialog,
            onConfirm = viewModel::submitNewTag,
        )
    }

    uiState.tagToDelete?.let { tag ->
        RemoveWishlistTagDialog(
            tagName = tag,
            onDismiss = viewModel::dismissDeleteTagDialog,
            onConfirm = viewModel::confirmDeleteTag,
        )
    }

    uiState.promoteChooserItem?.let { item ->
        PromoteDestinationSheet(
            item = item,
            onPromoteToToday = viewModel::promoteChooserToToday,
            onPromoteToCourse = viewModel::promoteChooserToCourse,
            onPromoteToDeadline = viewModel::promoteChooserToDeadline,
            onDismiss = viewModel::dismissPromoteChooser,
        )
    }

    if (uiState.promoteCourseModal.isOpen) {
        PromoteCourseSheet(
            modalState = uiState.promoteCourseModal,
            onModulesChange = viewModel::updatePromoteCourseModules,
            onHoursChange = viewModel::updatePromoteCourseHours,
            onDismiss = viewModel::closePromoteCourseModal,
            onSubmit = viewModel::submitPromoteCourse,
        )
    }

    if (uiState.promoteDeadlineModal.isOpen) {
        PromoteDeadlineSheet(
            modalState = uiState.promoteDeadlineModal,
            onQuickOffsetDays = viewModel::applyPromoteDeadlineOffsetDays,
            onDateSelected = viewModel::updatePromoteDeadlineDateMillis,
            onTimeSelected = viewModel::updatePromoteDeadlineTime,
            onLeadDaysChange = viewModel::updatePromoteDeadlineLeadDays,
            onDismiss = viewModel::closePromoteDeadlineModal,
            onSubmit = viewModel::submitPromoteDeadline,
        )
    }
}

@Composable
private fun WishlistSummaryStrip(
    uiState: WishlistUiState,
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
        WishlistStatCell(
            label = stringResource(R.string.vault_stat_queued),
            value = uiState.totalWishlistCount.toString(),
            valueColor = AccentIndigoLight,
        )
        WishlistStatCell(
            label = stringResource(R.string.vault_stat_tagged),
            value = uiState.taggedCount.toString(),
            valueColor = AccentSky,
        )
        WishlistStatCell(
            label = stringResource(R.string.vault_stat_tags),
            value = uiState.tagCount.toString(),
            valueColor = AccentAmber,
        )
    }
}

@Composable
private fun WishlistStatCell(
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
