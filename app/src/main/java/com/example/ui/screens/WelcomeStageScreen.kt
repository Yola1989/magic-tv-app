package com.example.ui.screens

import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SettingsRemote
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.Tablet
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.device.DetectedDeviceType
import com.example.data.preferences.AppLanguage
import com.example.data.preferences.InterfaceMode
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
import com.example.ui.theme.MagicSuccess
import com.example.ui.theme.MagicTextMuted
import com.example.ui.theme.MagicTextPrimary
import com.example.ui.theme.MagicTextSecondary
import com.example.ui.theme.MagicWarning

private enum class ModuleStatus(@StringRes val labelRes: Int, val tint: Color) {
    READY(R.string.status_ready, MagicSuccess),
    NEXT(R.string.status_next, MagicCyanGlow),
    PLANNED(R.string.status_planned, MagicWarning)
}

private data class RoadmapModule(
    val id: String,
    @StringRes val titleRes: Int,
    @StringRes val descRes: Int,
    val icon: ImageVector,
    val accent: Color,
    val status: ModuleStatus
)

@Composable
fun WelcomeStageScreen(
    uiState: MainUiState,
    onSelectLanguage: (AppLanguage) -> Unit,
    onSelectMode: (InterfaceMode) -> Unit,
    onOpenGuide: () -> Unit,
    onOpenAbout: () -> Unit,
    onReplaySplash: () -> Unit,
    modifier: Modifier = Modifier
) {
    val modules = remember {
        listOf(
            RoadmapModule(
                id = "tv_remote",
                titleRes = R.string.cap_tv_title,
                descRes = R.string.cap_tv_desc,
                icon = Icons.Rounded.SettingsRemote,
                accent = MagicElectricBlue,
                status = ModuleStatus.READY
            ),
            RoadmapModule(
                id = "xtream",
                titleRes = R.string.cap_xtream_title,
                descRes = R.string.cap_xtream_desc,
                icon = Icons.Rounded.Dns,
                accent = MagicCyanGlow,
                status = ModuleStatus.NEXT
            ),
            RoadmapModule(
                id = "security",
                titleRes = R.string.cap_security_title,
                descRes = R.string.cap_security_desc,
                icon = Icons.Rounded.Lock,
                accent = MagicPurple,
                status = ModuleStatus.NEXT
            ),
            RoadmapModule(
                id = "live_tv",
                titleRes = R.string.cap_live_title,
                descRes = R.string.cap_live_desc,
                icon = Icons.Rounded.LiveTv,
                accent = MagicElectricBlue,
                status = ModuleStatus.PLANNED
            ),
            RoadmapModule(
                id = "vod",
                titleRes = R.string.cap_vod_title,
                descRes = R.string.cap_vod_desc,
                icon = Icons.Rounded.Movie,
                accent = MagicPurple,
                status = ModuleStatus.PLANNED
            ),
            RoadmapModule(
                id = "player",
                titleRes = R.string.cap_player_title,
                descRes = R.string.cap_player_desc,
                icon = Icons.Rounded.PlayCircle,
                accent = MagicCyanGlow,
                status = ModuleStatus.PLANNED
            )
        )
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(MagicObsidian)
    ) {
        val useTvLayout = uiState.deviceProfile.resolveUseTvLayout(
            mode = uiState.interfaceMode,
            availableWidthDp = maxWidth.value.toInt()
        )

        MagicHeroBackground(
            modifier = Modifier.fillMaxSize(),
            scrimAlpha = if (useTvLayout) 0.62f else 0.72f
        )

        if (useTvLayout) {
            TvWelcomeLayout(
                uiState = uiState,
                modules = modules,
                onSelectLanguage = onSelectLanguage,
                onSelectMode = onSelectMode,
                onOpenGuide = onOpenGuide,
                onOpenAbout = onOpenAbout,
                onReplaySplash = onReplaySplash
            )
        } else {
            MobileWelcomeLayout(
                uiState = uiState,
                modules = modules,
                onSelectLanguage = onSelectLanguage,
                onSelectMode = onSelectMode,
                onOpenGuide = onOpenGuide,
                onOpenAbout = onOpenAbout,
                onReplaySplash = onReplaySplash
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MobileWelcomeLayout(
    uiState: MainUiState,
    modules: List<RoadmapModule>,
    onSelectLanguage: (AppLanguage) -> Unit,
    onSelectMode: (InterfaceMode) -> Unit,
    onOpenGuide: () -> Unit,
    onOpenAbout: () -> Unit,
    onReplaySplash: () -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .testTag("mobile_welcome_list"),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 620.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    MagicLogoMark(size = 64.dp)
                    Column(modifier = Modifier.weight(1f)) {
                        StageBadge()
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.headlineMedium.merge(
                                TextStyle(brush = MagicBrandSweep, fontWeight = FontWeight.ExtraBold)
                            )
                        )
                    }
                }

                Text(
                    text = stringResource(R.string.welcome_headline),
                    style = MaterialTheme.typography.displayMedium,
                    color = MagicTextPrimary
                )

                Text(
                    text = stringResource(R.string.welcome_subtitle),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MagicTextSecondary
                )

                DeviceStatusPill(
                    deviceType = uiState.deviceProfile.deviceType,
                    isTvLayoutActive = false
                )

                MagicPrimaryButton(
                    text = stringResource(R.string.action_setup_guide),
                    icon = Icons.Rounded.Dns,
                    onClick = onOpenGuide,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("btn_connection_guide")
                )

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MagicSecondaryButton(
                        text = stringResource(R.string.action_replay_splash),
                        icon = Icons.Rounded.Refresh,
                        onClick = onReplaySplash,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("btn_replay_splash")
                    )
                    MagicSecondaryButton(
                        text = stringResource(R.string.action_about),
                        icon = Icons.Rounded.Info,
                        onClick = onOpenAbout,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("btn_about_app")
                    )
                }
            }
        }

        item {
            LanguageSelectorCard(
                currentLanguage = uiState.language,
                isTv = false,
                onSelectLanguage = onSelectLanguage,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 620.dp)
            )
        }

        item {
            InterfaceModeCard(
                currentMode = uiState.interfaceMode,
                isTv = false,
                onSelectMode = onSelectMode,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 620.dp)
            )
        }

        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 620.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = stringResource(R.string.about_leanback_label),
                    style = MaterialTheme.typography.titleMedium,
                    color = MagicTextPrimary
                )
                MagicTvBannerPreview(modifier = Modifier.fillMaxWidth())
            }
        }

        item {
            Text(
                text = stringResource(R.string.section_capabilities),
                style = MaterialTheme.typography.titleLarge,
                color = MagicTextPrimary,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 620.dp)
                    .padding(top = 4.dp)
            )
        }

        items(modules, key = { it.id }) { module ->
            ModuleCard(
                module = module,
                isTv = false,
                onClick = onOpenGuide,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 620.dp)
            )
        }

        item {
            Spacer(
                modifier = Modifier
                    .height(16.dp)
                    .navigationBarsPadding()
            )
        }
    }
}

