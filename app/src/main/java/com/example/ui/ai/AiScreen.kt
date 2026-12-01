package com.example.ui.ai

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.outlined.AddComment
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.VpnKey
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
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
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.max
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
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

    val lastMessageLength = uiState.messages.lastOrNull()?.text?.length ?: 0
    val scrollBucket = lastMessageLength / 48
    LaunchedEffect(scrollBucket) {
        if (scrollBucket > 0 && isNearBottom && listState.canScrollForward) {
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
}

@Composable
private fun AiChatBubble(
    message: AiChatMessage,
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
                        fadeIn(
                            animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
                        ) togetherWith fadeOut(
                            animationSpec = tween(durationMillis = 140, easing = FastOutSlowInEasing),
                        ) using SizeTransform(
                            clip = false,
                            sizeAnimationSpec = { _, _ ->
                                tween(durationMillis = 220, easing = FastOutSlowInEasing)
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
                        val formattedText = remember(message.text) {
                            formatChatInlineText(message.text)
                        }
                        Text(
                            text = formattedText,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontSize = 14.sp,
                                lineHeight = 21.sp,
                            ),
                            color = TextPrimary,
                        )
                    }
                }
            }
        }
    }
}

private fun formatChatInlineText(raw: String): AnnotatedString = buildAnnotatedString {
    var index = 0
    while (index < raw.length) {
        val openBold = raw.indexOf("**", index)
        if (openBold == -1) {
            append(raw.substring(index))
            break
        }
        val closeBold = raw.indexOf("**", openBold + 2)
        if (closeBold == -1) {
            append(raw.substring(index))
            break
        }
        if (openBold > index) {
            append(raw.substring(index, openBold))
        }
        withStyle(SpanStyle(fontWeight = FontWeight.SemiBold, color = TextPrimary)) {
            append(raw.substring(openBold + 2, closeBold))
        }
        index = closeBold + 2
    }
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
            maxLines = 5,
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Sentences,
                imeAction = ImeAction.Send,
            ),
            keyboardActions = KeyboardActions(
                onSend = { if (canSend) onSend() },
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
