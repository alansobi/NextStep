package com.example.ui.vault

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import com.example.data.local.TrophyCategory
import com.example.ui.theme.AccentAmber
import com.example.ui.theme.AccentAmberMuted
import com.example.ui.theme.AccentEmerald
import com.example.ui.theme.AccentEmeraldMuted
import com.example.ui.theme.AccentIndigo
import com.example.ui.theme.AccentIndigoLight
import com.example.ui.theme.AccentIndigoMuted
import com.example.ui.theme.AccentSky
import com.example.ui.theme.AccentSkyMuted
import com.example.ui.theme.BorderHairline
import com.example.ui.theme.ElevatedSurface
import com.example.ui.theme.TabularMicroTextStyle
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary

@Composable
fun TrophyRoomSection(
    trophies: List<TrophyUi>,
    isTabletWidth: Boolean,
    horizontalPad: Dp,
    onEditTrophy: (TrophyUi) -> Unit,
    onDeleteTrophy: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val gap = if (isTabletWidth) 14.dp else 10.dp

    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = horizontalPad,
            end = horizontalPad,
            bottom = 24.dp,
        ),
        horizontalArrangement = Arrangement.spacedBy(gap),
        verticalArrangement = Arrangement.spacedBy(gap),
    ) {
        if (trophies.isEmpty()) {
            item(
                key = "empty_trophies",
                span = { GridItemSpan(maxLineSpan) },
            ) {
                TrophyEmptyCard()
            }
        } else {
            items(
                items = trophies,
                key = { "trophy_${it.id}" },
            ) { trophy ->
                TrophyMilestoneCard(
                    trophy = trophy,
                    onEdit = { onEditTrophy(trophy) },
                    onDelete = { onDeleteTrophy(trophy.id) },
                    modifier = Modifier.animateItem(),
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TrophyMilestoneCard(
    trophy: TrophyUi,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    val cardShape = RoundedCornerShape(14.dp)
    val accentColor = when (trophy.category) {
        TrophyCategory.COURSE -> AccentIndigoLight
        TrophyCategory.ACADEMIC_PROJECT -> AccentSky
        TrophyCategory.PHYSIQUE -> AccentEmerald
        TrophyCategory.SKILL -> AccentAmber
    }
    val accentBg = when (trophy.category) {
        TrophyCategory.COURSE -> AccentIndigoMuted
        TrophyCategory.ACADEMIC_PROJECT -> AccentSkyMuted
        TrophyCategory.PHYSIQUE -> AccentEmeraldMuted
        TrophyCategory.SKILL -> AccentAmberMuted
    }
    val categoryLabel = when (trophy.category) {
        TrophyCategory.COURSE -> stringResource(R.string.trophy_cat_course)
        TrophyCategory.ACADEMIC_PROJECT -> stringResource(R.string.trophy_cat_project)
        TrophyCategory.PHYSIQUE -> stringResource(R.string.trophy_cat_physique)
        TrophyCategory.SKILL -> stringResource(R.string.trophy_cat_skill)
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(ElevatedSurface)
            .border(1.dp, accentColor.copy(alpha = 0.35f), cardShape)
            .combinedClickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = true, color = AccentIndigo),
                onClick = {},
                onLongClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    onEdit()
                },
            )
            .padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 12.dp)
            .testTag("trophy_card_${trophy.id}"),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .clip(RoundedCornerShape(6.dp))
                    .background(accentBg)
                    .border(1.dp, accentColor.copy(alpha = 0.35f), RoundedCornerShape(6.dp))
                    .padding(horizontal = 7.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(5.dp)
                        .clip(CircleShape)
                        .background(accentColor),
                )
                Text(
                    text = categoryLabel,
                    style = TabularMicroTextStyle.copy(fontSize = 10.sp),
                    color = accentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            IconButton(
                onClick = onDelete,
                modifier = Modifier.testTag("delete_trophy_${trophy.id}"),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Close,
                    contentDescription = stringResource(R.string.cd_delete_trophy),
                    tint = TextTertiary,
                    modifier = Modifier.size(15.dp),
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = trophy.title,
            style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp, lineHeight = 19.sp),
            color = TextPrimary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(end = 8.dp),
        )

        Spacer(modifier = Modifier.height(6.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(end = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = if (trophy.isAutomated) Icons.Rounded.Verified else Icons.Rounded.EmojiEvents,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(13.dp),
            )
            Text(
                text = trophy.completedDateLabel,
                style = TabularMicroTextStyle.copy(fontSize = 11.sp),
                color = TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        if (trophy.takeawayNotes.isNotBlank()) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = trophy.takeawayNotes,
                style = MaterialTheme.typography.bodySmall.copy(lineHeight = 16.sp),
                color = TextSecondary,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(end = 8.dp),
            )
        }
    }
}

@Composable
private fun TrophyEmptyCard() {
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
            imageVector = Icons.Rounded.EmojiEvents,
            contentDescription = null,
            tint = AccentAmber.copy(alpha = 0.8f),
            modifier = Modifier.size(28.dp),
        )
        Text(
            text = stringResource(R.string.vault_empty_trophies),
            style = MaterialTheme.typography.bodySmall,
            color = TextTertiary,
            textAlign = TextAlign.Center,
        )
    }
}
