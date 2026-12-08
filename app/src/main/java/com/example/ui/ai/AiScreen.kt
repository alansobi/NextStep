package com.example.ui.ai

import android.os.SystemClock
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.outlined.AddComment
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Cancel
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.VpnKey
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameMillis
import kotlinx.coroutines.flow.first
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.max
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.ai.PendingDeleteAction
import com.example.data.ai.PendingDeleteStatus
import com.example.ui.theme.AccentAmber
import com.example.ui.theme.AccentAmberMuted
import com.example.ui.theme.AccentEmerald
import com.example.ui.theme.AccentIndigo
import com.example.ui.theme.AccentIndigoLight
import com.example.ui.theme.AccentIndigoMuted
import com.example.ui.theme.AccentRose
import com.example.ui.theme.AccentRoseMuted
import com.example.ui.theme.BorderHairline
import com.example.ui.theme.BorderStrong
import com.example.ui.theme.ElevatedSurface
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.TabularMicroTextStyle
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary

@Composable
fun AiScreen(
    viewModel: AiViewModel,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val listState = rememberLazyListState()
    val context = LocalContext.current
    val density = LocalDensity.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current

    val handleSendMessage: () -> Unit = {
        viewModel.sendMessage()
        focusManager.clearFocus()
        keyboardController?.hide()
    }

    val imeBottom = with(density) { WindowInsets.ime.getBottom(this).toDp() }
    val bottomClearance = max(contentPadding.calculateBottomPadding(), imeBottom)

    LaunchedEffect(viewModel) {
        viewModel.feedbackEvents.collect { event ->
            val message = when (event) {
                AiFeedbackEvent.SettingsSaved -> context.getString(R.string.feedback_ai_settings_saved)
            }
            snackbarHostState.showSnackbar(
                message = message,
                duration = SnackbarDuration.Short,
            )
        }
    }

    val hasErrorBanner = uiState.isMissingApiKeyError || uiState.errorMessage != null
    val bottomAnchorIndex = uiState.messages.size + if (hasErrorBanner) 1 else 0

    val isNearBottom by remember {
        derivedStateOf {
            val total = listState.layoutInfo.totalItemsCount
            val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            total == 0 || lastVisible >= total - 2
        }
    }

    LaunchedEffect(
        uiState.messages.size,
        hasErrorBanner,
    ) {
        if (uiState.messages.isNotEmpty() || hasErrorBanner) {
            snapshotFlow { listState.layoutInfo.totalItemsCount }
                .first { it > bottomAnchorIndex }
            listState.animateScrollToItem(bottomAnchorIndex)
        }
    }

    val lastMessage = uiState.messages.lastOrNull()
    val lastMessageLength = lastMessage?.text?.length ?: 0
    val lastMessageActionSignature = (lastMessage?.appliedActions?.size ?: 0) +
        (lastMessage?.actionWarnings?.size ?: 0) +
        (lastMessage?.pendingDeletes?.size ?: 0)
    val scrollBucket = lastMessageLength / 48
    LaunchedEffect(scrollBucket, lastMessageActionSignature, lastMessage?.isStreaming) {
        if ((scrollBucket > 0 || lastMessageActionSignature > 0) && isNearBottom && listState.canScrollForward) {
            if (listState.layoutInfo.totalItemsCount > bottomAnchorIndex) {
                listState.animateScrollToItem(bottomAnchorIndex)
            }
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .clipToBounds()
            .padding(
                top = contentPadding.calculateTopPadding() + 12.dp,
                bottom = bottomClearance,
            ),
    ) {
        val isTabletWidth = maxWidth >= 600.dp
        val horizontalPad = if (isTabletWidth) 24.dp else 16.dp

        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Minimal Top Bar: Title + New Chat icon + Settings gear icon
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 840.dp)
                    .heightIn(min = 52.dp)
                    .padding(horizontal = horizontalPad),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.ai_tab_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = TextPrimary,
                    modifier = Modifier.testTag("ai_header_title"),
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(
                        onClick = viewModel::startNewChat,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(ElevatedSurface)
                            .border(1.dp, BorderHairline, RoundedCornerShape(10.dp))
                            .testTag("ai_new_chat_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AddComment,
                            contentDescription = stringResource(R.string.cd_ai_new_chat),
                            tint = if (uiState.messages.isNotEmpty()) TextPrimary else TextSecondary,
                            modifier = Modifier.size(19.dp),
                        )
                    }

                    Box(contentAlignment = Alignment.TopEnd) {
                        IconButton(
                            onClick = viewModel::openSettingsDialog,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(ElevatedSurface)
                                .border(
                                    1.dp,
                                    if (uiState.hasSavedApiKey) BorderHairline else AccentAmber.copy(alpha = 0.5f),
                                    RoundedCornerShape(10.dp),
                                )
                                .testTag("ai_settings_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Settings,
                                contentDescription = stringResource(R.string.cd_ai_settings_button),
                                tint = TextPrimary,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        Box(
                            modifier = Modifier
                                .padding(top = 8.dp, end = 8.dp)
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(if (uiState.hasSavedApiKey) AccentEmerald else AccentAmber),
                        )
                    }
                }
            }

            HorizontalDivider(
                thickness = 1.dp,
                color = BorderHairline,
                modifier = Modifier.padding(top = 10.dp),
            )

            // Full-height chat canvas (clean & blank until messages exist)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .widthIn(max = 840.dp)
                    .clipToBounds(),
            ) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("ai_chat_list"),
                    contentPadding = PaddingValues(
                        start = horizontalPad,
                        end = horizontalPad,
                        top = 14.dp,
                        bottom = 14.dp,
                    ),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(
                        items = uiState.messages,
                        key = { it.id },
                    ) { message ->
                        AiChatBubble(
                            message = message,
                            onConfirmDeletes = { viewModel.confirmPendingDeletes(message.id) },
                            onCancelDeletes = { viewModel.cancelPendingDeletes(message.id) },
                        )
                    }

                    if (uiState.isMissingApiKeyError) {
                        item(key = "missing_key_banner") {
                            AiMissingKeyBanner(
                                providerName = uiState.activeProvider.displayName,
                                onOpenSettings = viewModel::openSettingsDialog,
                                onDismiss = viewModel::dismissError,
                            )
                        }
                    } else {
                        val errorText = uiState.errorMessage
                        if (errorText != null) {
                            item(key = "chat_error") {
                                AiChatErrorBanner(
                                    message = errorText,
                                    canRetry = !uiState.retryPrompt.isNullOrBlank(),
                                    onRetry = viewModel::retryLastFailedMessage,
                                    onOpenSettings = viewModel::openSettingsDialog,
                                    onDismiss = viewModel::dismissError,
                                )
                            }
                        }
                    }

                    item(key = "chat_bottom_anchor") {
                        Spacer(modifier = Modifier.height(1.dp))
                    }
                }

                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(horizontal = horizontalPad, vertical = 8.dp),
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

            // Bottom chat input composer
            AiChatComposer(
                draft = uiState.promptDraft,
                isGenerating = uiState.isGenerating,
                onDraftChange = viewModel::updatePromptDraft,
                onSend = handleSendMessage,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 840.dp)
                    .padding(horizontal = horizontalPad, vertical = 10.dp),
            )
        }
    }

    if (uiState.isSettingsDialogOpen) {
        AiSettingsDialog(
            selectedProviderDraft = uiState.selectedProviderDraft,
            providerKeyDrafts = uiState.providerKeyDrafts,
            detectedProviderHint = uiState.detectedProviderHint,
            modelTierDraft = uiState.modelTierDraft,
            noteDraft = uiState.noteDraft,
            onSelectProvider = viewModel::selectProviderDraft,
            onApiKeyChange = viewModel::updateApiKeyDraft,
            onClearApiKey = viewModel::clearApiKeyDraft,
            onModelTierChange = viewModel::selectModelTierDraft,
            onNoteChange = viewModel::updateNoteDraft,
            onClearNote = viewModel::clearNoteDraft,
            onDismiss = viewModel::closeSettingsDialog,
            onSave = viewModel::saveSettings,
        )
    }

    if (uiState.isAiDisclosureDialogOpen) {
        AiDataDisclosureDialog(
            providerName = uiState.activeProvider.displayName,
            onConfirm = viewModel::confirmAiDisclosureAndSend,
            onDismiss = viewModel::dismissAiDisclosureDialog,
        )
    }
}

