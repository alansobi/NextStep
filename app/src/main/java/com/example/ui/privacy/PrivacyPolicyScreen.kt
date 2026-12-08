package com.example.ui.privacy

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
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Cookie
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.KeyOff
import androidx.compose.material.icons.outlined.MailOutline
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Policy
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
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
import com.example.ui.theme.BorderHairline
import com.example.ui.theme.BorderStrong
import com.example.ui.theme.ElevatedSurface
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.TabularMicroTextStyle
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary
import kotlinx.coroutines.launch

@Composable
fun PrivacyPolicyGateScreen(
    wasDataJustErased: Boolean,
    onAgreeAndContinue: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val clipboardManager = LocalClipboardManager.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBackground)
            .windowInsetsPadding(WindowInsets.statusBars.union(WindowInsets.navigationBars)),
    ) {
        val horizontalPad = if (maxWidth >= 600.dp) 24.dp else 16.dp

        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .widthIn(max = 840.dp)
                    .testTag("privacy_gate_scroll_list"),
                contentPadding = PaddingValues(
                    start = horizontalPad,
                    end = horizontalPad,
                    top = 20.dp,
                    bottom = 24.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item(key = "gate_header") {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(bottom = 4.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(AccentIndigoMuted)
                                .border(1.dp, AccentIndigo.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
                                .padding(horizontal = 10.dp, vertical = 5.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Policy,
                                contentDescription = null,
                                tint = AccentIndigoLight,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = stringResource(R.string.privacy_gate_badge),
                                style = TabularMicroTextStyle.copy(fontSize = 10.sp),
                                color = AccentIndigoLight,
                            )
                        }

                        Text(
                            text = stringResource(R.string.privacy_gate_title),
                            style = MaterialTheme.typography.headlineMedium,
                            color = TextPrimary,
                        )
                        Text(
                            text = stringResource(R.string.privacy_gate_subtitle),
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary,
                        )
                    }
                }

                if (wasDataJustErased) {
                    item(key = "gate_erased_banner") {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(AccentEmeraldMuted)
                                .border(1.dp, AccentEmerald.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                                .padding(horizontal = 14.dp, vertical = 12.dp)
                                .testTag("privacy_gate_erased_banner"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Security,
                                contentDescription = null,
                                tint = AccentEmerald,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = stringResource(R.string.privacy_gate_erased_notice),
                                style = MaterialTheme.typography.bodySmall,
                                color = TextPrimary,
                            )
                        }
                    }
                }

                item(key = "gate_meta") {
                    PrivacyMetadataCard(
                        onCopyEmail = { email ->
                            clipboardManager.setText(AnnotatedString(email))
                            scope.launch {
                                snackbarHostState.showSnackbar(
                                    message = context.getString(R.string.feedback_email_copied),
                                    duration = SnackbarDuration.Short,
                                )
                            }
                        },
                    )
                }

                item(key = "gate_sections") {
                    PrivacyPolicySectionsColumn()
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(ElevatedSurface)
                    .border(1.dp, BorderHairline, RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp)),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 840.dp)
                        .padding(horizontal = horizontalPad, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = stringResource(R.string.privacy_gate_footer_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                    )
                    Button(
                        onClick = onAgreeAndContinue,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AccentIndigo,
                            contentColor = Color.White,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .testTag("privacy_gate_agree_button"),
                    ) {
                        Text(
                            text = stringResource(R.string.privacy_gate_agree_action),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        )
                    }
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(horizontal = horizontalPad, vertical = 12.dp),
        ) { data ->
            PrivacySnackbar(message = data.visuals.message)
        }
    }
}

