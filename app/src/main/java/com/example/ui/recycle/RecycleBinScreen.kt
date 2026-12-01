package com.example.ui.recycle

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.RestoreFromTrash
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.local.RecycleItemType
import com.example.data.local.RecycleSourceSection
import com.example.ui.theme.AccentAmber
import com.example.ui.theme.AccentAmberMuted
import com.example.ui.theme.AccentEmerald
import com.example.ui.theme.AccentEmeraldMuted
import com.example.ui.theme.AccentIndigo
import com.example.ui.theme.AccentIndigoLight
import com.example.ui.theme.AccentIndigoMuted
import com.example.ui.theme.AccentRose
import com.example.ui.theme.AccentRoseMuted
import com.example.ui.theme.AccentSky
import com.example.ui.theme.AccentSkyMuted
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
fun RecycleBinScreen(
    viewModel: RecycleBinViewModel,
    contentPadding: PaddingValues,
    onBack: () -> Unit,
    onNavigateToRestoredItem: (RecycleItemType) -> Unit,
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    var itemToDeleteForever by remember { mutableStateOf<RecycleBinItemUi?>(null) }

    LaunchedEffect(viewModel) {
        viewModel.feedbackEvents.collect { event ->
            when (event) {
                is RecycleFeedbackEvent.ItemRestored -> {
                    val result = snackbarHostState.showSnackbar(
                        message = context.getString(R.string.feedback_restored_item, event.title),
                        actionLabel = context.getString(R.string.action_open),
                        duration = SnackbarDuration.Short,
                    )
                    if (result == SnackbarResult.ActionPerformed) {
                        onNavigateToRestoredItem(event.itemType)
                    }
                }

                is RecycleFeedbackEvent.BinEmptied -> {
                    snackbarHostState.showSnackbar(
                        message = context.getString(R.string.feedback_bin_emptied),
                        duration = SnackbarDuration.Short,
                    )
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
        val columns = if (isTabletWidth) 2 else 1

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
                            .testTag("recycle_back_button"),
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
                        text = stringResource(R.string.recycle_header_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = TextPrimary,
                        modifier = Modifier.testTag("recycle_header_title"),
                    )
                }

                if (uiState.totalCount > 0) {
                    OutlinedButton(
                        onClick = viewModel::openEmptyBinDialog,
                        shape = RoundedCornerShape(9.dp),
                        border = BorderStroke(1.dp, AccentRose.copy(alpha = 0.5f)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = AccentRoseMuted,
                            contentColor = AccentRose,
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("empty_bin_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteForever,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = stringResource(R.string.recycle_empty_bin),
                            style = MaterialTheme.typography.labelMedium,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            RecycleSummaryStrip(
                totalCount = uiState.totalCount,
                expiringSoonCount = uiState.expiringSoonCount,
                modifier = Modifier.padding(horizontal = horizontalPad),
            )

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = horizontalPad),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val filters = listOf(
                    RecycleFilter.ALL to R.string.recycle_filter_all,
                    RecycleFilter.TODAY to R.string.recycle_filter_today,
                    RecycleFilter.ACADEMICS to R.string.recycle_filter_academics,
                    RecycleFilter.FITNESS to R.string.recycle_filter_fitness,
                    RecycleFilter.VAULT to R.string.recycle_filter_vault,
                )
                filters.forEach { (filter, labelRes) ->
                    val selected = uiState.activeFilter == filter
                    val interaction = remember { MutableInteractionSource() }
                    Box(
                        modifier = Modifier
                            .heightIn(min = 40.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (selected) AccentIndigoMuted else ElevatedSurface)
                            .border(
                                1.dp,
                                if (selected) AccentIndigo.copy(alpha = 0.7f) else BorderHairline,
                                RoundedCornerShape(8.dp),
                            )
                            .clickable(
                                interactionSource = interaction,
                                indication = ripple(bounded = true, color = AccentIndigo),
                                onClick = { viewModel.selectFilter(filter) },
                            )
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                            .testTag("recycle_filter_${filter.name.lowercase()}"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = stringResource(labelRes),
                            style = MaterialTheme.typography.labelMedium,
                            color = if (selected) AccentIndigoLight else TextSecondary,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            LazyVerticalGrid(
                columns = GridCells.Fixed(columns),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = horizontalPad,
                    end = horizontalPad,
                    bottom = 24.dp,
                ),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (uiState.items.isEmpty()) {
                    item(
                        key = "empty_recycle_bin",
                        span = { GridItemSpan(maxLineSpan) },
                    ) {
                        RecycleEmptyStateCard()
                    }
                } else {
                    items(
                        items = uiState.items,
                        key = { "recycle_${it.id}" },
                    ) { item ->
                        RecycleBinItemCard(
                            item = item,
                            onRestore = { viewModel.restoreItem(item.id) },
                            onDeleteForever = { itemToDeleteForever = item },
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
                action = data.visuals.actionLabel?.let { label ->
                    {
                        TextButton(onClick = { data.performAction() }) {
                            Text(
                                text = label,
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

    if (uiState.isEmptyBinDialogOpen) {
        AlertDialog(
            onDismissRequest = viewModel::closeEmptyBinDialog,
            containerColor = ElevatedSurface,
            title = {
                Text(
                    text = stringResource(R.string.recycle_dialog_empty_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary,
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.recycle_dialog_empty_message, uiState.totalCount),
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                )
            },
            confirmButton = {
                OutlinedButton(
                    onClick = viewModel::confirmEmptyBin,
                    shape = RoundedCornerShape(9.dp),
                    border = BorderStroke(1.dp, AccentRose.copy(alpha = 0.7f)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = ObsidianBackground,
                        contentColor = AccentRose,
                    ),
                ) {
                    Text(stringResource(R.string.recycle_empty_bin))
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::closeEmptyBinDialog) {
                    Text(stringResource(R.string.action_cancel), color = TextSecondary)
                }
            },
        )
    }

    itemToDeleteForever?.let { pending ->
        AlertDialog(
            onDismissRequest = { itemToDeleteForever = null },
            containerColor = ElevatedSurface,
            title = {
                Text(
                    text = stringResource(R.string.recycle_dialog_delete_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary,
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.recycle_dialog_delete_message, pending.title),
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                )
            },
            confirmButton = {
                OutlinedButton(
                    onClick = {
                        viewModel.deleteItemForever(pending.id)
                        itemToDeleteForever = null
                    },
                    shape = RoundedCornerShape(9.dp),
                    border = BorderStroke(1.dp, AccentRose.copy(alpha = 0.7f)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = ObsidianBackground,
                        contentColor = AccentRose,
                    ),
                ) {
                    Text(stringResource(R.string.action_delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { itemToDeleteForever = null }) {
                    Text(stringResource(R.string.action_cancel), color = TextSecondary)
                }
            },
        )
    }
}

@Composable
private fun RecycleSummaryStrip(
    totalCount: Int,
    expiringSoonCount: Int,
    modifier: Modifier = Modifier,
) {
    val stripBrush = remember {
        Brush.linearGradient(colors = listOf(Color(0xFF17171D), ElevatedSurface))
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(stripBrush)
            .border(1.dp, BorderHairline, RoundedCornerShape(10.dp))
            .padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RecycleStatCell(
            label = stringResource(R.string.recycle_stat_items),
            value = totalCount.toString(),
            color = if (totalCount > 0) AccentIndigoLight else TextPrimary,
        )
        RecycleStatCell(
            label = stringResource(R.string.recycle_stat_expiring),
            value = expiringSoonCount.toString(),
            color = if (expiringSoonCount > 0) AccentAmber else TextSecondary,
        )
        RecycleStatCell(
            label = stringResource(R.string.recycle_stat_window),
            value = stringResource(R.string.recycle_stat_window_value),
            color = AccentEmerald,
        )
    }
}

@Composable
private fun RecycleStatCell(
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

@Composable
private fun RecycleBinItemCard(
    item: RecycleBinItemUi,
    onRestore: () -> Unit,
    onDeleteForever: () -> Unit,
) {
    val cardShape = RoundedCornerShape(14.dp)
    val sectionColor = when (item.sourceSection) {
        RecycleSourceSection.TODAY -> AccentIndigoLight
        RecycleSourceSection.ACADEMICS -> AccentSky
        RecycleSourceSection.FITNESS -> AccentEmerald
        RecycleSourceSection.VAULT -> AccentAmber
    }
    val sectionBg = when (item.sourceSection) {
        RecycleSourceSection.TODAY -> AccentIndigoMuted
        RecycleSourceSection.ACADEMICS -> AccentSkyMuted
        RecycleSourceSection.FITNESS -> AccentEmeraldMuted
        RecycleSourceSection.VAULT -> AccentAmberMuted
    }
    val sectionLabel = when (item.sourceSection) {
        RecycleSourceSection.TODAY -> stringResource(R.string.recycle_filter_today)
        RecycleSourceSection.ACADEMICS -> stringResource(R.string.recycle_filter_academics)
        RecycleSourceSection.FITNESS -> stringResource(R.string.recycle_filter_fitness)
        RecycleSourceSection.VAULT -> stringResource(R.string.recycle_filter_vault)
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(ElevatedSurface)
            .border(1.dp, BorderHairline, cardShape)
            .padding(14.dp)
            .testTag("recycle_card_${item.id}"),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(sectionBg)
                    .border(1.dp, sectionColor.copy(alpha = 0.35f), RoundedCornerShape(6.dp))
                    .padding(horizontal = 8.dp, vertical = 3.dp),
            ) {
                Text(
                    text = sectionLabel,
                    style = TabularMicroTextStyle.copy(fontSize = 10.sp),
                    color = sectionColor,
                )
            }

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(if (item.isExpiringSoon) AccentRoseMuted else ObsidianBackground)
                    .border(
                        1.dp,
                        if (item.isExpiringSoon) AccentRose.copy(alpha = 0.45f) else BorderHairline,
                        RoundedCornerShape(6.dp),
                    )
                    .padding(horizontal = 8.dp, vertical = 3.dp),
            ) {
                Text(
                    text = item.expiresInLabel,
                    style = TabularMicroTextStyle.copy(fontSize = 10.sp),
                    color = if (item.isExpiringSoon) AccentRose else AccentAmber,
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = item.title,
            style = MaterialTheme.typography.titleMedium,
            color = TextPrimary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )

        Spacer(modifier = Modifier.height(4.dp))

        if (item.isProtectedPhysique) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Lock,
                    contentDescription = null,
                    tint = AccentAmber,
                    modifier = Modifier.size(13.dp),
                )
                Text(
                    text = stringResource(R.string.recycle_physique_protected),
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        } else if (item.subtitle.isNotBlank()) {
            Text(
                text = item.subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Spacer(modifier = Modifier.height(4.dp))

        Text(
            text = item.deletedAgoLabel,
            style = TabularMicroTextStyle.copy(fontSize = 10.sp),
            color = TextTertiary,
        )

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedButton(
                onClick = onRestore,
                shape = RoundedCornerShape(9.dp),
                border = BorderStroke(1.dp, AccentIndigo),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = AccentIndigoMuted,
                    contentColor = TextPrimary,
                ),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("restore_recycle_${item.id}"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Restore,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.recycle_restore),
                    style = MaterialTheme.typography.labelMedium,
                )
            }

            OutlinedButton(
                onClick = onDeleteForever,
                shape = RoundedCornerShape(9.dp),
                border = BorderStroke(1.dp, AccentRose.copy(alpha = 0.45f)),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = ObsidianBackground,
                    contentColor = AccentRose,
                ),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("delete_forever_recycle_${item.id}"),
            ) {
                Icon(
                    imageVector = Icons.Outlined.DeleteForever,
                    contentDescription = stringResource(R.string.recycle_delete_forever),
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}

@Composable
private fun RecycleEmptyStateCard() {
    val cardBrush = remember {
        Brush.linearGradient(colors = listOf(Color(0xFF17171D), ElevatedSurface))
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(cardBrush)
            .border(1.dp, BorderHairline, RoundedCornerShape(14.dp))
            .padding(horizontal = 24.dp, vertical = 34.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(AccentIndigoMuted)
                .border(1.dp, AccentIndigo.copy(alpha = 0.35f), RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Outlined.RestoreFromTrash,
                contentDescription = null,
                tint = AccentIndigoLight,
                modifier = Modifier.size(22.dp),
            )
        }
        Text(
            text = stringResource(R.string.recycle_empty_title),
            style = MaterialTheme.typography.titleMedium,
            color = TextPrimary,
            textAlign = TextAlign.Center,
        )
        Text(
            text = stringResource(R.string.recycle_empty_message),
            style = MaterialTheme.typography.bodySmall,
            color = TextTertiary,
            textAlign = TextAlign.Center,
        )
    }
}