@Composable
private fun AiChatBubble(
    message: AiChatMessage,
    onConfirmDeletes: () -> Unit,
    onCancelDeletes: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isUser = message.role == ChatRole.USER

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start,
    ) {
        if (isUser) {
            Box(
                modifier = Modifier
                    .widthIn(max = 520.dp)
                    .fillMaxWidth(0.84f),
                contentAlignment = Alignment.CenterEnd,
            ) {
                Box(
                    modifier = Modifier
                        .clip(
                            RoundedCornerShape(
                                topStart = 16.dp,
                                topEnd = 4.dp,
                                bottomStart = 16.dp,
                                bottomEnd = 16.dp,
                            ),
                        )
                        .background(AccentIndigoMuted)
                        .border(
                            width = 1.dp,
                            color = AccentIndigo.copy(alpha = 0.45f),
                            shape = RoundedCornerShape(
                                topStart = 16.dp,
                                topEnd = 4.dp,
                                bottomStart = 16.dp,
                                bottomEnd = 16.dp,
                            ),
                        )
                        .padding(horizontal = 14.dp, vertical = 11.dp),
                ) {
                    Text(
                        text = message.text,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = 14.sp,
                            lineHeight = 20.sp,
                        ),
                        color = TextPrimary,
                    )
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .widthIn(max = 640.dp)
                    .fillMaxWidth(0.94f)
                    .clip(
                        RoundedCornerShape(
                            topStart = 4.dp,
                            topEnd = 16.dp,
                            bottomStart = 16.dp,
                            bottomEnd = 16.dp,
                        ),
                    )
                    .background(ElevatedSurface)
                    .border(
                        width = 1.dp,
                        color = BorderHairline,
                        shape = RoundedCornerShape(
                            topStart = 4.dp,
                            topEnd = 16.dp,
                            bottomStart = 16.dp,
                            bottomEnd = 16.dp,
                        ),
                    )
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    StreamingStatusDot(isStreaming = message.isStreaming)
                    Text(
                        text = stringResource(R.string.ai_chat_sender_ai),
                        style = TabularMicroTextStyle.copy(fontSize = 10.sp),
                        color = AccentIndigoLight,
                    )
                }

                val isThinkingPlaceholder = message.text.isEmpty() && message.isStreaming
                AnimatedContent(
                    targetState = isThinkingPlaceholder,
                    transitionSpec = {
                        (
                            fadeIn(
                                animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing),
                            ) + slideInVertically(
                                animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing),
                                initialOffsetY = { it / 6 },
                            )
                        ) togetherWith fadeOut(
                            animationSpec = tween(durationMillis = 150, easing = FastOutSlowInEasing),
                        ) using SizeTransform(
                            clip = false,
                            sizeAnimationSpec = { _, _ ->
                                tween(durationMillis = 240, easing = FastOutSlowInEasing)
                            },
                        )
                    },
                    label = "ai_thinking_to_reply",
                ) { showThinking ->
                    if (showThinking) {
                        Text(
                            text = stringResource(R.string.ai_chat_thinking),
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                        )
                    } else {
                        StreamingFadeReplyText(
                            messageId = message.id,
                            rawText = message.text,
                            isStreaming = message.isStreaming,
                        )
                    }
                }

                val hasActionAttachments = message.appliedActions.isNotEmpty() ||
                    message.actionWarnings.isNotEmpty() ||
                    message.pendingDeletes.isNotEmpty()
                AnimatedVisibility(
                    visible = !message.isStreaming && hasActionAttachments,
                    enter = fadeIn(
                        animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
                    ) + expandVertically(
                        animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
                    ),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        message.appliedActions.forEachIndexed { index, summary ->
                            AiActionStatusRow(
                                text = summary,
                                isWarning = false,
                                modifier = Modifier.testTag("ai_applied_action_${message.id}_$index"),
                            )
                        }

                        message.actionWarnings.forEachIndexed { index, warning ->
                            AiActionStatusRow(
                                text = warning,
                                isWarning = true,
                                modifier = Modifier.testTag("ai_action_warning_${message.id}_$index"),
                            )
                        }

                        if (message.pendingDeletes.isNotEmpty()) {
                            AiDeleteConfirmationCard(
                                messageId = message.id,
                                pendingDeletes = message.pendingDeletes,
                                deleteStatus = message.deleteStatus,
                                onConfirmDeletes = onConfirmDeletes,
                                onCancelDeletes = onCancelDeletes,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AiActionStatusRow(
    text: String,
    isWarning: Boolean,
    modifier: Modifier = Modifier,
) {
    val bgColor = if (isWarning) AccentAmberMuted else AccentEmerald.copy(alpha = 0.12f)
    val borderColor = if (isWarning) AccentAmber.copy(alpha = 0.4f) else AccentEmerald.copy(alpha = 0.35f)
    val tintColor = if (isWarning) AccentAmber else AccentEmerald
    val icon = if (isWarning) Icons.Outlined.WarningAmber else Icons.Outlined.CheckCircle

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(bgColor)
            .border(1.dp, borderColor, RoundedCornerShape(8.dp))
            .padding(horizontal = 10.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tintColor,
            modifier = Modifier.size(15.dp),
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = TextPrimary,
        )
    }
}

@Composable
private fun AiDeleteConfirmationCard(
    messageId: Long,
    pendingDeletes: List<PendingDeleteAction>,
    deleteStatus: PendingDeleteStatus,
    onConfirmDeletes: () -> Unit,
    onCancelDeletes: () -> Unit,
) {
    val borderColor = if (deleteStatus == PendingDeleteStatus.PENDING) {
        AccentRose.copy(alpha = 0.5f)
    } else {
        BorderHairline
    }
    val headerTint = if (deleteStatus == PendingDeleteStatus.PENDING) AccentRose else TextSecondary

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(ObsidianBackground)
            .border(1.dp, borderColor, RoundedCornerShape(10.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag("ai_delete_card_$messageId"),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = Icons.Outlined.DeleteOutline,
                contentDescription = null,
                tint = headerTint,
                modifier = Modifier.size(16.dp),
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = stringResource(R.string.ai_delete_confirm_title),
                    style = MaterialTheme.typography.labelLarge,
                    color = TextPrimary,
                )
                if (deleteStatus == PendingDeleteStatus.PENDING) {
                    Text(
                        text = stringResource(R.string.ai_delete_confirm_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                    )
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            pendingDeletes.forEach { item ->
                Text(
                    text = "• ${item.sectionLabel}: ${item.displayLabel}",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (deleteStatus == PendingDeleteStatus.PENDING) TextPrimary else TextSecondary,
                )
            }
        }

        when (deleteStatus) {
            PendingDeleteStatus.PENDING -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(
                        onClick = onCancelDeletes,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("ai_cancel_delete_$messageId"),
                    ) {
                        Text(
                            text = stringResource(R.string.ai_delete_cancel_button),
                            color = TextSecondary,
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    OutlinedButton(
                        onClick = onConfirmDeletes,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, AccentRose.copy(alpha = 0.7f)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = AccentRoseMuted,
                            contentColor = AccentRose,
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("ai_confirm_delete_$messageId"),
                    ) {
                        Text(
                            text = stringResource(R.string.ai_delete_confirm_button),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }

            PendingDeleteStatus.CONFIRMED -> {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.testTag("ai_delete_confirmed_status_$messageId"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CheckCircle,
                        contentDescription = null,
                        tint = AccentEmerald,
                        modifier = Modifier.size(14.dp),
                    )
                    Text(
                        text = stringResource(R.string.ai_delete_status_confirmed),
                        style = MaterialTheme.typography.labelMedium,
                        color = AccentEmerald,
                    )
                }
            }

            PendingDeleteStatus.CANCELLED -> {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.testTag("ai_delete_cancelled_status_$messageId"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Cancel,
                        contentDescription = null,
                        tint = TextTertiary,
                        modifier = Modifier.size(14.dp),
                    )
                    Text(
                        text = stringResource(R.string.ai_delete_status_cancelled),
                        style = MaterialTheme.typography.labelMedium,
                        color = TextTertiary,
                    )
                }
            }
        }
    }
}

private const val WORD_FADE_DURATION_MS = 220L

private data class ParsedChatText(
    val plainText: String,
    val boldRanges: List<IntRange>,
)

private data class TextFadeChunk(
    val start: Int,
    val end: Int,
    val startUptimeMs: Long,
)

@Composable
private fun StreamingFadeReplyText(
    messageId: Long,
    rawText: String,
    isStreaming: Boolean,
) {
    val parsed = remember(rawText) { parseChatInlineText(rawText) }
    val animateIncoming = remember(messageId) { isStreaming }
    var recordedLength by remember(messageId) {
        mutableIntStateOf(if (animateIncoming) 0 else parsed.plainText.length)
    }
    val fadeChunks = remember(messageId) { mutableStateListOf<TextFadeChunk>() }
    var frameClockMs by remember(messageId) { mutableLongStateOf(SystemClock.uptimeMillis()) }

    LaunchedEffect(messageId, parsed.plainText.length, isStreaming) {
        val targetLength = parsed.plainText.length
        if (animateIncoming && targetLength > recordedLength) {
            val nowMs = SystemClock.uptimeMillis()
            fadeChunks.add(
                TextFadeChunk(
                    start = recordedLength,
                    end = targetLength,
                    startUptimeMs = nowMs,
                ),
            )
            recordedLength = targetLength
            frameClockMs = nowMs
        } else if (!isStreaming && fadeChunks.isEmpty()) {
            recordedLength = targetLength
        }

        while (fadeChunks.isNotEmpty()) {
            withFrameMillis {
                val nowMs = SystemClock.uptimeMillis()
                frameClockMs = nowMs
                fadeChunks.removeAll { (nowMs - it.startUptimeMs) >= WORD_FADE_DURATION_MS }
            }
        }
    }

    val activeFadesSnapshot = fadeChunks.toList()
    val annotatedText = remember(
        parsed,
        recordedLength,
        activeFadesSnapshot,
        frameClockMs,
        animateIncoming,
    ) {
        buildAnnotatedString {
            append(parsed.plainText)
            parsed.boldRanges.forEach { range ->
                addStyle(
                    style = SpanStyle(fontWeight = FontWeight.SemiBold, color = TextPrimary),
                    start = range.first,
                    end = range.last + 1,
                )
            }
            if (animateIncoming) {
                activeFadesSnapshot.forEach { chunk ->
                    val safeStart = chunk.start.coerceIn(0, parsed.plainText.length)
                    val safeEnd = chunk.end.coerceIn(safeStart, parsed.plainText.length)
                    if (safeEnd > safeStart) {
                        val elapsed = (frameClockMs - chunk.startUptimeMs).coerceAtLeast(0L)
                        val progress = (elapsed.toFloat() / WORD_FADE_DURATION_MS.toFloat()).coerceIn(0f, 1f)
                        val inv = 1f - progress
                        val easedAlpha = 1f - inv * inv * inv
                        if (easedAlpha < 1f) {
                            addStyle(
                                style = SpanStyle(color = TextPrimary.copy(alpha = easedAlpha)),
                                start = safeStart,
                                end = safeEnd,
                            )
                        }
                    }
                }
                if (parsed.plainText.length > recordedLength) {
                    addStyle(
                        style = SpanStyle(color = TextPrimary.copy(alpha = 0f)),
                        start = recordedLength.coerceIn(0, parsed.plainText.length),
                        end = parsed.plainText.length,
                    )
                }
            }
        }
    }

    Text(
        text = annotatedText,
        style = MaterialTheme.typography.bodyMedium.copy(
            fontSize = 14.sp,
            lineHeight = 21.sp,
        ),
        color = TextPrimary,
    )
}

private fun parseChatInlineText(raw: String): ParsedChatText {
    val builder = StringBuilder(raw.length)
    val boldRanges = mutableListOf<IntRange>()
    var index = 0
    while (index < raw.length) {
        val openBold = raw.indexOf("**", index)
        if (openBold == -1) {
            builder.append(raw, index, raw.length)
            break
        }
        val closeBold = raw.indexOf("**", openBold + 2)
        if (closeBold == -1) {
            builder.append(raw, index, raw.length)
            break
        }
        if (openBold > index) {
            builder.append(raw, index, openBold)
        }
        val boldStart = builder.length
        builder.append(raw, openBold + 2, closeBold)
        val boldEnd = builder.length - 1
        if (boldEnd >= boldStart) {
            boldRanges.add(boldStart..boldEnd)
        }
        index = closeBold + 2
    }
    return ParsedChatText(
        plainText = builder.toString(),
        boldRanges = boldRanges,
    )
}

@Composable
private fun StreamingStatusDot(isStreaming: Boolean) {
    val dotColor by animateColorAsState(
        targetValue = if (isStreaming) AccentIndigoLight else AccentEmerald,
        animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing),
        label = "ai_dot_color",
    )
    val pulseWeight by animateFloatAsState(
        targetValue = if (isStreaming) 1f else 0f,
        animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing),
        label = "ai_dot_pulse_weight",
    )
    val alpha = if (pulseWeight > 0f) {
        val transition = rememberInfiniteTransition(label = "ai_streaming_dot")
        val pulseAlpha by transition.animateFloat(
            initialValue = 0.35f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 600, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "ai_dot_alpha",
        )
        1f - pulseWeight * (1f - pulseAlpha)
    } else {
        1f
    }

    Box(
        modifier = Modifier
            .size(6.dp)
            .clip(CircleShape)
            .background(dotColor.copy(alpha = alpha)),
    )
}

@Composable
private fun AiMissingKeyBanner(
    providerName: String,
    onOpenSettings: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(AccentAmberMuted)
            .border(1.dp, AccentAmber.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
            .padding(horizontal = 14.dp, vertical = 10.dp)
            .testTag("ai_missing_key_banner"),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = Icons.Outlined.VpnKey,
                contentDescription = null,
                tint = AccentAmber,
                modifier = Modifier
                    .padding(top = 2.dp)
                    .size(16.dp),
            )
            Text(
                text = stringResource(R.string.ai_error_missing_api_key, providerName),
                style = MaterialTheme.typography.bodySmall,
                color = TextPrimary,
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Text(
                    text = stringResource(R.string.ai_chat_dismiss),
                    color = TextSecondary,
                )
            }
            Spacer(modifier = Modifier.width(4.dp))
            OutlinedButton(
                onClick = onOpenSettings,
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, AccentAmber.copy(alpha = 0.7f)),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = ObsidianBackground,
                    contentColor = TextPrimary,
                ),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("ai_open_settings_banner_button"),
            ) {
                Text(
                    text = stringResource(R.string.ai_chat_open_settings),
                    style = MaterialTheme.typography.labelMedium,
                )
            }
        }
    }
}

