package com.example.ui.today

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.AccentEmerald
import com.example.ui.theme.AccentEmeraldMuted
import com.example.ui.theme.AccentSky
import com.example.ui.theme.AccentSkyMuted
import com.example.ui.theme.BorderHairline
import com.example.ui.theme.ElevatedSurface
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.TabularMicroTextStyle
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary
import java.util.Locale

@Composable
fun WaterTrackerCard(
    checkedMask: Int,
    onToggleSlot: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val cardShape = RoundedCornerShape(14.dp)
    val checkedCount = (0 until 6).count { idx -> (checkedMask and (1 shl idx)) != 0 }
    val litersConsumed = checkedCount * 0.5f
    val isTargetReached = checkedCount >= 6
    val accentColor = if (isTargetReached) AccentEmerald else AccentSky
    val badgeBg = if (isTargetReached) AccentEmeraldMuted else AccentSkyMuted
    val borderColor by animateColorAsState(
        targetValue = if (isTargetReached) AccentEmerald.copy(alpha = 0.5f) else BorderHairline,
        label = "water_card_border",
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(ElevatedSurface)
            .border(1.dp, borderColor, cardShape)
            .padding(horizontal = 14.dp, vertical = 12.dp)
            .testTag("water_tracker_card"),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.WaterDrop,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = stringResource(R.string.section_water_tracker),
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                )
            }

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(badgeBg)
                    .border(1.dp, accentColor.copy(alpha = 0.35f), RoundedCornerShape(6.dp))
                    .padding(horizontal = 8.dp, vertical = 3.dp),
            ) {
                Text(
                    text = stringResource(
                        R.string.water_liters_progress,
                        String.format(Locale.US, "%.1f", litersConsumed),
                    ),
                    style = TabularMicroTextStyle.copy(fontSize = 11.sp),
                    color = accentColor,
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            for (index in 0 until 6) {
                val isChecked = (checkedMask and (1 shl index)) != 0
                val tileBg by animateColorAsState(
                    targetValue = if (isChecked) badgeBg else ObsidianBackground,
                    animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing),
                    label = "water_tile_bg_$index",
                )
                val tileBorder by animateColorAsState(
                    targetValue = if (isChecked) accentColor.copy(alpha = 0.55f) else BorderHairline,
                    animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing),
                    label = "water_tile_border_$index",
                )
                val interaction = remember { MutableInteractionSource() }
                val slotDesc = stringResource(R.string.cd_water_checkbox, index + 1)

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 52.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(tileBg)
                        .border(1.dp, tileBorder, RoundedCornerShape(10.dp))
                        .clickable(
                            interactionSource = interaction,
                            indication = ripple(bounded = true, color = accentColor),
                            onClick = { onToggleSlot(index) },
                        )
                        .semantics { contentDescription = slotDesc }
                        .padding(vertical = 4.dp)
                        .testTag("water_checkbox_$index"),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Checkbox(
                        checked = isChecked,
                        onCheckedChange = null,
                        colors = CheckboxDefaults.colors(
                            checkedColor = accentColor,
                            uncheckedColor = TextSecondary,
                            checkmarkColor = ObsidianBackground,
                        ),
                        modifier = Modifier.size(22.dp),
                    )
                    Spacer(modifier = Modifier.size(3.dp))
                    Text(
                        text = stringResource(R.string.water_half_liter_short),
                        style = TabularMicroTextStyle.copy(fontSize = 10.sp),
                        color = if (isChecked) TextPrimary else TextTertiary,
                    )
                }
            }
        }
    }
}
