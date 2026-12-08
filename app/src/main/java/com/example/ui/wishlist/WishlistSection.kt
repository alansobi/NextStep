package com.example.ui.wishlist

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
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
import com.example.ui.theme.AccentViolet
import com.example.ui.theme.AccentVioletMuted
import com.example.ui.theme.BorderHairline
import com.example.ui.theme.ElevatedSurface
import com.example.ui.theme.TabularMicroTextStyle
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary
import java.util.Locale

private val TAG_COLOR_PAIRS: List<Pair<Color, Color>> = listOf(
    AccentSky to AccentSkyMuted,
    AccentIndigoLight to AccentIndigoMuted,
    AccentEmerald to AccentEmeraldMuted,
    AccentAmber to AccentAmberMuted,
    AccentViolet to AccentVioletMuted,
    AccentRose to AccentRoseMuted,
)

private fun tagAccentPair(tag: String): Pair<Color, Color> {
    val idx = (tag.lowercase(Locale.US).hashCode() and 0x7FFFFFFF) % TAG_COLOR_PAIRS.size
    return TAG_COLOR_PAIRS[idx]
}

@Composable
fun WishlistSection(
    items: List<WishlistItemUi>,
    availableTags: List<String>,
    activeFilter: String?,
    isTabletWidth: Boolean,
    horizontalPad: Dp,
    onSelectFilter: (String?) -> Unit,
    onOpenAddTag: () -> Unit,
    onRequestDeleteTag: (String) -> Unit,
    onOpenLink: (String) -> Unit,
    onEditItem: (WishlistItemUi) -> Unit,
    onPromoteItem: (WishlistItemUi) -> Unit,
    onDeleteItem: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val columns = if (isTabletWidth) 2 else 1

    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = horizontalPad),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            WishlistAllFilterChip(
                label = stringResource(R.string.wishlist_filter_all),
                selected = activeFilter == null,
                onClick = { onSelectFilter(null) },
                modifier = Modifier.testTag("wishlist_filter_all"),
            )

            availableTags.forEach { tag ->
                WishlistTagFilterChip(
                    label = tag,
                    selected = activeFilter?.equals(tag, ignoreCase = true) == true,
                    onClick = { onSelectFilter(tag) },
                    onRemoveClick = { onRequestDeleteTag(tag) },
                    modifier = Modifier.testTag("wishlist_filter_tag_${tag.lowercase(Locale.US)}"),
                )
            }

            WishlistAddTagChip(
                label = stringResource(R.string.wishlist_add_tag),
                onClick = onOpenAddTag,
                modifier = Modifier.testTag("wishlist_add_tag_button"),
            )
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
            if (items.isEmpty()) {
                item(
                    key = "empty_wishlist",
                    span = { GridItemSpan(maxLineSpan) },
                ) {
                    WishlistEmptyCard()
                }
            } else {
                items(
                    items = items,
                    key = { "wishlist_${it.id}" },
                ) { item ->
                    WishlistItemCard(
                        item = item,
                        onOpenLink = { onOpenLink(item.linkUrl) },
                        onEdit = { onEditItem(item) },
                        onPromote = { onPromoteItem(item) },
                        onDelete = { onDeleteItem(item.id) },
                        modifier = Modifier.animateItem(),
                    )
                }
            }
        }
    }
}

@Composable
private fun WishlistAllFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val chipBg by animateColorAsState(
        targetValue = if (selected) AccentIndigoMuted else ElevatedSurface,
        animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing),
        label = "wishlist_chip_bg",
    )
    val chipBorder by animateColorAsState(
        targetValue = if (selected) AccentIndigo.copy(alpha = 0.7f) else BorderHairline,
        animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing),
        label = "wishlist_chip_border",
    )
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(chipBg)
            .border(1.dp, chipBorder, RoundedCornerShape(10.dp))
            .clickable(
                interactionSource = interaction,
                indication = ripple(bounded = true, color = AccentIndigo),
                onClick = onClick,
            )
            .padding(horizontal = 14.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp),
            color = if (selected) TextPrimary else TextSecondary,
            maxLines = 1,
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun WishlistTagFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    onRemoveClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    val (accent, _) = remember(label) { tagAccentPair(label) }
    val chipBg by animateColorAsState(
        targetValue = if (selected) AccentIndigoMuted else ElevatedSurface,
        animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing),
        label = "wishlist_tag_chip_bg",
    )
    val chipBorder by animateColorAsState(
        targetValue = if (selected) AccentIndigo.copy(alpha = 0.7f) else BorderHairline,
        animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing),
        label = "wishlist_tag_chip_border",
    )
    val interaction = remember { MutableInteractionSource() }
    Row(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(chipBg)
            .border(1.dp, chipBorder, RoundedCornerShape(10.dp))
            .combinedClickable(
                interactionSource = interaction,
                indication = ripple(bounded = true, color = AccentIndigo),
                onClick = onClick,
                onLongClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    onRemoveClick()
                },
            )
            .padding(start = 12.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(accent),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp),
            color = if (selected) TextPrimary else TextSecondary,
            maxLines = 1,
        )
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .clickable(onClick = onRemoveClick)
                .testTag("remove_wishlist_tag_${label.lowercase(Locale.US)}"),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Outlined.Close,
                contentDescription = stringResource(R.string.cd_remove_wishlist_tag, label),
                tint = TextTertiary,
                modifier = Modifier.size(14.dp),
            )
        }
    }
}