@Composable
private fun AiChatErrorBanner(
    message: String,
    canRetry: Boolean,
    onRetry: () -> Unit,
    onOpenSettings: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(AccentRoseMuted)
            .border(1.dp, AccentRose.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
            .padding(horizontal = 14.dp, vertical = 10.dp)
            .testTag("ai_error_banner"),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = Icons.Outlined.ErrorOutline,
                contentDescription = null,
                tint = AccentRose,
                modifier = Modifier
                    .padding(top = 2.dp)
                    .size(16.dp),
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = TextPrimary,
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextButton(
                onClick = onOpenSettings,
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Text(
                    text = stringResource(R.string.ai_chat_open_settings),
                    color = TextSecondary,
                )
            }
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Text(
                    text = stringResource(R.string.ai_chat_dismiss),
                    color = TextSecondary,
                )
            }
            if (canRetry) {
                Spacer(modifier = Modifier.width(4.dp))
                OutlinedButton(
                    onClick = onRetry,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, AccentRose.copy(alpha = 0.7f)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = ObsidianBackground,
                        contentColor = TextPrimary,
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("ai_retry_button"),
                ) {
                    Text(
                        text = stringResource(R.string.ai_chat_retry),
                        style = MaterialTheme.typography.labelMedium,
                    )
                }
            }
        }
    }
}

