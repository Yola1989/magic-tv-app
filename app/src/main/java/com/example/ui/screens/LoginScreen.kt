package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import android.content.ClipboardManager
import android.provider.OpenableColumns
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Login
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.AccountType
import com.example.data.local.IptvAccountEntity
import com.example.data.preferences.AppLanguage
import com.example.data.preferences.InterfaceMode
import com.example.data.remote.UrlValidator
import com.example.ui.AccountsUiState
import com.example.ui.AuthViewModel
import com.example.ui.LoginTab
import com.example.ui.MainUiState
import com.example.ui.components.MagicGlassCard
import com.example.ui.components.MagicHeroBackground
import com.example.ui.components.MagicLogoMark
import com.example.ui.components.MagicPrimaryButton
import com.example.ui.components.MagicSecondaryButton
import com.example.ui.components.MagicSelectableChip
import com.example.ui.components.MagicTvBannerPreview
import com.example.ui.theme.MagicBrandSweep
import com.example.ui.theme.MagicCardElevated
import com.example.ui.theme.MagicCyanGlow
import com.example.ui.theme.MagicElectricBlue
import com.example.ui.theme.MagicObsidian
import com.example.ui.theme.MagicPurple
import com.example.ui.theme.MagicTextMuted
import com.example.ui.theme.MagicTextPrimary
import com.example.ui.theme.MagicTextSecondary