@Composable
private fun TvWelcomeLayout(
    uiState: MainUiState,
    modules: List<RoadmapModule>,
    onSelectLanguage: (AppLanguage) -> Unit,
    onSelectMode: (InterfaceMode) -> Unit,
    onOpenGuide: () -> Unit,
    onOpenAbout: () -> Unit,
    onReplaySplash: () -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .testTag("tv_welcome_screen"),
        contentPadding = PaddingValues(horizontal = 36.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(22.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(28.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1.25f),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        MagicLogoMark(size = 68.dp)
                        StageBadge()
                    }

                    Text(
                        text = stringResource(R.string.welcome_headline),
                        style = MaterialTheme.typography.displayMedium.merge(
                            TextStyle(brush = MagicBrandSweep)
                        )
                    )

                    Text(
                        text = stringResource(R.string.welcome_subtitle),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MagicTextSecondary
                    )

                    DeviceStatusPill(
                        deviceType = uiState.deviceProfile.deviceType,
                        isTvLayoutActive = true
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item {
                            MagicPrimaryButton(
                                text = stringResource(R.string.action_setup_guide),
                                icon = Icons.Rounded.Dns,
                                isTv = true,
                                onClick = onOpenGuide,
                                modifier = Modifier.testTag("tv_btn_connection_guide")
                            )
                        }
                        item {
                            MagicSecondaryButton(
                                text = stringResource(R.string.action_replay_splash),
                                icon = Icons.Rounded.Refresh,
                                isTv = true,
                                onClick = onReplaySplash,
                                modifier = Modifier.testTag("tv_btn_replay_splash")
                            )
                        }
                        item {
                            MagicSecondaryButton(
                                text = stringResource(R.string.action_about),
                                icon = Icons.Rounded.Info,
                                isTv = true,
                                onClick = onOpenAbout,
                                modifier = Modifier.testTag("tv_btn_about_app")
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f)) {
                    MagicTvBannerPreview(modifier = Modifier.fillMaxWidth())
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                LanguageSelectorCard(
                    currentLanguage = uiState.language,
                    isTv = true,
                    onSelectLanguage = onSelectLanguage,
                    modifier = Modifier.weight(1f)
                )
                InterfaceModeCard(
                    currentMode = uiState.interfaceMode,
                    isTv = true,
                    onSelectMode = onSelectMode,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.section_capabilities),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MagicTextPrimary
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SettingsRemote,
                        contentDescription = null,
                        tint = MagicCyanGlow,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = stringResource(R.string.tv_focus_hint),
                        style = MaterialTheme.typography.labelLarge,
                        color = MagicCyanGlow
                    )
                }
            }
        }

        item {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                contentPadding = PaddingValues(vertical = 6.dp)
            ) {
                items(modules, key = { it.id }) { module ->
                    ModuleCard(
                        module = module,
                        isTv = true,
                        onClick = onOpenGuide,
                        modifier = Modifier.width(300.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun StageBadge() {
    Surface(
        shape = RoundedCornerShape(50),
        color = MagicCardElevated.copy(alpha = 0.9f),
        border = BorderStroke(
            width = 1.dp,
            brush = Brush.horizontalGradient(listOf(MagicElectricBlue, MagicPurple))
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.AutoAwesome,
                contentDescription = null,
                tint = MagicCyanGlow,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = stringResource(R.string.welcome_badge),
                style = MaterialTheme.typography.labelSmall,
                color = MagicTextPrimary
            )
        }
    }
}

@Composable
private fun DeviceStatusPill(
    deviceType: DetectedDeviceType,
    isTvLayoutActive: Boolean
) {
    val (detectedIcon, detectedLabel) = when (deviceType) {
        DetectedDeviceType.ANDROID_TV -> Icons.Rounded.Tv to stringResource(R.string.device_detected_tv)
        DetectedDeviceType.TABLET -> Icons.Rounded.Tablet to stringResource(R.string.device_detected_tablet)
        DetectedDeviceType.MOBILE -> Icons.Rounded.Smartphone to stringResource(R.string.device_detected_mobile)
    }
    val activeLabel = if (isTvLayoutActive) {
        stringResource(R.string.device_active_tv)
    } else {
        stringResource(R.string.device_active_mobile)
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MagicCardElevated.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, MagicElectricBlue.copy(alpha = 0.3f))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = detectedIcon,
                    contentDescription = null,
                    tint = MagicCyanGlow,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = detectedLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = MagicTextPrimary
                )
            }
            Text(
                text = activeLabel,
                style = MaterialTheme.typography.bodyMedium,
                color = MagicTextMuted
            )
        }
    }
}