@Composable
private fun AiChatComposer(
    draft: String,
    isGenerating: Boolean,
    onDraftChange: (String) -> Unit,
    onSend: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val canSend = draft.isNotBlank() && !isGenerating
    val sendBgColor by animateColorAsState(
        targetValue = if (canSend) AccentIndigo else Color(0xFF1E1E24),
        animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
        label = "ai_send_bg",
    )
    val sendIconTint by animateColorAsState(
        targetValue = if (canSend) Color.White else TextTertiary,
        animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
        label = "ai_send_tint",
    )

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(ElevatedSurface)
            .border(1.dp, BorderStrong, RoundedCornerShape(16.dp))
            .padding(start = 6.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        TextField(
            value = draft,
            onValueChange = onDraftChange,
            placeholder = {
                Text(
                    text = stringResource(R.string.ai_chat_input_placeholder),
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextTertiary,
                )
            },
            textStyle = MaterialTheme.typography.bodyMedium.copy(
                fontSize = 14.sp,
                lineHeight = 20.sp,
            ),
            singleLine = false,
            minLines = 1,
            maxLines = 5,
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Sentences,
                imeAction = ImeAction.Default,
            ),
            colors = TextFieldDefaults.colors(
                focusedContainerColor = Color.Transparent,
                unfocusedContainerColor = Color.Transparent,
                disabledContainerColor = Color.Transparent,
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent,
                focusedTextColor = TextPrimary,
                unfocusedTextColor = TextPrimary,
                cursorColor = AccentIndigo,
            ),
            modifier = Modifier
                .weight(1f)
                .testTag("ai_chat_input"),
        )

        IconButton(
            onClick = onSend,
            enabled = canSend,
            modifier = Modifier
                .padding(bottom = 2.dp)
                .size(48.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(sendBgColor)
                .testTag("ai_send_button"),
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.Send,
                contentDescription = stringResource(R.string.cd_ai_send_message),
                tint = sendIconTint,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
private fun AiDataDisclosureDialog(
    providerName: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ElevatedSurface,
        titleContentColor = TextPrimary,
        textContentColor = TextSecondary,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.testTag("ai_disclosure_dialog"),
        icon = {
            Icon(
                imageVector = Icons.Outlined.AutoAwesome,
                contentDescription = null,
                tint = AccentIndigoLight,
                modifier = Modifier.size(24.dp),
            )
        },
        title = {
            Text(
                text = stringResource(R.string.ai_disclosure_dialog_title),
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = stringResource(R.string.ai_disclosure_dialog_provider, providerName),
                    style = MaterialTheme.typography.labelMedium,
                    color = AccentAmber,
                )
                Text(
                    text = stringResource(R.string.ai_disclosure_dialog_body, providerName),
                    style = MaterialTheme.typography.bodySmall.copy(lineHeight = 19.sp),
                    color = TextSecondary,
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("ai_disclosure_cancel_button"),
            ) {
                Text(
                    text = stringResource(R.string.ai_disclosure_dialog_cancel),
                    color = TextSecondary,
                )
            }
        },
        confirmButton = {
            OutlinedButton(
                onClick = onConfirm,
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, AccentIndigo),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = AccentIndigoMuted,
                    contentColor = TextPrimary,
                ),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("ai_disclosure_confirm_button"),
            ) {
                Text(
                    text = stringResource(R.string.ai_disclosure_dialog_confirm),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        },
    )
}
