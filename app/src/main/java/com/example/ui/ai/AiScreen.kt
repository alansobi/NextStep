package com.example.ui.ai

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DataObject
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.ViewAgenda
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.ui.theme.AccentAmber
import com.example.ui.theme.AccentEmerald
import com.example.ui.theme.AccentEmeraldMuted
import com.example.ui.theme.AccentIndigo
import com.example.ui.theme.AccentIndigoLight
import com.example.ui.theme.AccentIndigoMuted
import com.example.ui.theme.AccentSky
import com.example.ui.theme.BorderHairline
import com.example.ui.theme.BorderStrong
import com.example.ui.theme.ElevatedSurface
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.TabularMetricTextStyle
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
    val context = LocalContext.current

    LaunchedEffect(viewModel) {
        viewModel.feedbackEvents.collect { event ->
            val message = when (event) {
                AiFeedbackEvent.NoteSaved -> context.getString(R.string.feedback_ai_note_saved)
                AiFeedbackEvent.NoteCleared -> context.getString(R.string.feedback_ai_note_cleared)
                AiFeedbackEvent.ContextCopied -> context.getString(R.string.feedback_ai_context_copied)
            }
            snackbarHostState.showSnackbar(
                message = message,
                duration = SnackbarDuration.Short,
            )
        }
    }

    val snapshot = uiState.contextSnapshot
    val hasSavedNote = snapshot.userPreferencesNote.isNotBlank()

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
            // Top bar with "Note" outlined button
            Row(
                modifier = Modifier
                    .fillMaxWidth()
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

                OutlinedButton(
                    onClick = viewModel::openNoteDialog,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(
                        1.dp,
                        if (hasSavedNote) AccentIndigo.copy(alpha = 0.75f) else BorderStrong,
                    ),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = if (hasSavedNote) AccentIndigoMuted else ObsidianBackground,
                        contentColor = TextPrimary,
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("ai_note_button"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.EditNote,
                        contentDescription = stringResource(R.string.cd_ai_note_button),
                        tint = if (hasSavedNote) AccentIndigoLight else TextPrimary,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.ai_note_button),
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1,
                    )
                    if (hasSavedNote) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(AccentEmerald),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            AiContextStatusStrip(
                activeRecords = snapshot.activeRecordCount,
                hasSavedNote = hasSavedNote,
                showRawPayload = uiState.showRawPayload,
                onTogglePayload = viewModel::toggleRawPayload,
                onCopyPayload = {
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                    clipboard?.setPrimaryClip(
                        ClipData.newPlainText("NextStep AI Context", snapshot.toPromptPayload()),
                    )
                    viewModel.notifyContextCopied()
                },
                modifier = Modifier.padding(horizontal = horizontalPad),
            )

            Spacer(modifier = Modifier.height(12.dp))

            AnimatedContent(
                targetState = uiState.showRawPayload,
                transitionSpec = {
                    (fadeIn(tween(240, easing = FastOutSlowInEasing)) +
                        scaleIn(initialScale = 0.985f, animationSpec = tween(240, easing = FastOutSlowInEasing)))
                        .togetherWith(fadeOut(tween(180, easing = FastOutSlowInEasing)))
                },
                modifier = Modifier.weight(1f),
                label = "ai_preview_mode",
            ) { showRaw ->
                if (showRaw) {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = horizontalPad,
                            end = horizontalPad,
                            bottom = 24.dp,
                        ),
                    ) {
                        item(key = "raw_payload") {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(ElevatedSurface)
                                    .border(1.dp, BorderHairline, RoundedCornerShape(14.dp))
                                    .padding(14.dp)
                                    .testTag("ai_raw_payload_card"),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = stringResource(R.string.ai_payload_header),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = AccentIndigoLight,
                                )
                                Text(
                                    text = snapshot.toPromptPayload(),
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 11.sp,
                                        lineHeight = 16.sp,
                                    ),
                                    color = TextPrimary,
                                )
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = horizontalPad,
                            end = horizontalPad,
                            bottom = 24.dp,
                        ),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        item(key = "note_preview") {
                            AiPreferencesNoteCard(
                                note = snapshot.userPreferencesNote,
                                expanded = AiContextSectionId.PREFERENCES_NOTE in uiState.expandedSections,
                                onToggleExpand = { viewModel.toggleSection(AiContextSectionId.PREFERENCES_NOTE) },
                                onOpenNoteDialog = viewModel::openNoteDialog,
                                modifier = Modifier.animateItem(),
                            )
                        }

                        item(key = "today_hydration_preview") {
                            AiTodayHydrationCard(
                                snapshot = snapshot,
                                expanded = AiContextSectionId.TODAY_HYDRATION in uiState.expandedSections,
                                onToggleExpand = { viewModel.toggleSection(AiContextSectionId.TODAY_HYDRATION) },
                                modifier = Modifier.animateItem(),
                            )
                        }

                        item(key = "academics_preview") {
                            AiAcademicsCard(
                                snapshot = snapshot,
                                expanded = AiContextSectionId.ACADEMICS in uiState.expandedSections,
                                onToggleExpand = { viewModel.toggleSection(AiContextSectionId.ACADEMICS) },
                                modifier = Modifier.animateItem(),
                            )
                        }

                        item(key = "fitness_sleep_preview") {
                            AiFitnessSleepCard(
                                snapshot = snapshot,
                                expanded = AiContextSectionId.FITNESS_SLEEP in uiState.expandedSections,
                                onToggleExpand = { viewModel.toggleSection(AiContextSectionId.FITNESS_SLEEP) },
                                modifier = Modifier.animateItem(),
                            )
                        }

                        item(key = "vault_wishlist_preview") {
                            AiVaultWishlistCard(
                                snapshot = snapshot,
                                expanded = AiContextSectionId.VAULT_WISHLIST in uiState.expandedSections,
                                onToggleExpand = { viewModel.toggleSection(AiContextSectionId.VAULT_WISHLIST) },
                                modifier = Modifier.animateItem(),
                            )
                        }

                        item(key = "privacy_footnote") {
                            Text(
                                text = stringResource(R.string.ai_privacy_footnote),
                                style = TabularMicroTextStyle.copy(fontSize = 10.sp),
                                color = TextTertiary,
                                modifier = Modifier
                                    .padding(horizontal = 4.dp, vertical = 2.dp)
                                    .animateItem(),
                            )
                        }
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

    if (uiState.isNoteDialogOpen) {
        AiPreferencesNoteDialog(
            draft = uiState.noteDraft,
            hasSavedNote = hasSavedNote,
            onDraftChange = viewModel::updateNoteDraft,
            onClear = viewModel::clearSavedNote,
            onDismiss = viewModel::closeNoteDialog,
            onSave = viewModel::saveNote,
        )
    }
}