@Composable
private fun LanguageSelectorCard(
    currentLanguage: AppLanguage,
    isTv: Boolean,
    onSelectLanguage: (AppLanguage) -> Unit,
    modifier: Modifier = Modifier
) {
    MagicGlassCard(modifier = modifier) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Language,
                    contentDescription = null,
                    tint = MagicElectricBlue,
                    modifier = Modifier.size(22.dp)
                )
                Text(
                    text = stringResource(R.string.section_language),
                    style = MaterialTheme.typography.titleMedium,
                    color = MagicTextPrimary
                )
            }
            Text(
                text = stringResource(R.string.section_language_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = MagicTextSecondary
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MagicSelectableChip(
                    label = stringResource(R.string.lang_en),
                    selected = currentLanguage == AppLanguage.EN,
                    isTv = isTv,
                    onClick = { onSelectLanguage(AppLanguage.EN) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("lang_chip_en")
                )
                MagicSelectableChip(
                    label = stringResource(R.string.lang_fr),
                    selected = currentLanguage == AppLanguage.FR,
                    isTv = isTv,
                    onClick = { onSelectLanguage(AppLanguage.FR) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("lang_chip_fr")
                )
                MagicSelectableChip(
                    label = stringResource(R.string.lang_ar),
                    selected = currentLanguage == AppLanguage.AR,
                    isTv = isTv,
                    onClick = { onSelectLanguage(AppLanguage.AR) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("lang_chip_ar")
                )
            }
        }
    }
}

@Composable
private fun InterfaceModeCard(
    currentMode: InterfaceMode,
    isTv: Boolean,
    onSelectMode: (InterfaceMode) -> Unit,
    modifier: Modifier = Modifier
) {
    MagicGlassCard(modifier = modifier) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Tv,
                    contentDescription = null,
                    tint = MagicPurple,
                    modifier = Modifier.size(22.dp)
                )
                Text(
                    text = stringResource(R.string.section_display_mode),
                    style = MaterialTheme.typography.titleMedium,
                    color = MagicTextPrimary
                )
            }
            Text(
                text = stringResource(R.string.section_display_mode_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = MagicTextSecondary
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MagicSelectableChip(
                    label = stringResource(R.string.mode_auto),
                    selected = currentMode == InterfaceMode.AUTO,
                    isTv = isTv,
                    onClick = { onSelectMode(InterfaceMode.AUTO) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("mode_chip_auto")
                )
                MagicSelectableChip(
                    label = stringResource(R.string.mode_mobile),
                    selected = currentMode == InterfaceMode.MOBILE,
                    isTv = isTv,
                    onClick = { onSelectMode(InterfaceMode.MOBILE) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("mode_chip_mobile")
                )
                MagicSelectableChip(
                    label = stringResource(R.string.mode_tv),
                    selected = currentMode == InterfaceMode.TV,
                    isTv = isTv,
                    onClick = { onSelectMode(InterfaceMode.TV) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("mode_chip_tv")
                )
            }
        }
    }
}

@Composable
private fun ModuleCard(
    module: RoadmapModule,
    isTv: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    MagicGlassCard(
        modifier = modifier.testTag("module_card_${module.id}"),
        onClick = onClick
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(if (isTv) 48.dp else 44.dp)
                        .clip(CircleShape)
                        .background(module.accent.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = module.icon,
                        contentDescription = null,
                        tint = module.accent,
                        modifier = Modifier.size(if (isTv) 26.dp else 22.dp)
                    )
                }

                Surface(
                    shape = RoundedCornerShape(50),
                    color = module.status.tint.copy(alpha = 0.15f),
                    border = BorderStroke(1.dp, module.status.tint.copy(alpha = 0.45f))
                ) {
                    Text(
                        text = stringResource(module.status.labelRes),
                        style = MaterialTheme.typography.labelSmall,
                        color = module.status.tint,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Text(
                text = stringResource(module.titleRes),
                style = if (isTv) MaterialTheme.typography.titleLarge else MaterialTheme.typography.titleMedium,
                color = MagicTextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Text(
                text = stringResource(module.descRes),
                style = MaterialTheme.typography.bodyMedium,
                color = MagicTextSecondary,
                maxLines = if (isTv) 3 else 4,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
