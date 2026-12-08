package com.example.ui.today

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.FileUpload
import androidx.compose.material.icons.outlined.Policy
import androidx.compose.material.icons.outlined.RestoreFromTrash
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.backup.BackupArchivePreview
import com.example.ui.theme.AccentAmber
import com.example.ui.theme.AccentAmberMuted
import com.example.ui.theme.AccentIndigo
import com.example.ui.theme.AccentIndigoLight
import com.example.ui.theme.AccentIndigoMuted
import com.example.ui.theme.BorderHairline
import com.example.ui.theme.BorderStrong
import com.example.ui.theme.ElevatedSurface
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.TabularMicroTextStyle
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HomeDashboardDrawerSheet(
    wishlistCount: Int,
    recycleBinCount: Int,
    isWaterTrackerEnabled: Boolean,
    backupOperation: BackupOperation,
    onCloseDrawer: () -> Unit,
    onOpenSaved: () -> Unit,
    onOpenBin: () -> Unit,
    onToggleWaterTracker: (Boolean) -> Unit,
    onBackupExport: () -> Unit,
    onBackupImport: () -> Unit,
    onOpenPrivacyPolicy: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isBackupBusy = backupOperation != BackupOperation.NONE
    ModalDrawerSheet(
        drawerContainerColor = ElevatedSurface,
        drawerContentColor = TextPrimary,
        drawerTonalElevation = 0.dp,
        drawerShape = RoundedCornerShape(topEnd = 18.dp, bottomEnd = 18.dp),
        windowInsets = WindowInsets.safeDrawing.only(
            WindowInsetsSides.Vertical + WindowInsetsSides.Start,
        ),
        modifier = modifier
            .widthIn(max = 316.dp)
            .fillMaxHeight()
            .border(
                width = 1.dp,
                color = BorderHairline,
                shape = RoundedCornerShape(topEnd = 18.dp, bottomEnd = 18.dp),
            )
            .testTag("home_dashboard_drawer"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.headlineMedium,
                        color = TextPrimary,
                    )
                    Text(
                        text = stringResource(R.string.drawer_brand_subtitle),
                        style = TabularMicroTextStyle.copy(fontSize = 10.sp),
                        color = AccentIndigoLight,
                    )
                }

                IconButton(
                    onClick = onCloseDrawer,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(ObsidianBackground)
                        .border(1.dp, BorderHairline, RoundedCornerShape(10.dp))
                        .testTag("drawer_close_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.cd_close_home_drawer),
                        tint = TextSecondary,
                        modifier = Modifier.size(19.dp),
                    )
                }
            }

            HorizontalDivider(thickness = 1.dp, color = BorderHairline)

            Text(
                text = stringResource(R.string.drawer_section_workspace),
                style = TabularMicroTextStyle.copy(fontSize = 10.sp),
                color = TextTertiary,
                modifier = Modifier.padding(top = 2.dp),
            )

            DrawerActionTile(
                icon = Icons.Outlined.BookmarkBorder,
                title = stringResource(R.string.drawer_item_saved),
                subtitle = null,
                badgeCount = wishlistCount,
                badgeBgColor = AccentIndigoMuted,
                badgeTextColor = AccentIndigoLight,
                enabled = true,
                showSpinner = false,
                onClick = onOpenSaved,
                testTag = "drawer_saved_button",
            )

            DrawerActionTile(
                icon = Icons.Outlined.RestoreFromTrash,
                title = stringResource(R.string.drawer_item_bin),
                subtitle = null,
                badgeCount = recycleBinCount,
                badgeBgColor = AccentAmberMuted,
                badgeTextColor = AccentAmber,
                enabled = true,
                showSpinner = false,
                onClick = onOpenBin,
                testTag = "drawer_bin_button",
            )

            HorizontalDivider(
                thickness = 1.dp,
                color = BorderHairline,
                modifier = Modifier.padding(vertical = 4.dp),
            )

            Text(
                text = stringResource(R.string.drawer_section_preferences),
                style = TabularMicroTextStyle.copy(fontSize = 10.sp),
                color = TextTertiary,
            )

            DrawerToggleTile(
                icon = Icons.Outlined.WaterDrop,
                title = stringResource(R.string.drawer_item_water_tracking),
                subtitle = stringResource(R.string.drawer_item_water_tracking_hint),
                checked = isWaterTrackerEnabled,
                onCheckedChange = onToggleWaterTracker,
                testTag = "drawer_water_tracker_switch",
            )

            HorizontalDivider(
                thickness = 1.dp,
                color = BorderHairline,
                modifier = Modifier.padding(vertical = 4.dp),
            )

            Text(
                text = stringResource(R.string.drawer_section_backup),
                style = TabularMicroTextStyle.copy(fontSize = 10.sp),
                color = TextTertiary,
            )

            DrawerActionTile(
                icon = Icons.Outlined.FileUpload,
                title = stringResource(R.string.drawer_item_backup_export),
                subtitle = stringResource(R.string.drawer_item_backup_export_hint),
                badgeCount = 0,
                badgeBgColor = Color.Transparent,
                badgeTextColor = TextSecondary,
                enabled = !isBackupBusy,
                showSpinner = backupOperation == BackupOperation.EXPORTING,
                onClick = onBackupExport,
                testTag = "drawer_backup_export_button",
            )

            DrawerActionTile(
                icon = Icons.Outlined.FileDownload,
                title = stringResource(R.string.drawer_item_backup_import),
                subtitle = stringResource(R.string.drawer_item_backup_import_hint),
                badgeCount = 0,
                badgeBgColor = Color.Transparent,
                badgeTextColor = TextSecondary,
                enabled = !isBackupBusy,
                showSpinner = backupOperation == BackupOperation.IMPORTING,
                onClick = onBackupImport,
                testTag = "drawer_backup_import_button",
            )

            HorizontalDivider(
                thickness = 1.dp,
                color = BorderHairline,
                modifier = Modifier.padding(vertical = 4.dp),
            )

            Text(
                text = stringResource(R.string.drawer_section_legal),
                style = TabularMicroTextStyle.copy(fontSize = 10.sp),
                color = TextTertiary,
            )

            DrawerActionTile(
                icon = Icons.Outlined.Policy,
                title = stringResource(R.string.drawer_item_privacy_policy),
                subtitle = stringResource(R.string.drawer_item_privacy_policy_hint),
                badgeCount = 0,
                badgeBgColor = Color.Transparent,
                badgeTextColor = TextSecondary,
                enabled = true,
                showSpinner = false,
                onClick = onOpenPrivacyPolicy,
                testTag = "drawer_privacy_policy_button",
            )
        }
    }
}