@Composable
fun PrivacyPolicyScreen(
    contentPadding: PaddingValues,
    savedApiKeyCount: Int,
    onBack: () -> Unit,
    onClearSavedApiKeys: () -> Unit,
    onEraseAllLocalData: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val clipboardManager = LocalClipboardManager.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var showEraseDialog by remember { mutableStateOf(false) }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBackground),
    ) {
        val horizontalPad = if (maxWidth >= 600.dp) 24.dp else 16.dp

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("privacy_policy_screen_list"),
            contentPadding = PaddingValues(
                start = horizontalPad,
                end = horizontalPad,
                top = contentPadding.calculateTopPadding() + 12.dp,
                bottom = contentPadding.calculateBottomPadding() + 28.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "privacy_header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(ElevatedSurface)
                            .border(1.dp, BorderHairline, RoundedCornerShape(10.dp))
                            .testTag("privacy_back_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.cd_navigate_back),
                            tint = TextPrimary,
                            modifier = Modifier.size(20.dp),
                        )
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.privacy_screen_title),
                            style = MaterialTheme.typography.headlineMedium,
                            color = TextPrimary,
                        )
                        Text(
                            text = stringResource(R.string.privacy_screen_subtitle),
                            style = TabularMicroTextStyle.copy(fontSize = 10.sp),
                            color = AccentIndigoLight,
                        )
                    }
                }
            }

            item(key = "privacy_meta") {
                PrivacyMetadataCard(
                    onCopyEmail = { email ->
                        clipboardManager.setText(AnnotatedString(email))
                        scope.launch {
                            snackbarHostState.showSnackbar(
                                message = context.getString(R.string.feedback_email_copied),
                                duration = SnackbarDuration.Short,
                            )
                        }
                    },
                )
            }

            item(key = "privacy_sections") {
                PrivacyPolicySectionsColumn()
            }

            item(key = "privacy_controls_header") {
                Text(
                    text = stringResource(R.string.privacy_controls_section),
                    style = TabularMicroTextStyle.copy(fontSize = 10.sp),
                    color = TextTertiary,
                    modifier = Modifier.padding(top = 6.dp),
                )
            }

            item(key = "privacy_clear_keys_card") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(ElevatedSurface)
                        .border(1.dp, BorderHairline, RoundedCornerShape(14.dp))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.KeyOff,
                            contentDescription = null,
                            tint = AccentAmber,
                            modifier = Modifier.size(20.dp),
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.privacy_clear_keys_title),
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary,
                            )
                            Text(
                                text = if (savedApiKeyCount > 0) {
                                    stringResource(R.string.privacy_clear_keys_active, savedApiKeyCount)
                                } else {
                                    stringResource(R.string.privacy_clear_keys_empty)
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            onClearSavedApiKeys()
                            scope.launch {
                                snackbarHostState.showSnackbar(
                                    message = context.getString(R.string.feedback_api_keys_cleared),
                                    duration = SnackbarDuration.Short,
                                )
                            }
                        },
                        enabled = savedApiKeyCount > 0,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(
                            1.dp,
                            if (savedApiKeyCount > 0) AccentAmber.copy(alpha = 0.7f) else BorderHairline,
                        ),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = if (savedApiKeyCount > 0) AccentAmberMuted else ObsidianBackground,
                            contentColor = if (savedApiKeyCount > 0) AccentAmber else TextTertiary,
                            disabledContentColor = TextTertiary,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("privacy_clear_keys_button"),
                    ) {
                        Text(
                            text = stringResource(R.string.privacy_clear_keys_action),
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }
            }

            item(key = "privacy_erase_all_card") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(ElevatedSurface)
                        .border(1.dp, AccentRose.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteForever,
                            contentDescription = null,
                            tint = AccentRose,
                            modifier = Modifier
                                .padding(top = 2.dp)
                                .size(20.dp),
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.privacy_erase_all_title),
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary,
                            )
                            Text(
                                text = stringResource(R.string.privacy_erase_all_hint),
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = { showEraseDialog = true },
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, AccentRose.copy(alpha = 0.75f)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = AccentRoseMuted,
                            contentColor = AccentRose,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("privacy_erase_all_data_button"),
                    ) {
                        Text(
                            text = stringResource(R.string.privacy_erase_all_action),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(
                    start = horizontalPad,
                    end = horizontalPad,
                    bottom = contentPadding.calculateBottomPadding() + 14.dp,
                ),
        ) { data ->
            PrivacySnackbar(message = data.visuals.message)
        }
    }

    if (showEraseDialog) {
        AlertDialog(
            onDismissRequest = { showEraseDialog = false },
            containerColor = ElevatedSurface,
            titleContentColor = TextPrimary,
            textContentColor = TextSecondary,
            shape = RoundedCornerShape(16.dp),
            icon = {
                Icon(
                    imageVector = Icons.Outlined.WarningAmber,
                    contentDescription = null,
                    tint = AccentRose,
                    modifier = Modifier.size(24.dp),
                )
            },
            title = {
                Text(
                    text = stringResource(R.string.privacy_erase_dialog_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.privacy_erase_dialog_message),
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )
            },
            dismissButton = {
                TextButton(
                    onClick = { showEraseDialog = false },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("privacy_erase_cancel_button"),
                ) {
                    Text(
                        text = stringResource(R.string.action_cancel),
                        color = TextSecondary,
                    )
                }
            },
            confirmButton = {
                OutlinedButton(
                    onClick = {
                        showEraseDialog = false
                        onEraseAllLocalData()
                    },
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, AccentRose.copy(alpha = 0.75f)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = AccentRoseMuted,
                        contentColor = AccentRose,
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("privacy_erase_confirm_button"),
                ) {
                    Text(
                        text = stringResource(R.string.privacy_erase_dialog_confirm),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            },
        )
    }
}

@Composable
private fun PrivacyMetadataCard(
    onCopyEmail: (String) -> Unit,
) {
    val contactEmail = stringResource(R.string.privacy_meta_contact_value)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(ElevatedSurface)
            .border(1.dp, BorderHairline, RoundedCornerShape(14.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = stringResource(R.string.privacy_meta_creator_label),
                    style = TabularMicroTextStyle.copy(fontSize = 10.sp),
                    color = TextTertiary,
                )
                Text(
                    text = stringResource(R.string.privacy_meta_creator_value),
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary,
                )
            }

            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = stringResource(R.string.privacy_meta_version_label),
                    style = TabularMicroTextStyle.copy(fontSize = 10.sp),
                    color = TextTertiary,
                )
                Text(
                    text = stringResource(R.string.privacy_meta_version_value),
                    style = TabularMicroTextStyle.copy(fontSize = 11.sp),
                    color = AccentEmerald,
                )
            }
        }

        HorizontalDivider(thickness = 1.dp, color = BorderHairline)

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = stringResource(R.string.privacy_meta_contact_label),
                    style = TabularMicroTextStyle.copy(fontSize = 10.sp),
                    color = TextTertiary,
                )
                Text(
                    text = contactEmail,
                    style = MaterialTheme.typography.bodyMedium,
                    color = AccentIndigoLight,
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            OutlinedButton(
                onClick = { onCopyEmail(contactEmail) },
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, BorderStrong),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = ObsidianBackground,
                    contentColor = TextPrimary,
                ),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("privacy_copy_email_button"),
            ) {
                Icon(
                    imageVector = Icons.Outlined.ContentCopy,
                    contentDescription = null,
                    tint = AccentIndigoLight,
                    modifier = Modifier.size(15.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.privacy_copy_email),
                    style = MaterialTheme.typography.labelMedium,
                )
            }
        }
    }
}