@Composable
fun LoginScreen(
    mainState: MainUiState,
    accountsState: AccountsUiState,
    authViewModel: AuthViewModel,
    onSelectLanguage: (AppLanguage) -> Unit,
    onSelectMode: (InterfaceMode) -> Unit,
    onOpenGuide: () -> Unit,
    onOpenAbout: () -> Unit,
    onReplaySplash: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(enabled = accountsState.activeAccount != null && accountsState.form.isAddingAccount) {
        authViewModel.closeAddAccountForm()
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(MagicObsidian)
    ) {
        val isTv = mainState.deviceProfile.resolveUseTvLayout(
            mode = mainState.interfaceMode,
            availableWidthDp = maxWidth.value.toInt()
        )

        MagicHeroBackground(
            modifier = Modifier.fillMaxSize(),
            scrimAlpha = if (isTv) 0.68f else 0.78f
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .imePadding()
                .testTag(if (isTv) "tv_login_screen" else "mobile_login_screen"),
            contentPadding = PaddingValues(
                horizontal = if (isTv) 36.dp else 20.dp,
                vertical = if (isTv) 22.dp else 16.dp
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            item {
                TopQuickToolbar(
                    currentLanguage = mainState.language,
                    currentMode = mainState.interfaceMode,
                    isTv = isTv,
                    onSelectLanguage = onSelectLanguage,
                    onSelectMode = onSelectMode,
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = if (isTv) 1180.dp else 620.dp)
                )
            }

            item {
                if (isTv) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 1180.dp),
                        horizontalArrangement = Arrangement.spacedBy(28.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(
                            modifier = Modifier.weight(0.95f),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            BrandHeader(isTv = true)
                            MagicTvBannerPreview(modifier = Modifier.fillMaxWidth())
                            QuickInfoActionsRow(
                                isTv = true,
                                onOpenGuide = onOpenGuide,
                                onOpenAbout = onOpenAbout,
                                onReplaySplash = onReplaySplash
                            )
                        }
                        LoginFormCard(
                            accountsState = accountsState,
                            authViewModel = authViewModel,
                            isTv = true,
                            modifier = Modifier.weight(1.1f)
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 560.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        BrandHeader(isTv = false)
                        LoginFormCard(
                            accountsState = accountsState,
                            authViewModel = authViewModel,
                            isTv = false,
                            modifier = Modifier.fillMaxWidth()
                        )
                        QuickInfoActionsRow(
                            isTv = false,
                            onOpenGuide = onOpenGuide,
                            onOpenAbout = onOpenAbout,
                            onReplaySplash = onReplaySplash
                        )
                    }
                }
            }

            if (accountsState.accounts.isNotEmpty()) {
                item {
                    SavedAccountsQuickSection(
                        accounts = accountsState.accounts,
                        isTv = isTv,
                        onSelectAccount = authViewModel::switchToAccount,
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = if (isTv) 1180.dp else 560.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun TopQuickToolbar(
    currentLanguage: AppLanguage,
    currentMode: InterfaceMode,
    isTv: Boolean,
    onSelectLanguage: (AppLanguage) -> Unit,
    onSelectMode: (InterfaceMode) -> Unit,
    modifier: Modifier = Modifier
) {
    if (isTv) {
        Row(
            modifier = modifier,
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MagicSelectableChip(
                    label = stringResource(R.string.lang_en),
                    selected = currentLanguage == AppLanguage.EN,
                    isTv = true,
                    onClick = { onSelectLanguage(AppLanguage.EN) }
                )
                MagicSelectableChip(
                    label = stringResource(R.string.lang_fr),
                    selected = currentLanguage == AppLanguage.FR,
                    isTv = true,
                    onClick = { onSelectLanguage(AppLanguage.FR) }
                )
                MagicSelectableChip(
                    label = stringResource(R.string.lang_ar),
                    selected = currentLanguage == AppLanguage.AR,
                    isTv = true,
                    onClick = { onSelectLanguage(AppLanguage.AR) }
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MagicSelectableChip(
                    label = stringResource(R.string.mode_auto),
                    selected = currentMode == InterfaceMode.AUTO,
                    isTv = true,
                    onClick = { onSelectMode(InterfaceMode.AUTO) }
                )
                MagicSelectableChip(
                    label = stringResource(R.string.mode_mobile),
                    selected = currentMode == InterfaceMode.MOBILE,
                    isTv = true,
                    onClick = { onSelectMode(InterfaceMode.MOBILE) }
                )
                MagicSelectableChip(
                    label = stringResource(R.string.mode_tv),
                    selected = currentMode == InterfaceMode.TV,
                    isTv = true,
                    onClick = { onSelectMode(InterfaceMode.TV) }
                )
            }
        }
    } else {
        Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MagicSelectableChip(
                    label = stringResource(R.string.lang_en),
                    selected = currentLanguage == AppLanguage.EN,
                    onClick = { onSelectLanguage(AppLanguage.EN) },
                    modifier = Modifier.weight(1f)
                )
                MagicSelectableChip(
                    label = stringResource(R.string.lang_fr),
                    selected = currentLanguage == AppLanguage.FR,
                    onClick = { onSelectLanguage(AppLanguage.FR) },
                    modifier = Modifier.weight(1f)
                )
                MagicSelectableChip(
                    label = stringResource(R.string.lang_ar),
                    selected = currentLanguage == AppLanguage.AR,
                    onClick = { onSelectLanguage(AppLanguage.AR) },
                    modifier = Modifier.weight(1f)
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MagicSelectableChip(
                    label = stringResource(R.string.mode_auto),
                    selected = currentMode == InterfaceMode.AUTO,
                    onClick = { onSelectMode(InterfaceMode.AUTO) },
                    modifier = Modifier.weight(1f)
                )
                MagicSelectableChip(
                    label = stringResource(R.string.mode_mobile),
                    selected = currentMode == InterfaceMode.MOBILE,
                    onClick = { onSelectMode(InterfaceMode.MOBILE) },
                    modifier = Modifier.weight(1f)
                )
                MagicSelectableChip(
                    label = stringResource(R.string.mode_tv),
                    selected = currentMode == InterfaceMode.TV,
                    onClick = { onSelectMode(InterfaceMode.TV) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun BrandHeader(isTv: Boolean) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            MagicLogoMark(size = if (isTv) 62.dp else 54.dp)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MagicCardElevated.copy(alpha = 0.85f),
                    border = BorderStroke(
                        1.dp,
                        Brush.horizontalGradient(listOf(MagicElectricBlue, MagicPurple))
                    )
                ) {
                    Text(
                        text = stringResource(R.string.login_badge),
                        style = MaterialTheme.typography.labelSmall,
                        color = MagicCyanGlow,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.headlineMedium.merge(
                        TextStyle(brush = MagicBrandSweep, fontWeight = FontWeight.ExtraBold)
                    )
                )
            }
        }
        Text(
            text = stringResource(R.string.login_title),
            style = if (isTv) MaterialTheme.typography.displayMedium else MaterialTheme.typography.headlineMedium,
            color = MagicTextPrimary
        )
        Text(
            text = stringResource(R.string.login_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = MagicTextSecondary
        )
    }
}

@Composable
private fun LoginFormCard(
    accountsState: AccountsUiState,
    authViewModel: AuthViewModel,
    isTv: Boolean,
    modifier: Modifier = Modifier
) {
    val form = accountsState.form
    val context = LocalContext.current
    val emptyClipboardMsg = stringResource(R.string.msg_clipboard_empty)
    val pastedMsg = stringResource(R.string.msg_link_pasted)
    var showClipboardHint by remember { mutableStateOf(false) }

    val m3uFilePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            var displayName = "Local M3U"
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) {
                        displayName = cursor.getString(idx)?.substringBeforeLast('.') ?: displayName
                    }
                }
            }
            authViewModel.importM3uFile(uri, displayName)
        }
    }

    fun readClipboardSanitized(): String? {
        val clipboard = context.applicationContext.getSystemService(ClipboardManager::class.java)
            ?: context.getSystemService(ClipboardManager::class.java)
            ?: return null
        val clip = clipboard.primaryClip ?: return null
        for (i in 0 until clip.itemCount) {
            val item = clip.getItemAt(i)
            val candidate = item.text?.toString()
                ?: item.uri?.toString()
                ?: item.coerceToText(context)?.toString()
                ?: ""
            val clean = UrlValidator.sanitizePastedUrl(candidate)
            if (clean.isNotEmpty()) return clean
        }
        return null
    }

    fun pasteInto(setter: (String) -> Unit): Boolean {
        val pasted = readClipboardSanitized()
        return if (pasted != null) {
            showClipboardHint = false
            setter(pasted)
            Toast.makeText(context, pastedMsg, Toast.LENGTH_SHORT).show()
            true
        } else {
            showClipboardHint = true
            Toast.makeText(context, emptyClipboardMsg, Toast.LENGTH_LONG).show()
            false
        }
    }

    MagicGlassCard(modifier = modifier) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MagicSelectableChip(
                    label = stringResource(R.string.tab_xtream),
                    selected = form.selectedTab == LoginTab.XTREAM,
                    isTv = isTv,
                    onClick = { authViewModel.selectTab(LoginTab.XTREAM) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("tab_xtream")
                )
                MagicSelectableChip(
                    label = stringResource(R.string.tab_m3u),
                    selected = form.selectedTab == LoginTab.M3U,
                    isTv = isTv,
                    onClick = { authViewModel.selectTab(LoginTab.M3U) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("tab_m3u")
                )
            }

            MagicTextField(
                value = form.profileName,
                onValueChange = authViewModel::updateProfileName,
                label = stringResource(R.string.field_profile_name),
                placeholder = stringResource(R.string.field_profile_hint),
                leadingIcon = Icons.Rounded.Badge,
                enabled = !form.isBusy,
                modifier = Modifier.testTag("input_profile_name")
            )

            if (form.selectedTab == LoginTab.XTREAM) {
                if (!form.useCustomServer && form.remoteServers.size > 1) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = stringResource(R.string.login_server_group_label),
                            style = MaterialTheme.typography.labelMedium,
                            color = MagicTextSecondary
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(form.remoteServers.size) { index ->
                                val group = form.remoteServers[index]
                                val chipLabel = group.name.ifBlank { "Server ${index + 1}" }
                                MagicSelectableChip(
                                    label = chipLabel,
                                    selected = form.selectedServerIndex == index,
                                    isTv = isTv,
                                    onClick = { authViewModel.selectRemoteServer(index) },
                                    modifier = Modifier.testTag("server_group_chip_$index")
                                )
                            }
                        }
                    }
                }

                if (form.useCustomServer) {
                    MagicTextField(
                        value = form.serverUrl,
                        onValueChange = authViewModel::updateServerUrl,
                        label = stringResource(R.string.field_server_url),
                        placeholder = stringResource(R.string.field_server_hint),
                        leadingIcon = Icons.Rounded.Dns,
                        onPaste = { pasteInto(authViewModel::updateServerUrl) },
                        onClear = { authViewModel.updateServerUrl("") },
                        singleLine = false,
                        maxLines = 2,
                        keyboardType = KeyboardType.Uri,
                        enabled = !form.isBusy,
                        modifier = Modifier.testTag("input_server_url")
                    )
                }

                MagicTextField(
                    value = form.username,
                    onValueChange = authViewModel::updateUsername,
                    label = stringResource(R.string.field_username),
                    leadingIcon = Icons.Rounded.Person,
                    enabled = !form.isBusy,
                    modifier = Modifier.testTag("input_username")
                )
                MagicTextField(
                    value = form.password,
                    onValueChange = authViewModel::updatePassword,
                    label = stringResource(R.string.field_password),
                    leadingIcon = Icons.Rounded.Lock,
                    isPassword = true,
                    passwordVisible = form.showPassword,
                    onTogglePassword = authViewModel::togglePasswordVisibility,
                    keyboardType = KeyboardType.Password,
                    imeAction = ImeAction.Done,
                    onImeAction = authViewModel::connectCurrentForm,
                    enabled = !form.isBusy,
                    modifier = Modifier.testTag("input_password")
                )

                ToggleOptionRow(
                    label = stringResource(R.string.toggle_remember_credentials),
                    checked = form.rememberCredentials,
                    onCheckedChange = authViewModel::setRememberCredentials,
                    enabled = !form.isBusy
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Start
                ) {
                    TextButton(
                        onClick = authViewModel::toggleCustomServer,
                        enabled = !form.isBusy,
                        modifier = Modifier.testTag("btn_toggle_custom_server")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Dns,
                            contentDescription = null,
                            tint = MagicCyanGlow,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(
                                if (form.useCustomServer) {
                                    R.string.login_use_default_server
                                } else {
                                    R.string.login_use_custom_server
                                }
                            ),
                            style = MaterialTheme.typography.labelMedium,
                            color = MagicCyanGlow
                        )
                    }
                }
            } else {
                MagicTextField(
                    value = form.m3uUrl,
                    onValueChange = {
                        showClipboardHint = false
                        authViewModel.updateM3uUrl(it)
                    },
                    label = stringResource(R.string.field_m3u_url),
                    placeholder = stringResource(R.string.field_m3u_hint),
                    leadingIcon = Icons.Rounded.Link,
                    onPaste = { pasteInto(authViewModel::updateM3uUrl) },
                    onClear = { authViewModel.updateM3uUrl("") },
                    singleLine = false,
                    maxLines = 4,
                    keyboardType = KeyboardType.Uri,
                    imeAction = ImeAction.Done,
                    onImeAction = authViewModel::connectCurrentForm,
                    enabled = !form.isBusy,
                    modifier = Modifier.testTag("input_m3u_url")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MagicSecondaryButton(
                        text = stringResource(R.string.action_paste),
                        icon = Icons.Rounded.ContentPaste,
                        isTv = isTv,
                        onClick = { pasteInto(authViewModel::updateM3uUrl) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("btn_paste_m3u_link")
                    )
                    MagicSecondaryButton(
                        text = stringResource(R.string.action_import_m3u_file),
                        icon = Icons.Rounded.FolderOpen,
                        isTv = isTv,
                        onClick = {
                            m3uFilePicker.launch(
                                arrayOf(
                                    "audio/x-mpegurl",
                                    "application/x-mpegurl",
                                    "application/vnd.apple.mpegurl",
                                    "text/plain",
                                    "application/octet-stream",
                                    "*/*"
                                )
                            )
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("btn_import_m3u_file")
                    )
                }

                if (showClipboardHint) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MagicCardElevated.copy(alpha = 0.85f),
                        border = BorderStroke(1.dp, MagicElectricBlue.copy(alpha = 0.45f))
                    ) {
                        Text(
                            text = stringResource(R.string.msg_clipboard_hint),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MagicCyanGlow,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }

            ToggleOptionRow(
                label = stringResource(R.string.toggle_auto_login),
                checked = form.autoLogin,
                onCheckedChange = authViewModel::setAutoLogin,
                enabled = !form.isBusy
            )

            if (form.isBusy) {
                SyncProgressBanner(stage = form.syncStage)
            }

            form.failure?.let { failure ->
                ErrorBanner(
                    failure = failure,
                    onDismiss = authViewModel::clearError
                )
            }

            Spacer(modifier = Modifier.height(2.dp))

            MagicPrimaryButton(
                text = stringResource(R.string.action_connect),
                icon = Icons.AutoMirrored.Rounded.Login,
                isTv = isTv,
                onClick = authViewModel::connectCurrentForm,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("btn_connect_iptv")
            )

            MagicSecondaryButton(
                text = stringResource(R.string.action_try_demo),
                icon = Icons.Rounded.Tv,
                isTv = isTv,
                onClick = authViewModel::startDemoMode,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("btn_try_demo")
            )

            Text(
                text = stringResource(R.string.demo_mode_hint),
                style = MaterialTheme.typography.labelSmall,
                color = MagicTextMuted
            )

            if (accountsState.activeAccount != null && form.isAddingAccount) {
                MagicSecondaryButton(
                    text = stringResource(R.string.action_cancel),
                    icon = Icons.Rounded.Tv,
                    isTv = isTv,
                    onClick = authViewModel::closeAddAccountForm,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun ToggleOptionRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    enabled: Boolean
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MagicTextSecondary,
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp)
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            enabled = enabled,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = MagicElectricBlue,
                uncheckedThumbColor = MagicTextMuted,
                uncheckedTrackColor = MagicCardElevated
            )
        )
    }
}