@Composable
private fun DrawerActionTile(
    icon: ImageVector,
    title: String,
    subtitle: String?,
    badgeCount: Int,
    badgeBgColor: Color,
    badgeTextColor: Color,
    enabled: Boolean,
    showSpinner: Boolean,
    onClick: () -> Unit,
    testTag: String,
) {
    val shape = RoundedCornerShape(12.dp)
    val interactionSource = remember { MutableInteractionSource() }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clip(shape)
            .background(ObsidianBackground)
            .border(1.dp, BorderHairline, shape)
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = ripple(bounded = true, color = AccentIndigo),
                onClick = onClick,
            )
            .padding(horizontal = 14.dp, vertical = 12.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = title,
            tint = if (enabled) TextPrimary else TextTertiary,
            modifier = Modifier.size(20.dp),
        )

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = if (enabled) TextPrimary else TextTertiary,
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )
            }
        }

        if (showSpinner) {
            CircularProgressIndicator(
                modifier = Modifier.size(16.dp),
                strokeWidth = 2.dp,
                color = AccentIndigoLight,
            )
        } else if (badgeCount > 0) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(badgeBgColor)
                    .padding(horizontal = 8.dp, vertical = 3.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = badgeCount.toString(),
                    style = TabularMicroTextStyle.copy(fontWeight = FontWeight.SemiBold),
                    color = badgeTextColor,
                )
            }
        }
    }
}