@Composable
private fun AiContextStatusStrip(
    activeRecords: Int,
    hasSavedNote: Boolean,
    showRawPayload: Boolean,
    onTogglePayload: () -> Unit,
    onCopyPayload: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val stripBrush = remember {
        Brush.linearGradient(
            colors = listOf(Color(0xFF17171D), ElevatedSurface),
        )
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(stripBrush)
            .border(1.dp, BorderHairline, RoundedCornerShape(12.dp))
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(AccentEmeraldMuted)
                    .border(1.dp, AccentEmerald.copy(alpha = 0.4f), RoundedCornerShape(6.dp))
                    .padding(horizontal = 8.dp, vertical = 3.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(AccentEmerald),
                )
                Text(
                    text = stringResource(R.string.ai_context_badge),
                    style = TabularMicroTextStyle.copy(fontSize = 10.sp),
                    color = AccentEmerald,
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedButton(
                    onClick = onTogglePayload,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(
                        1.dp,
                        if (showRawPayload) AccentIndigo else BorderHairline,
                    ),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = if (showRawPayload) AccentIndigoMuted else ObsidianBackground,
                        contentColor = TextPrimary,
                    ),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("ai_toggle_payload_button"),
                ) {
                    Icon(
                        imageVector = if (showRawPayload) Icons.Outlined.ViewAgenda else Icons.Outlined.DataObject,
                        contentDescription = null,
                        tint = if (showRawPayload) AccentIndigoLight else TextSecondary,
                        modifier = Modifier.size(14.dp),
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = stringResource(if (showRawPayload) R.string.ai_view_cards else R.string.ai_view_payload),
                        style = TabularMicroTextStyle.copy(fontSize = 10.sp),
                    )
                }

                OutlinedButton(
                    onClick = onCopyPayload,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, BorderHairline),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = ObsidianBackground,
                        contentColor = TextPrimary,
                    ),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("ai_copy_payload_button"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ContentCopy,
                        contentDescription = stringResource(R.string.cd_copy_ai_payload),
                        tint = TextSecondary,
                        modifier = Modifier.size(14.dp),
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = stringResource(R.string.ai_copy_payload),
                        style = TabularMicroTextStyle.copy(fontSize = 10.sp),
                    )
                }
            }
        }

        Text(
            text = stringResource(R.string.ai_context_subtitle),
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary,
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            StatusStatCell(
                label = stringResource(R.string.ai_stat_synced),
                value = activeRecords.toString(),
                color = AccentSky,
            )
            StatusStatCell(
                label = stringResource(R.string.ai_stat_note),
                value = stringResource(if (hasSavedNote) R.string.ai_stat_note_set else R.string.ai_stat_note_empty),
                color = if (hasSavedNote) AccentEmerald else AccentAmber,
            )
            StatusStatCell(
                label = stringResource(R.string.ai_stat_privacy),
                value = stringResource(R.string.ai_stat_privacy_scope),
                color = AccentIndigoLight,
            )
        }
    }
}

@Composable
private fun StatusStatCell(
    label: String,
    value: String,
    color: Color,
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
            color = color,
        )
    }
}