@Composable
private fun QuickInfoActionsRow(
    isTv: Boolean,
    onOpenGuide: () -> Unit,
    onOpenAbout: () -> Unit,
    onReplaySplash: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        MagicSecondaryButton(
            text = stringResource(R.string.action_setup_guide),
            icon = Icons.Rounded.Dns,
            isTv = isTv,
            onClick = onOpenGuide,
            modifier = Modifier.weight(1f)
        )
        MagicSecondaryButton(
            text = stringResource(R.string.action_about),
            icon = Icons.Rounded.Info,
            isTv = isTv,
            onClick = onOpenAbout,
            modifier = Modifier.weight(1f)
        )
        val replayDesc = stringResource(R.string.action_replay_splash)
        MagicSecondaryButton(
            text = "",
            icon = Icons.Rounded.Refresh,
            isTv = isTv,
            onClick = onReplaySplash,
            modifier = Modifier
                .semantics { contentDescription = replayDesc }
                .testTag("btn_replay_splash")
        )
    }
}

@Composable
private fun SavedAccountsQuickSection(
    accounts: List<IptvAccountEntity>,
    isTv: Boolean,
    onSelectAccount: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = stringResource(R.string.saved_accounts_quick),
            style = MaterialTheme.typography.titleMedium,
            color = MagicTextPrimary
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            items(accounts, key = { it.id }) { account ->
                MagicGlassCard(
                    modifier = Modifier.width(240.dp),
                    onClick = { onSelectAccount(account.id) }
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = if (account.accountType == AccountType.XTREAM) {
                                Icons.Rounded.AccountCircle
                            } else {
                                Icons.AutoMirrored.Rounded.PlaylistPlay
                            },
                            contentDescription = null,
                            tint = MagicCyanGlow,
                            modifier = Modifier.size(30.dp)
                        )
                        Column {
                            Text(
                                text = account.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = MagicTextPrimary
                            )
                            Text(
                                text = if (account.accountType == AccountType.XTREAM) {
                                    account.username.ifBlank { stringResource(R.string.hub_type_xtream) }
                                } else {
                                    account.serverUrl
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = MagicTextMuted
                            )
                        }
                    }
                }
            }
        }
    }
}