@Composable
private fun PrivacyPolicySectionsColumn() {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        PrivacyPolicySectionCard(
            icon = Icons.Outlined.CloudOff,
            iconTint = AccentEmerald,
            title = stringResource(R.string.privacy_sec_local_title),
            body = stringResource(R.string.privacy_sec_local_body),
        )
        PrivacyPolicySectionCard(
            icon = Icons.Outlined.Cookie,
            iconTint = AccentEmerald,
            title = stringResource(R.string.privacy_sec_cookies_title),
            body = stringResource(R.string.privacy_sec_cookies_body),
        )
        PrivacyPolicySectionCard(
            icon = Icons.Outlined.Payments,
            iconTint = AccentAmber,
            title = stringResource(R.string.privacy_sec_ai_cost_title),
            body = stringResource(R.string.privacy_sec_ai_cost_body),
        )
        PrivacyPolicySectionCard(
            icon = Icons.Outlined.AutoAwesome,
            iconTint = AccentIndigoLight,
            title = stringResource(R.string.privacy_sec_ai_data_title),
            body = stringResource(R.string.privacy_sec_ai_data_body),
        )
        PrivacyPolicySectionCard(
            icon = Icons.Outlined.Security,
            iconTint = AccentIndigoLight,
            title = stringResource(R.string.privacy_sec_security_title),
            body = stringResource(R.string.privacy_sec_security_body),
        )
        PrivacyPolicySectionCard(
            icon = Icons.Outlined.MailOutline,
            iconTint = TextSecondary,
            title = stringResource(R.string.privacy_sec_contact_title),
            body = stringResource(R.string.privacy_sec_contact_body),
        )
    }
}

@Composable
private fun PrivacyPolicySectionCard(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    body: String,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(ElevatedSurface)
            .border(1.dp, BorderHairline, RoundedCornerShape(14.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = TextPrimary,
            )
        }
        Text(
            text = body,
            style = MaterialTheme.typography.bodySmall.copy(lineHeight = 19.sp),
            color = TextSecondary,
        )
    }
}

@Composable
private fun PrivacySnackbar(message: String) {
    Snackbar(
        containerColor = ElevatedSurface,
        contentColor = TextPrimary,
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier.border(1.dp, BorderStrong, RoundedCornerShape(10.dp)),
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall,
            color = TextPrimary,
        )
    }
}
