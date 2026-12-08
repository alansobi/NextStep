package com.example.ui.ai

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.ai.AiModelTier
import com.example.data.ai.AiProvider
import com.example.ui.theme.AccentAmber
import com.example.ui.theme.AccentAmberMuted
import com.example.ui.theme.AccentEmerald
import com.example.ui.theme.AccentEmeraldMuted
import com.example.ui.theme.AccentIndigo
import com.example.ui.theme.AccentIndigoLight
import com.example.ui.theme.AccentIndigoMuted
import com.example.ui.theme.AccentRose
import com.example.ui.theme.BorderHairline
import com.example.ui.theme.BorderStrong
import com.example.ui.theme.ElevatedSurface
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.TabularMicroTextStyle
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary

@Composable
fun AiSettingsDialog(
    selectedProviderDraft: AiProvider,
    providerKeyDrafts: Map<AiProvider, String>,
    detectedProviderHint: AiProvider?,
    modelTierDraft: AiModelTier,
    noteDraft: String,
    onSelectProvider: (AiProvider) -> Unit,
    onApiKeyChange: (String) -> Unit,
    onClearApiKey: () -> Unit,
    onModelTierChange: (AiModelTier) -> Unit,
    onNoteChange: (String) -> Unit,
    onClearNote: () -> Unit,
    onDismiss: () -> Unit,
    onSave: () -> Unit,
) {
    var showApiKey by remember(selectedProviderDraft) { mutableStateOf(false) }
    val clipboardManager = LocalClipboardManager.current
    val dialogShape = RoundedCornerShape(18.dp)
    val activeKeyDraft = providerKeyDrafts[selectedProviderDraft].orEmpty()

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            shape = dialogShape,
            color = ElevatedSurface,
            border = BorderStroke(1.dp, BorderStrong),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 24.dp)
                .widthIn(max = 520.dp)
                .testTag("ai_settings_dialog"),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 8.dp, top = 10.dp, bottom = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.ai_settings_dialog_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary,
                    )
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("ai_settings_close_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.cd_ai_close_settings),
                            tint = TextSecondary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }

                HorizontalDivider(thickness = 1.dp, color = BorderHairline)

                // Body
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    // 1. Multi-provider API Key section
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = stringResource(R.string.ai_settings_provider_key_label),
                                style = TabularMicroTextStyle.copy(fontSize = 10.sp),
                                color = TextSecondary,
                            )

                            val keyPresent = activeKeyDraft.isNotBlank()
                            val isAutoDetected = detectedProviderHint == selectedProviderDraft && keyPresent
                            val badgeBg = when {
                                isAutoDetected -> AccentIndigoMuted
                                keyPresent -> AccentEmeraldMuted
                                else -> AccentAmberMuted
                            }
                            val badgeColor = when {
                                isAutoDetected -> AccentIndigoLight
                                keyPresent -> AccentEmerald
                                else -> AccentAmber
                            }
                            val badgeText = when {
                                isAutoDetected -> stringResource(
                                    R.string.ai_settings_detected_badge,
                                    selectedProviderDraft.displayName,
                                )
                                keyPresent -> stringResource(R.string.ai_settings_key_saved)
                                else -> stringResource(R.string.ai_settings_key_missing)
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(badgeBg)
                                    .border(1.dp, badgeColor.copy(alpha = 0.4f), RoundedCornerShape(6.dp))
                                    .padding(horizontal = 7.dp, vertical = 2.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(5.dp)
                                        .clip(CircleShape)
                                        .background(badgeColor),
                                )
                                Text(
                                    text = badgeText,
                                    style = TabularMicroTextStyle.copy(fontSize = 10.sp),
                                    color = badgeColor,
                                )
                            }
                        }

                        // Compact provider selector pills
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            AiProvider.entries.forEach { provider ->
                                ProviderPill(
                                    provider = provider,
                                    selected = provider == selectedProviderDraft,
                                    hasKey = !providerKeyDrafts[provider].isNullOrBlank(),
                                    onClick = { onSelectProvider(provider) },
                                )
                            }
                        }

                        // Key input + one-tap paste button
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OutlinedTextField(
                                value = activeKeyDraft,
                                onValueChange = onApiKeyChange,
                                placeholder = {
                                    Text(
                                        text = providerPlaceholder(selectedProviderDraft),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextTertiary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                },
                                singleLine = true,
                                visualTransformation = if (showApiKey) {
                                    VisualTransformation.None
                                } else {
                                    PasswordVisualTransformation()
                                },
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Ascii,
                                    autoCorrectEnabled = false,
                                    imeAction = ImeAction.Next,
                                ),
                                trailingIcon = {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        if (activeKeyDraft.isNotEmpty()) {
                                            IconButton(
                                                onClick = onClearApiKey,
                                                modifier = Modifier
                                                    .size(48.dp)
                                                    .testTag("ai_settings_clear_key_button"),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Outlined.Close,
                                                    contentDescription = stringResource(R.string.cd_ai_clear_key),
                                                    tint = TextSecondary,
                                                    modifier = Modifier.size(16.dp),
                                                )
                                            }
                                        }
                                        IconButton(
                                            onClick = { showApiKey = !showApiKey },
                                            modifier = Modifier
                                                .size(48.dp)
                                                .testTag("ai_settings_toggle_key_visibility"),
                                        ) {
                                            Icon(
                                                imageVector = if (showApiKey) {
                                                    Icons.Outlined.VisibilityOff
                                                } else {
                                                    Icons.Outlined.Visibility
                                                },
                                                contentDescription = stringResource(R.string.cd_ai_toggle_key_visibility),
                                                tint = TextSecondary,
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }
                                    }
                                },
                                textStyle = MaterialTheme.typography.bodyMedium,
                                shape = RoundedCornerShape(10.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = AccentIndigo,
                                    unfocusedBorderColor = BorderStrong,
                                    focusedTextColor = TextPrimary,
                                    unfocusedTextColor = TextPrimary,
                                    cursorColor = AccentIndigo,
                                    focusedContainerColor = ObsidianBackground,
                                    unfocusedContainerColor = ObsidianBackground,
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("ai_settings_api_key_input"),
                            )

                            IconButton(
                                onClick = {
                                    val pasted = clipboardManager.getText()?.text?.trim().orEmpty()
                                    if (pasted.isNotEmpty()) {
                                        onApiKeyChange(pasted)
                                    }
                                },
                                modifier = Modifier
                                    .size(52.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(ObsidianBackground)
                                    .border(1.dp, BorderStrong, RoundedCornerShape(10.dp))
                                    .testTag("ai_settings_paste_key_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.ContentPaste,
                                    contentDescription = stringResource(R.string.cd_ai_paste_key),
                                    tint = AccentIndigoLight,
                                    modifier = Modifier.size(19.dp),
                                )
                            }
                        }

                        Text(
                            text = stringResource(R.string.ai_settings_api_key_hint),
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                            color = TextTertiary,
                        )

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(ObsidianBackground)
                                .border(1.dp, AccentAmber.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                                .testTag("ai_settings_cost_notice_card"),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Payments,
                                    contentDescription = null,
                                    tint = AccentAmber,
                                    modifier = Modifier.size(14.dp),
                                )
                                Text(
                                    text = stringResource(R.string.ai_settings_cost_notice_title),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = TextPrimary,
                                )
                            }
                            Text(
                                text = stringResource(
                                    R.string.ai_settings_cost_notice_body,
                                    selectedProviderDraft.displayName,
                                ),
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp, lineHeight = 16.sp),
                                color = TextSecondary,
                            )
                        }
                    }

                    // 2. Model Mode section (mapped dynamically to active provider)
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = stringResource(R.string.ai_settings_model_label),
                            style = TabularMicroTextStyle.copy(fontSize = 10.sp),
                            color = TextSecondary,
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            ModelTierOptionCard(
                                title = stringResource(R.string.ai_model_fast_title),
                                subtitle = selectedProviderDraft.tierSubtitle(AiModelTier.FAST),
                                selected = modelTierDraft == AiModelTier.FAST,
                                onClick = { onModelTierChange(AiModelTier.FAST) },
                                testTag = "ai_model_fast_option",
                                modifier = Modifier.weight(1f),
                            )
                            ModelTierOptionCard(
                                title = stringResource(R.string.ai_model_reasoning_title),
                                subtitle = selectedProviderDraft.tierSubtitle(AiModelTier.REASONING),
                                selected = modelTierDraft == AiModelTier.REASONING,
                                onClick = { onModelTierChange(AiModelTier.REASONING) },
                                testTag = "ai_model_reasoning_option",
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }

                    // 3. Preferences Note section
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = stringResource(R.string.ai_settings_note_label),
                                style = TabularMicroTextStyle.copy(fontSize = 10.sp),
                                color = TextSecondary,
                            )

                            if (noteDraft.isNotBlank()) {
                                Text(
                                    text = stringResource(R.string.ai_note_clear),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = AccentRose,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .clickable(onClick = onClearNote)
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                        .testTag("ai_settings_clear_note_button"),
                                )
                            }
                        }

                        OutlinedTextField(
                            value = noteDraft,
                            onValueChange = onNoteChange,
                            placeholder = {
                                Text(
                                    text = stringResource(R.string.ai_note_field_placeholder),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextTertiary,
                                )
                            },
                            singleLine = false,
                            minLines = 4,
                            maxLines = 7,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(lineHeight = 20.sp),
                            shape = RoundedCornerShape(10.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = AccentIndigo,
                                unfocusedBorderColor = BorderStrong,
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary,
                                cursorColor = AccentIndigo,
                                focusedContainerColor = ObsidianBackground,
                                unfocusedContainerColor = ObsidianBackground,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("ai_settings_note_input"),
                        )
                    }
                }

                HorizontalDivider(thickness = 1.dp, color = BorderHairline)

                // Footer
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.action_cancel),
                            color = TextSecondary,
                        )
                    }

                    Spacer(modifier = Modifier.size(8.dp))

                    OutlinedButton(
                        onClick = onSave,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, AccentIndigo),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = AccentIndigoMuted,
                            contentColor = TextPrimary,
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("ai_settings_save_button"),
                    ) {
                        Text(
                            text = stringResource(R.string.ai_settings_save),
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ProviderPill(
    provider: AiProvider,
    selected: Boolean,
    hasKey: Boolean,
    onClick: () -> Unit,
) {
    val bgColor by animateColorAsState(
        targetValue = if (selected) AccentIndigoMuted else ObsidianBackground,
        animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing),
        label = "provider_pill_bg",
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) AccentIndigo else BorderHairline,
        animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing),
        label = "provider_pill_border",
    )
    val interactionSource = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(10.dp)

    Row(
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clip(shape)
            .background(bgColor)
            .border(1.dp, borderColor, shape)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = true, color = AccentIndigo),
                onClick = onClick,
            )
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag("ai_provider_pill_${provider.storageKey}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (hasKey) {
            Box(
                modifier = Modifier
                    .size(5.dp)
                    .clip(CircleShape)
                    .background(AccentEmerald),
            )
        }
        Text(
            text = provider.displayName,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) AccentIndigoLight else TextSecondary,
            maxLines = 1,
        )
    }
}