@Composable
private fun WishlistAddTagChip(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(AccentIndigoMuted)
            .border(1.dp, AccentIndigo.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
            .clickable(
                interactionSource = interaction,
                indication = ripple(bounded = true, color = AccentIndigo),
                onClick = onClick,
            )
            .padding(horizontal = 14.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp),
            color = AccentIndigoLight,
            maxLines = 1,
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun WishlistItemCard(
    item: WishlistItemUi,
    onOpenLink: () -> Unit,
    onEdit: () -> Unit,
    onPromote: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    val cardShape = RoundedCornerShape(14.dp)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(ElevatedSurface)
            .border(1.dp, BorderHairline, cardShape)
            .combinedClickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = true, color = AccentIndigo),
                onClick = {},
                onLongClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    onEdit()
                },
            )
            .padding(start = 14.dp, end = 6.dp, top = 10.dp, bottom = 14.dp)
            .testTag("wishlist_card_${item.id}"),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (item.tag.isNotBlank()) {
                val (tagColor, tagBg) = tagAccentPair(item.tag)
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(tagBg)
                        .border(1.dp, tagColor.copy(alpha = 0.35f), RoundedCornerShape(6.dp))
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(5.dp)
                            .clip(CircleShape)
                            .background(tagColor),
                    )
                    Text(
                        text = item.tag,
                        style = TabularMicroTextStyle.copy(fontSize = 10.sp),
                        color = tagColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            } else {
                Spacer(modifier = Modifier.weight(1f))
            }

            IconButton(
                onClick = onDelete,
                modifier = Modifier.testTag("delete_wishlist_${item.id}"),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Close,
                    contentDescription = stringResource(R.string.cd_delete_wishlist),
                    tint = TextTertiary,
                    modifier = Modifier.size(16.dp),
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = item.title,
            style = MaterialTheme.typography.titleMedium,
            color = TextPrimary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(end = 8.dp),
        )

        if (item.notes.isNotBlank()) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = item.notes,
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(end = 8.dp),
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        if (item.linkUrl.isNotBlank()) {
            OutlinedButton(
                onClick = onOpenLink,
                shape = RoundedCornerShape(9.dp),
                border = BorderStroke(1.dp, AccentSky.copy(alpha = 0.65f)),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = AccentSkyMuted,
                    contentColor = AccentSky,
                ),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(end = 8.dp)
                    .heightIn(min = 48.dp)
                    .testTag("open_wishlist_link_${item.id}"),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.wishlist_open_link),
                    style = MaterialTheme.typography.labelMedium,
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
        }

        OutlinedButton(
            onClick = onPromote,
            shape = RoundedCornerShape(9.dp),
            border = BorderStroke(1.dp, AccentIndigo),
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = AccentIndigoMuted,
                contentColor = TextPrimary,
            ),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(end = 8.dp)
                .heightIn(min = 48.dp)
                .testTag("promote_wishlist_${item.id}"),
        ) {
            Text(
                text = stringResource(R.string.wishlist_promote_button),
                style = MaterialTheme.typography.labelMedium,
            )
            Spacer(modifier = Modifier.width(6.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
            )
        }
    }
}

@Composable
private fun WishlistEmptyCard() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(ElevatedSurface)
            .border(1.dp, BorderHairline, RoundedCornerShape(14.dp))
            .padding(horizontal = 20.dp, vertical = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(
            imageVector = Icons.Outlined.BookmarkBorder,
            contentDescription = null,
            tint = AccentIndigo.copy(alpha = 0.8f),
            modifier = Modifier.size(28.dp),
        )
        Text(
            text = stringResource(R.string.vault_empty_wishlist),
            style = MaterialTheme.typography.bodySmall,
            color = TextTertiary,
            textAlign = TextAlign.Center,
        )
    }
}
