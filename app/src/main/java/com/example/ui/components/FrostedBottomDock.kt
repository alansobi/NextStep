package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.navigation.NextStepTab
import com.example.ui.theme.AccentAmber
import com.example.ui.theme.AccentIndigo
import com.example.ui.theme.AccentIndigoLight
import com.example.ui.theme.AccentIndigoMuted
import com.example.ui.theme.BorderHairline
import com.example.ui.theme.ElevatedSurface
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.SubtleSurface
import com.example.ui.theme.TabularMicroTextStyle
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun FrostedBottomDock(
    selectedTab: NextStepTab,
    recycleCount: Int,
    onTabSelected: (NextStepTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    val glassBrush = remember {
        Brush.verticalGradient(
            colors = listOf(
                ElevatedSurface.copy(alpha = 0.88f),
                ObsidianBackground.copy(alpha = 0.96f),
            ),
        )
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(glassBrush)
            .windowInsetsPadding(WindowInsets.navigationBars),
    ) {
        HorizontalDivider(thickness = 1.dp, color = BorderHairline)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            NextStepTab.entries.forEach { tab ->
                val isSelected = tab == selectedTab
                val label = stringResource(id = tab.labelRes)
                val showBinBadge = tab == NextStepTab.RECYCLE_BIN && recycleCount > 0
                val contentColor by animateColorAsState(
                    targetValue = if (isSelected) TextPrimary else TextSecondary,
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                    label = "dock_item_color",
                )
                val iconTint by animateColorAsState(
                    targetValue = if (isSelected) AccentIndigoLight else TextSecondary,
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                    label = "dock_icon_tint",
                )
                val pillBackground by animateColorAsState(
                    targetValue = if (isSelected) AccentIndigoMuted else ObsidianBackground.copy(alpha = 0f),
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                    label = "dock_pill_bg",
                )

                val interactionSource = remember { MutableInteractionSource() }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(12.dp))
                        .background(pillBackground)
                        .then(
                            if (isSelected) {
                                Modifier
                                    .background(
                                        Brush.verticalGradient(
                                            colors = listOf(
                                                AccentIndigoMuted,
                                                SubtleSurface.copy(alpha = 0.72f),
                                            ),
                                        ),
                                    )
                                    .border(
                                        width = 1.dp,
                                        color = AccentIndigo.copy(alpha = 0.45f),
                                        shape = RoundedCornerShape(12.dp),
                                    )
                            } else {
                                Modifier
                            },
                        )
                        .clickable(
                            interactionSource = interactionSource,
                            indication = ripple(bounded = true, color = AccentIndigo),
                            onClick = { onTabSelected(tab) },
                        )
                        .padding(top = 5.dp, bottom = 7.dp, start = 2.dp, end = 2.dp)
                        .testTag(tab.testTag),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        if (isSelected) {
                            Box(
                                modifier = Modifier
                                    .width(18.dp)
                                    .height(2.5.dp)
                                    .clip(CircleShape)
                                    .background(AccentIndigoLight),
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                        } else {
                            Spacer(modifier = Modifier.height(6.5.dp))
                        }
                        Box(contentAlignment = Alignment.TopEnd) {
                            Icon(
                                imageVector = if (isSelected) tab.activeIcon else tab.inactiveIcon,
                                contentDescription = label,
                                tint = iconTint,
                                modifier = Modifier.size(19.dp),
                            )
                            if (showBinBadge) {
                                Box(
                                    modifier = Modifier
                                        .offset(x = 5.dp, y = (-2).dp)
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(AccentAmber),
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontSize = 10.sp,
                                lineHeight = 12.sp,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                            ),
                            color = contentColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun FrostedNavigationRail(
    selectedTab: NextStepTab,
    recycleCount: Int,
    onTabSelected: (NextStepTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    val railBrush = remember {
        Brush.horizontalGradient(
            colors = listOf(
                ElevatedSurface.copy(alpha = 0.94f),
                ObsidianBackground.copy(alpha = 0.96f),
            ),
        )
    }

    Row(
        modifier = modifier
            .fillMaxHeight()
            .background(railBrush),
    ) {
        Column(
            modifier = Modifier
                .width(116.dp)
                .fillMaxHeight()
                .windowInsetsPadding(WindowInsets.statusBars.union(WindowInsets.navigationBars))
                .padding(horizontal = 10.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.padding(bottom = 10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(AccentIndigo),
                )
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp,
                    ),
                    color = TextPrimary,
                    maxLines = 1,
                )
            }

            NextStepTab.entries.forEach { tab ->
                val isSelected = tab == selectedTab
                val label = stringResource(id = tab.labelRes)
                val showBinBadge = tab == NextStepTab.RECYCLE_BIN && recycleCount > 0
                val contentColor by animateColorAsState(
                    targetValue = if (isSelected) TextPrimary else TextSecondary,
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                    label = "rail_item_color",
                )
                val iconTint by animateColorAsState(
                    targetValue = if (isSelected) AccentIndigoLight else TextSecondary,
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                    label = "rail_icon_tint",
                )
                val pillBackground by animateColorAsState(
                    targetValue = if (isSelected) AccentIndigoMuted else ObsidianBackground.copy(alpha = 0f),
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                    label = "rail_pill_bg",
                )

                val interactionSource = remember { MutableInteractionSource() }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(12.dp))
                        .background(pillBackground)
                        .then(
                            if (isSelected) {
                                Modifier
                                    .background(
                                        Brush.verticalGradient(
                                            colors = listOf(
                                                AccentIndigoMuted,
                                                SubtleSurface.copy(alpha = 0.72f),
                                            ),
                                        ),
                                    )
                                    .border(
                                        width = 1.dp,
                                        color = AccentIndigo.copy(alpha = 0.45f),
                                        shape = RoundedCornerShape(12.dp),
                                    )
                            } else {
                                Modifier
                            },
                        )
                        .clickable(
                            interactionSource = interactionSource,
                            indication = ripple(bounded = true, color = AccentIndigo),
                            onClick = { onTabSelected(tab) },
                        )
                        .padding(vertical = 10.dp, horizontal = 6.dp)
                        .testTag(tab.testTag),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Box(contentAlignment = Alignment.TopEnd) {
                            Icon(
                                imageVector = if (isSelected) tab.activeIcon else tab.inactiveIcon,
                                contentDescription = label,
                                tint = iconTint,
                                modifier = Modifier.size(22.dp),
                            )
                            if (showBinBadge) {
                                Box(
                                    modifier = Modifier
                                        .offset(x = 8.dp, y = (-3).dp)
                                        .clip(CircleShape)
                                        .background(AccentAmber)
                                        .padding(horizontal = 4.dp, vertical = 1.dp),
                                ) {
                                    Text(
                                        text = if (recycleCount > 9) "9+" else recycleCount.toString(),
                                        style = TabularMicroTextStyle.copy(fontSize = 8.sp),
                                        color = ObsidianBackground,
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontSize = 11.sp,
                                lineHeight = 13.sp,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                            ),
                            color = contentColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
        VerticalDivider(thickness = 1.dp, color = BorderHairline)
    }
}