@Composable
private fun providerPlaceholder(provider: AiProvider): String = when (provider) {
    AiProvider.GEMINI -> stringResource(R.string.ai_settings_placeholder_gemini)
    AiProvider.OPENAI -> stringResource(R.string.ai_settings_placeholder_openai)
    AiProvider.OPENROUTER -> stringResource(R.string.ai_settings_placeholder_openrouter)
    AiProvider.GROQ -> stringResource(R.string.ai_settings_placeholder_groq)
    AiProvider.ANTHROPIC -> stringResource(R.string.ai_settings_placeholder_anthropic)
}

@Composable
private fun ModelTierOptionCard(
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
) {
    val bgColor by animateColorAsState(
        targetValue = if (selected) AccentIndigoMuted else ObsidianBackground,
        animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
        label = "model_tier_bg",
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) AccentIndigo else BorderHairline,
        animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
        label = "model_tier_border",
    )
    val interactionSource = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(10.dp)

    Column(
        modifier = modifier
            .heightIn(min = 56.dp)
            .clip(shape)
            .background(bgColor)
            .border(1.dp, borderColor, shape)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = true, color = AccentIndigo),
                onClick = onClick,
            )
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag(testTag),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) AccentIndigoLight else TextPrimary,
            maxLines = 1,
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
            color = TextSecondary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
