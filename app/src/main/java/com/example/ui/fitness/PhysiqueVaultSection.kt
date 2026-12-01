package com.example.ui.fitness

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.Compare
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.example.R
import com.example.ui.theme.AccentAmber
import com.example.ui.theme.AccentAmberMuted
import com.example.ui.theme.AccentEmerald
import com.example.ui.theme.AccentEmeraldMuted
import com.example.ui.theme.AccentIndigo
import com.example.ui.theme.AccentIndigoLight
import com.example.ui.theme.AccentIndigoMuted
import com.example.ui.theme.AccentRose
import com.example.ui.theme.AccentSky
import com.example.ui.theme.AccentSkyMuted
import com.example.ui.theme.BorderHairline
import com.example.ui.theme.BorderStrong
import com.example.ui.theme.ElevatedSurface
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.SubtleSurface
import com.example.ui.theme.TabularMetricTextStyle
import com.example.ui.theme.TabularMicroTextStyle
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary
import com.example.util.AcademicFormatters
import com.example.util.PhotoCodec
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun PhysiqueVaultSection(
    uiState: FitnessUiState,
    isTabletWidth: Boolean,
    horizontalPad: Dp,
    onAppendPinDigit: (Char) -> Unit,
    onBackspacePin: () -> Unit,
    onLockVault: () -> Unit,
    onOpenUpdatePin: () -> Unit,
    onCloseUpdatePin: () -> Unit,
    onNewPinDraftChange: (String) -> Unit,
    onSubmitNewPin: () -> Unit,
    onToggleCompareMode: () -> Unit,
    onSelectLeftCompare: (Int) -> Unit,
    onSelectRightCompare: (Int) -> Unit,
    onOpenAddPhoto: () -> Unit,
    onCloseAddPhoto: () -> Unit,
    onPhotoDataUrlReady: (String) -> Unit,
    onPhotoDateSelected: (Long) -> Unit,
    onWeightDraftChange: (String) -> Unit,
    onNotesDraftChange: (String) -> Unit,
    onSubmitVaultPhoto: () -> Unit,
    onDeletePhysiqueEntry: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    AnimatedContent(
        targetState = uiState.isVaultUnlocked,
        transitionSpec = {
            (fadeIn(tween(300, easing = FastOutSlowInEasing)) +
                scaleIn(initialScale = 0.98f, animationSpec = tween(300, easing = FastOutSlowInEasing)))
                .togetherWith(fadeOut(tween(200, easing = FastOutSlowInEasing)))
        },
        modifier = modifier,
        label = "physique_vault_unlock",
    ) { unlocked ->
        if (!unlocked) {
            VaultPinGateOverlay(
                pinLength = uiState.pinInput.length,
                pinError = uiState.pinError,
                horizontalPad = horizontalPad,
                onAppendDigit = onAppendPinDigit,
                onBackspace = onBackspacePin,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            UnlockedPhysiqueVault(
                uiState = uiState,
                isTabletWidth = isTabletWidth,
                horizontalPad = horizontalPad,
                onLockVault = onLockVault,
                onOpenUpdatePin = onOpenUpdatePin,
                onToggleCompareMode = onToggleCompareMode,
                onSelectLeftCompare = onSelectLeftCompare,
                onSelectRightCompare = onSelectRightCompare,
                onOpenAddPhoto = onOpenAddPhoto,
                onDeletePhysiqueEntry = onDeletePhysiqueEntry,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }

    if (uiState.isUpdatePinDialogOpen) {
        UpdatePinDialog(
            pinDraft = uiState.newPinDraft,
            onPinDraftChange = onNewPinDraftChange,
            onDismiss = onCloseUpdatePin,
            onConfirm = onSubmitNewPin,
        )
    }

    if (uiState.addVaultPhotoModal.isOpen) {
        AddVaultPhotoSheet(
            modalState = uiState.addVaultPhotoModal,
            onPhotoDataUrlReady = onPhotoDataUrlReady,
            onDateSelected = onPhotoDateSelected,
            onWeightChange = onWeightDraftChange,
            onNotesChange = onNotesDraftChange,
            onDismiss = onCloseAddPhoto,
            onSubmit = onSubmitVaultPhoto,
        )
    }
}

@Composable
private fun VaultPinGateOverlay(
    pinLength: Int,
    pinError: Boolean,
    horizontalPad: Dp,
    onAppendDigit: (Char) -> Unit,
    onBackspace: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = horizontalPad, vertical = 12.dp),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 420.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(ElevatedSurface)
                .border(1.dp, BorderHairline, RoundedCornerShape(16.dp))
                .padding(horizontal = 20.dp, vertical = 22.dp)
                .testTag("vault_pin_gate"),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(AccentIndigoMuted)
                    .border(1.dp, AccentIndigo.copy(alpha = 0.45f), RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = null,
                    tint = AccentIndigoLight,
                    modifier = Modifier.size(20.dp),
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = stringResource(R.string.vault_pin_title),
                style = MaterialTheme.typography.labelSmall,
                color = AccentIndigoLight,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.vault_pin_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
                textAlign = TextAlign.Center,
            )

            Spacer(modifier = Modifier.height(18.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                repeat(4) { idx ->
                    val filled = idx < pinLength
                    val dotColor by animateColorAsState(
                        targetValue = when {
                            pinError -> AccentRose
                            filled -> AccentIndigo
                            else -> Color.Transparent
                        },
                        label = "pin_dot_fill",
                    )
                    val borderColor by animateColorAsState(
                        targetValue = when {
                            pinError -> AccentRose
                            filled -> AccentIndigo
                            else -> BorderStrong
                        },
                        label = "pin_dot_border",
                    )
                    Box(
                        modifier = Modifier
                            .size(14.dp)
                            .clip(CircleShape)
                            .background(dotColor)
                            .border(1.5.dp, borderColor, CircleShape)
                            .testTag("vault_pin_dot_$idx"),
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = if (pinError) stringResource(R.string.vault_pin_error) else "",
                style = MaterialTheme.typography.bodySmall,
                color = AccentRose,
                modifier = Modifier.heightIn(min = 18.dp),
            )

            Spacer(modifier = Modifier.height(10.dp))

            val rows = listOf(
                listOf('1', '2', '3'),
                listOf('4', '5', '6'),
                listOf('7', '8', '9'),
            )
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                rows.forEach { rowDigits ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        rowDigits.forEach { digit ->
                            PinKeypadKey(
                                label = digit.toString(),
                                onClick = { onAppendDigit(digit) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("vault_pin_key_$digit"),
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Spacer(modifier = Modifier.weight(1f))
                    PinKeypadKey(
                        label = "0",
                        onClick = { onAppendDigit('0') },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("vault_pin_key_0"),
                    )
                    val backspaceInteraction = remember { MutableInteractionSource() }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 56.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(ObsidianBackground)
                            .border(1.dp, BorderHairline, RoundedCornerShape(12.dp))
                            .clickable(
                                interactionSource = backspaceInteraction,
                                indication = ripple(bounded = true, color = AccentIndigo),
                                onClick = onBackspace,
                            )
                            .testTag("vault_pin_backspace"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Backspace,
                            contentDescription = stringResource(R.string.cd_backspace_pin),
                            tint = TextSecondary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = stringResource(R.string.vault_pin_default_hint),
                style = TabularMicroTextStyle.copy(fontSize = 11.sp),
                color = TextTertiary,
            )
        }
    }
}

@Composable
private fun PinKeypadKey(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interaction = remember { MutableInteractionSource() }
    val keyBrush = remember {
        Brush.verticalGradient(
            colors = listOf(Color(0xFF18181F), ObsidianBackground),
        )
    }
    Box(
        modifier = modifier
            .heightIn(min = 56.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(keyBrush)
            .border(1.dp, BorderHairline, RoundedCornerShape(12.dp))
            .clickable(
                interactionSource = interaction,
                indication = ripple(bounded = true, color = AccentIndigo),
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = TabularMetricTextStyle.copy(fontSize = 20.sp),
            color = TextPrimary,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun UnlockedPhysiqueVault(
    uiState: FitnessUiState,
    isTabletWidth: Boolean,
    horizontalPad: Dp,
    onLockVault: () -> Unit,
    onOpenUpdatePin: () -> Unit,
    onToggleCompareMode: () -> Unit,
    onSelectLeftCompare: (Int) -> Unit,
    onSelectRightCompare: (Int) -> Unit,
    onOpenAddPhoto: () -> Unit,
    onDeletePhysiqueEntry: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val columns = if (isTabletWidth) 2 else 1

    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = horizontalPad),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                VaultOutlinedIconButton(
                    icon = Icons.Rounded.Lock,
                    contentDescription = stringResource(R.string.vault_lock_button),
                    onClick = onLockVault,
                    borderColor = BorderStrong,
                    tint = TextPrimary,
                    modifier = Modifier.testTag("vault_lock_button"),
                )
                VaultOutlinedIconButton(
                    icon = Icons.Rounded.Key,
                    contentDescription = stringResource(R.string.vault_update_pin),
                    onClick = onOpenUpdatePin,
                    borderColor = BorderHairline,
                    tint = TextSecondary,
                    modifier = Modifier.testTag("vault_update_pin_button"),
                )
                VaultOutlinedIconButton(
                    icon = if (uiState.isCompareMode) Icons.Rounded.GridView else Icons.Rounded.Compare,
                    contentDescription = stringResource(
                        if (uiState.isCompareMode) R.string.vault_gallery_mode else R.string.vault_compare_mode,
                    ),
                    onClick = onToggleCompareMode,
                    containerColor = if (uiState.isCompareMode) AccentIndigoMuted else ObsidianBackground,
                    borderColor = if (uiState.isCompareMode) AccentIndigo.copy(alpha = 0.7f) else BorderHairline,
                    tint = if (uiState.isCompareMode) AccentIndigoLight else TextSecondary,
                    modifier = Modifier.testTag("vault_compare_toggle_button"),
                )
            }

            VaultOutlinedIconButton(
                icon = Icons.Rounded.Add,
                contentDescription = stringResource(R.string.cd_add_physique_photo),
                onClick = onOpenAddPhoto,
                borderColor = BorderStrong,
                tint = TextPrimary,
                modifier = Modifier.testTag("vault_add_photo_button"),
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        AnimatedContent(
            targetState = uiState.isCompareMode,
            transitionSpec = {
                (fadeIn(tween(240, easing = FastOutSlowInEasing)) +
                    scaleIn(initialScale = 0.985f, animationSpec = tween(240, easing = FastOutSlowInEasing)))
                    .togetherWith(fadeOut(tween(180, easing = FastOutSlowInEasing)))
            },
            modifier = Modifier.weight(1f),
            label = "physique_compare_mode",
        ) { isCompare ->
            if (isCompare) {
                PhysiqueCompareView(
                    entries = uiState.physiqueEntries,
                    leftEntry = uiState.leftCompareEntry,
                    rightEntry = uiState.rightCompareEntry,
                    weightDeltaLabel = uiState.weightDeltaLabel,
                    weightDeltaPositive = uiState.weightDeltaPositive,
                    horizontalPad = horizontalPad,
                    onSelectLeft = onSelectLeftCompare,
                    onSelectRight = onSelectRightCompare,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(columns),
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = horizontalPad,
                        end = horizontalPad,
                        bottom = 20.dp,
                    ),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    if (uiState.physiqueEntries.isEmpty()) {
                        item(
                            key = "empty_vault",
                            span = { GridItemSpan(maxLineSpan) },
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(ElevatedSurface)
                                    .border(1.dp, BorderHairline, RoundedCornerShape(14.dp))
                                    .padding(horizontal = 20.dp, vertical = 28.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = stringResource(R.string.vault_empty_message),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextTertiary,
                                    textAlign = TextAlign.Center,
                                )
                            }
                        }
                    } else {
                        items(
                            items = uiState.physiqueEntries,
                            key = { "physique_${it.id}" },
                        ) { entry ->
                            PhysiqueEntryCard(
                                entry = entry,
                                onDelete = { onDeletePhysiqueEntry(entry.id) },
                                modifier = Modifier.animateItem(),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PhysiqueEntryCard(
    entry: PhysiqueEntryUi,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cardShape = RoundedCornerShape(14.dp)
    val imageBitmap = remember(entry.photoDataUrl) {
        PhotoCodec.dataUrlToImageBitmap(entry.photoDataUrl)
    }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(ElevatedSurface)
            .border(1.dp, BorderHairline, cardShape)
            .testTag("physique_card_${entry.id}"),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(4f / 3f)
                .background(ObsidianBackground),
            contentAlignment = Alignment.Center,
        ) {
            if (imageBitmap != null) {
                Image(
                    bitmap = imageBitmap,
                    contentDescription = "${entry.dateLabel} ${entry.weightLabel}",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Icon(
                    imageVector = Icons.Outlined.PhotoLibrary,
                    contentDescription = null,
                    tint = TextTertiary,
                    modifier = Modifier.size(28.dp),
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 6.dp, top = 10.dp, bottom = 12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f),
                ) {
                    Text(
                        text = entry.dateLabel,
                        style = TabularMicroTextStyle.copy(fontSize = 12.sp),
                        color = TextPrimary,
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(AccentSkyMuted)
                            .border(1.dp, AccentSky.copy(alpha = 0.35f), RoundedCornerShape(6.dp))
                            .padding(horizontal = 7.dp, vertical = 2.dp),
                    ) {
                        Text(
                            text = entry.weightLabel,
                            style = TabularMicroTextStyle.copy(fontSize = 11.sp),
                            color = AccentSky,
                        )
                    }
                }

                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.testTag("delete_physique_${entry.id}"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = stringResource(R.string.cd_delete_vault_entry),
                        tint = TextTertiary,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }

            if (entry.notes.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = entry.notes,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(end = 8.dp),
                )
            }
        }
    }
}

@Composable
private fun PhysiqueCompareView(
    entries: List<PhysiqueEntryUi>,
    leftEntry: PhysiqueEntryUi?,
    rightEntry: PhysiqueEntryUi?,
    weightDeltaLabel: String?,
    weightDeltaPositive: Boolean?,
    horizontalPad: Dp,
    onSelectLeft: (Int) -> Unit,
    onSelectRight: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(horizontal = horizontalPad)
            .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (entries.size < 2) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(ElevatedSurface)
                    .border(1.dp, BorderHairline, RoundedCornerShape(14.dp))
                    .padding(horizontal = 20.dp, vertical = 28.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(R.string.vault_compare_need_two),
                    style = MaterialTheme.typography.bodySmall,
                    color = TextTertiary,
                    textAlign = TextAlign.Center,
                )
            }
            return
        }

        if (weightDeltaLabel != null) {
            val deltaColor = when (weightDeltaPositive) {
                true -> AccentAmber
                false -> AccentEmerald
                null -> TextSecondary
            }
            val deltaBg = when (weightDeltaPositive) {
                true -> AccentAmberMuted
                false -> AccentEmeraldMuted
                null -> SubtleSurface
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(ElevatedSurface)
                    .border(1.dp, BorderHairline, RoundedCornerShape(12.dp))
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.vault_weight_delta),
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(deltaBg)
                        .border(1.dp, deltaColor.copy(alpha = 0.4f), RoundedCornerShape(6.dp))
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = weightDeltaLabel,
                        style = TabularMetricTextStyle.copy(fontSize = 14.sp),
                        color = deltaColor,
                        modifier = Modifier.testTag("vault_weight_delta_value"),
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            CompareSlotCard(
                slotLabel = stringResource(R.string.vault_compare_before),
                selectedEntry = leftEntry,
                allEntries = entries,
                onSelectEntry = onSelectLeft,
                testTagPrefix = "compare_left",
                modifier = Modifier.weight(1f),
            )
            CompareSlotCard(
                slotLabel = stringResource(R.string.vault_compare_after),
                selectedEntry = rightEntry,
                allEntries = entries,
                onSelectEntry = onSelectRight,
                testTagPrefix = "compare_right",
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun CompareSlotCard(
    slotLabel: String,
    selectedEntry: PhysiqueEntryUi?,
    allEntries: List<PhysiqueEntryUi>,
    onSelectEntry: (Int) -> Unit,
    testTagPrefix: String,
    modifier: Modifier = Modifier,
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val cardShape = RoundedCornerShape(12.dp)
    val bitmap = remember(selectedEntry?.photoDataUrl) {
        selectedEntry?.photoDataUrl?.let { PhotoCodec.dataUrlToImageBitmap(it) }
    }

    Column(
        modifier = modifier
            .clip(cardShape)
            .background(ElevatedSurface)
            .border(1.dp, BorderHairline, cardShape)
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = slotLabel,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            color = TextTertiary,
        )

        Box(modifier = Modifier.fillMaxWidth()) {
            val interaction = remember { MutableInteractionSource() }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(ObsidianBackground)
                    .border(1.dp, BorderStrong, RoundedCornerShape(8.dp))
                    .clickable(
                        interactionSource = interaction,
                        indication = ripple(bounded = true, color = AccentIndigo),
                        onClick = { menuExpanded = true },
                    )
                    .padding(horizontal = 10.dp, vertical = 8.dp)
                    .testTag("${testTagPrefix}_dropdown"),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = selectedEntry?.dateLabel ?: "—",
                    style = TabularMicroTextStyle.copy(fontSize = 11.sp),
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Icon(
                    imageVector = Icons.Rounded.ArrowDropDown,
                    contentDescription = null,
                    tint = TextSecondary,
                    modifier = Modifier.size(18.dp),
                )
            }

            DropdownMenu(
                expanded = menuExpanded,
                onDismissRequest = { menuExpanded = false },
                modifier = Modifier.background(ElevatedSurface),
            ) {
                allEntries.forEach { entry ->
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = "${entry.dateLabel} · ${entry.weightLabel}",
                                style = TabularMicroTextStyle.copy(fontSize = 12.sp),
                                color = TextPrimary,
                            )
                        },
                        onClick = {
                            onSelectEntry(entry.id)
                            menuExpanded = false
                        },
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(3f / 4f)
                .clip(RoundedCornerShape(8.dp))
                .background(ObsidianBackground),
            contentAlignment = Alignment.Center,
        ) {
            if (bitmap != null) {
                Image(
                    bitmap = bitmap,
                    contentDescription = selectedEntry?.dateLabel,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }

        if (selectedEntry != null) {
            Text(
                text = selectedEntry.weightLabel,
                style = TabularMetricTextStyle.copy(fontSize = 15.sp),
                color = AccentSky,
            )
            if (selectedEntry.notes.isNotBlank()) {
                Text(
                    text = selectedEntry.notes,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun UpdatePinDialog(
    pinDraft: String,
    onPinDraftChange: (String) -> Unit,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ElevatedSurface,
        title = {
            Text(
                text = stringResource(R.string.vault_dialog_pin_title),
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary,
            )
        },
        text = {
            OutlinedTextField(
                value = pinDraft,
                onValueChange = onPinDraftChange,
                label = { Text(stringResource(R.string.vault_field_new_pin)) },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                colors = vaultFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("vault_new_pin_input"),
            )
        },
        confirmButton = {
            val enabled = pinDraft.length == 4
            OutlinedButton(
                onClick = onConfirm,
                enabled = enabled,
                shape = RoundedCornerShape(9.dp),
                border = BorderStroke(1.dp, if (enabled) AccentIndigo else BorderHairline),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = if (enabled) AccentIndigoMuted else ObsidianBackground,
                    contentColor = TextPrimary,
                    disabledContainerColor = ObsidianBackground,
                    disabledContentColor = TextTertiary,
                ),
            ) {
                Text(stringResource(R.string.action_confirm))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel), color = TextSecondary)
            }
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddVaultPhotoSheet(
    modalState: AddVaultPhotoModalState,
    onPhotoDataUrlReady: (String) -> Unit,
    onDateSelected: (Long) -> Unit,
    onWeightChange: (String) -> Unit,
    onNotesChange: (String) -> Unit,
    onDismiss: () -> Unit,
    onSubmit: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showDatePicker by remember { mutableStateOf(false) }
    var isProcessingPhoto by remember { mutableStateOf(false) }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }

    val handleSelectedUri: (Uri?) -> Unit = { uri ->
        if (uri != null) {
            scope.launch {
                isProcessingPhoto = true
                val dataUrl = withContext(Dispatchers.IO) {
                    PhotoCodec.uriToCompressedDataUrl(context, uri)
                }
                isProcessingPhoto = false
                if (dataUrl != null) {
                    onPhotoDataUrlReady(dataUrl)
                }
            }
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        handleSelectedUri(uri)
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture(),
    ) { success ->
        val capturedUri = pendingCameraUri
        if (success && capturedUri != null) {
            handleSelectedUri(capturedUri)
        }
    }

    val previewBitmap = remember(modalState.photoDataUrl) {
        modalState.photoDataUrl?.let { PhotoCodec.dataUrlToImageBitmap(it) }
    }
    val weightValid = modalState.weightDraft.toFloatOrNull()?.let { it > 0f } == true
    val canSubmit = modalState.photoDataUrl != null && weightValid && !isProcessingPhoto

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        sheetMaxWidth = 560.dp,
        containerColor = ElevatedSurface,
        contentColor = TextPrimary,
        scrimColor = Color.Black.copy(alpha = 0.72f),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
        ) {
            Text(
                text = stringResource(R.string.vault_modal_add_title),
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary,
            )
            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                        )
                    },
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, BorderStrong),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = ObsidianBackground,
                        contentColor = TextPrimary,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("vault_pick_gallery_button"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.PhotoLibrary,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.vault_pick_gallery),
                        style = MaterialTheme.typography.labelMedium,
                    )
                }

                OutlinedButton(
                    onClick = {
                        val cameraDir = File(context.cacheDir, "vault_camera").apply { mkdirs() }
                        val tempFile = File(cameraDir, "capture_${System.currentTimeMillis()}.jpg")
                        val uri = FileProvider.getUriForFile(
                            context,
                            "${context.packageName}.fileprovider",
                            tempFile,
                        )
                        pendingCameraUri = uri
                        runCatching { cameraLauncher.launch(uri) }
                    },
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, BorderStrong),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = ObsidianBackground,
                        contentColor = TextPrimary,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("vault_take_photo_button"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.PhotoCamera,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.vault_take_photo),
                        style = MaterialTheme.typography.labelMedium,
                    )
                }
            }

            if (isProcessingPhoto || previewBitmap != null) {
                Spacer(modifier = Modifier.height(12.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(160.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(ObsidianBackground)
                        .border(1.dp, BorderHairline, RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    if (isProcessingPhoto) {
                        CircularProgressIndicator(
                            color = AccentIndigo,
                            modifier = Modifier.size(28.dp),
                        )
                    } else if (previewBitmap != null) {
                        Image(
                            bitmap = previewBitmap,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedButton(
                    onClick = { showDatePicker = true },
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, BorderHairline),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = ObsidianBackground,
                        contentColor = TextPrimary,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 56.dp),
                ) {
                    Text(
                        text = AcademicFormatters.formatDueDateShort(modalState.dateEpochMs),
                        style = TabularMicroTextStyle.copy(fontSize = 12.sp),
                    )
                }

                OutlinedTextField(
                    value = modalState.weightDraft,
                    onValueChange = onWeightChange,
                    label = { Text(stringResource(R.string.vault_field_weight)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    colors = vaultFieldColors(),
                    modifier = Modifier.weight(1f),
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = modalState.notesDraft,
                onValueChange = onNotesChange,
                label = { Text(stringResource(R.string.vault_field_notes)) },
                placeholder = { Text(stringResource(R.string.vault_placeholder_notes), color = TextTertiary) },
                maxLines = 3,
                colors = vaultFieldColors(),
                modifier = Modifier.fillMaxWidth(),
            )

            Spacer(modifier = Modifier.height(20.dp))

            OutlinedButton(
                onClick = onSubmit,
                enabled = canSubmit,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, if (canSubmit) AccentIndigo else BorderHairline),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = if (canSubmit) AccentIndigoMuted else ObsidianBackground,
                    contentColor = TextPrimary,
                    disabledContainerColor = ObsidianBackground,
                    disabledContentColor = TextTertiary,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("vault_save_entry_button"),
            ) {
                Text(stringResource(R.string.vault_save_entry))
            }
        }
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = modalState.dateEpochMs,
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            colors = DatePickerDefaults.colors(containerColor = ElevatedSurface),
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let(onDateSelected)
                        showDatePicker = false
                    },
                ) {
                    Text(stringResource(R.string.action_confirm), color = AccentIndigo)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text(stringResource(R.string.action_cancel), color = TextSecondary)
                }
            },
        ) {
            DatePicker(
                state = datePickerState,
                colors = DatePickerDefaults.colors(
                    containerColor = ElevatedSurface,
                    titleContentColor = TextPrimary,
                    headlineContentColor = TextPrimary,
                    weekdayContentColor = TextSecondary,
                    dayContentColor = TextPrimary,
                    selectedDayContainerColor = AccentIndigo,
                    selectedDayContentColor = TextPrimary,
                    todayContentColor = AccentIndigo,
                    todayDateBorderColor = AccentIndigo,
                ),
            )
        }
    }
}

@Composable
private fun VaultOutlinedIconButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    borderColor: Color,
    tint: Color,
    modifier: Modifier = Modifier,
    containerColor: Color = ObsidianBackground,
) {
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .size(48.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(containerColor)
            .border(1.dp, borderColor, RoundedCornerShape(10.dp))
            .clickable(
                interactionSource = interaction,
                indication = ripple(bounded = true, color = AccentIndigo),
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(19.dp),
        )
    }
}

@Composable
private fun vaultFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = AccentIndigo,
    unfocusedBorderColor = BorderStrong,
    focusedTextColor = TextPrimary,
    unfocusedTextColor = TextPrimary,
    cursorColor = AccentIndigo,
    focusedLabelColor = AccentIndigo,
    unfocusedLabelColor = TextSecondary,
    focusedContainerColor = ObsidianBackground,
    unfocusedContainerColor = ObsidianBackground,
)