@Composable
private fun DrawerToggleTile(
    icon: ImageVector,
    title: String,
    subtitle: String?,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String,
) {
    val shape = RoundedCornerShape(12.dp)
    val interactionSource = remember { MutableInteractionSource() }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clip(shape)
            .background(ObsidianBackground)
            .border(1.dp, BorderHairline, shape)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = true, color = AccentIndigo),
                onClick = { onCheckedChange(!checked) },
            )
            .padding(horizontal = 14.dp, vertical = 10.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = title,
            tint = if (checked) AccentIndigoLight else TextPrimary,
            modifier = Modifier.size(20.dp),
        )

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = TextPrimary,
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )
            }
        }

        Switch(
            checked = checked,
            onCheckedChange = null,
            colors = SwitchDefaults.colors(
                checkedThumbColor = TextPrimary,
                checkedTrackColor = AccentIndigo,
                uncheckedThumbColor = TextSecondary,
                uncheckedTrackColor = ElevatedSurface,
                uncheckedBorderColor = BorderStrong,
            ),
        )
    }
}

@Composable
fun BackupImportConfirmationDialog(
    preview: BackupArchivePreview,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val exportedLabel = remember(preview.exportedAtEpochMs) {
        if (preview.exportedAtEpochMs > 0L) {
            SimpleDateFormat("MMM dd, yyyy · hh:mm a", Locale.US)
                .format(Date(preview.exportedAtEpochMs))
        } else {
            "Unknown date"
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ElevatedSurface,
        titleContentColor = TextPrimary,
        textContentColor = TextSecondary,
        shape = RoundedCornerShape(16.dp),
        icon = {
            Icon(
                imageVector = Icons.Outlined.WarningAmber,
                contentDescription = null,
                tint = AccentAmber,
                modifier = Modifier.size(24.dp),
            )
        },
        title = {
            Text(
                text = stringResource(R.string.backup_dialog_confirm_title),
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
                    text = stringResource(R.string.backup_dialog_exported_on, exportedLabel),
                    style = MaterialTheme.typography.labelMedium,
                    color = AccentIndigoLight,
                )

                Text(
                    text = stringResource(R.string.backup_dialog_confirm_warning),
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(ObsidianBackground)
                        .border(1.dp, BorderHairline, RoundedCornerShape(10.dp))
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    BackupCountRow(stringResource(R.string.backup_count_tasks), preview.taskCount)
                    BackupCountRow(stringResource(R.string.backup_count_academics), preview.deadlineCount + preview.courseCount)
                    BackupCountRow(stringResource(R.string.backup_count_workouts), preview.splitCount + preview.exerciseCount)
                    BackupCountRow(stringResource(R.string.backup_count_telemetry), preview.sleepLogCount + preview.waterLogCount)
                    BackupCountRow(stringResource(R.string.backup_count_saved_trophies), preview.wishlistCount + preview.trophyCount)
                    BackupCountRow(stringResource(R.string.backup_count_recycle_bin), preview.recycleBinCount)
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("backup_import_cancel_button"),
            ) {
                Text(
                    text = stringResource(R.string.backup_dialog_cancel_action),
                    color = TextSecondary,
                )
            }
        },
        confirmButton = {
            OutlinedButton(
                onClick = onConfirm,
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, AccentAmber.copy(alpha = 0.7f)),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = AccentAmberMuted,
                    contentColor = AccentAmber,
                ),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("backup_import_confirm_button"),
            ) {
                Text(
                    text = stringResource(R.string.backup_dialog_confirm_action),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        },
    )
}

@Composable
private fun BackupCountRow(
    label: String,
    count: Int,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary,
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = count.toString(),
            style = TabularMicroTextStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.SemiBold),
            color = TextPrimary,
        )
    }
}
