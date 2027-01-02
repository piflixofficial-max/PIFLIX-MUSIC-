package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.player.PlayerUiState
import com.example.player.SleepTimerOption
import com.example.ui.components.AnimatedEntranceItem
import com.example.ui.components.ClayPanel
import com.example.ui.components.CollapsingLargeEditorialTitle
import com.example.ui.components.CollapsingTopChrome
import com.example.ui.components.PiFlixThemeSwitch
import com.example.ui.components.SwipeBackAnywhereContainer
import com.example.ui.components.TerminalBadge
import com.example.ui.components.formatDurationMs
import com.example.ui.components.rememberScrollCondenseState
import com.example.ui.theme.PiFlixTheme
import kotlin.math.abs
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    playerState: PlayerUiState,
    isDarkTheme: Boolean,
    waitingForWifi: Boolean,
    bottomContentPadding: PaddingValues,
    onBack: () -> Unit,
    onOpenDrawer: () -> Unit,
    onScrollCondenseChange: (Boolean) -> Unit,
    onAutomixEnabledChange: (Boolean) -> Unit,
    onAutomixSecondsChange: (Float) -> Unit,
    onSameAlbumGaplessChange: (Boolean) -> Unit,
    onNormalizeVolumeChange: (Boolean) -> Unit,
    onVibeEnabledChange: (Boolean) -> Unit,
    onEqChange: (Float, Float, Float) -> Unit,
    onSleepTimerSelect: (SleepTimerOption) -> Unit,
    onWifiOnlyChange: (Boolean) -> Unit,
    onSmartPrecacheChange: (Boolean) -> Unit,
    onToggleTheme: () -> Unit,
    onOpenWidgets: () -> Unit = {}
) {
    val colors = PiFlixTheme.colors
    val prefs = playerState.preferences
    val listState = rememberLazyListState()
    val condensed = rememberScrollCondenseState(listState)
    LaunchedEffect(condensed) { onScrollCondenseChange(condensed) }

    val switchColors = SwitchDefaults.colors(
        checkedThumbColor = Color.White,
        checkedTrackColor = colors.accentCrimson,
        uncheckedThumbColor = colors.textMuted,
        uncheckedTrackColor = colors.backgroundDeep
    )

    val eqPresets = remember {
        listOf(
            Triple("Flat", Triple(0f, 0f, 0f), "eq_preset_flat"),
            Triple("Bass", Triple(8f, -1f, 2f), "eq_preset_bass"),
            Triple("Vocal", Triple(-2f, 6f, 3f), "eq_preset_vocal"),
            Triple("Warm", Triple(5f, 2f, -3f), "eq_preset_warm"),
            Triple("Treble", Triple(-2f, 1f, 8f), "eq_preset_treble")
        )
    }

    SwipeBackAnywhereContainer(onBack = onBack) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.canvasBg)
        ) {
            CollapsingTopChrome(
                compactTitle = stringResource(R.string.module_settings),
                badgeText = if (playerState.sleepRemainingMs > 0L) {
                    formatDurationMs(playerState.sleepRemainingMs)
                } else {
                    null
                },
                listState = listState,
                onOpenDrawer = onOpenDrawer,
                onBack = onBack
            )

            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 4.dp,
                    bottom = bottomContentPadding.calculateBottomPadding() + 24.dp
                ),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item(key = "settings_header") {
                    AnimatedEntranceItem(index = 0) {
                        CollapsingLargeEditorialTitle(
                            title = stringResource(R.string.module_settings),
                            eyebrow = stringResource(R.string.module_settings_sub),
                            listState = listState
                        )
                    }
                }

                item(key = "settings_playback") {
                    AnimatedEntranceItem(index = 1) {
                        ClayPanel(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                SettingsSectionHeader(
                                    icon = Icons.Default.Settings,
                                    title = stringResource(R.string.settings_playback_section),
                                    accent = colors.accentCrimson
                                )
                                SettingsSwitchRow(
                                    title = stringResource(R.string.settings_vibe_title),
                                    subtitle = stringResource(R.string.settings_vibe_sub),
                                    checked = prefs.vibeEnabled,
                                    onCheckedChange = onVibeEnabledChange,
                                    switchColors = switchColors,
                                    tag = "audio_vibe_switch"
                                )
                                HorizontalDivider(color = colors.borderHighlight.copy(alpha = 0.5f))
                                SettingsSwitchRow(
                                    title = stringResource(R.string.audio_automix_title),
                                    checked = prefs.automixEnabled,
                                    onCheckedChange = onAutomixEnabledChange,
                                    switchColors = switchColors,
                                    tag = "audio_automix_switch"
                                )
                                if (prefs.automixEnabled) {
                                    Text(
                                        text = stringResource(
                                            R.string.settings_crossfade_label,
                                            prefs.automixSeconds.roundToInt()
                                        ),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = colors.accentCopperBright
                                    )
                                    Slider(
                                        value = prefs.automixSeconds.coerceIn(1f, 12f),
                                        onValueChange = onAutomixSecondsChange,
                                        valueRange = 1f..12f,
                                        colors = SliderDefaults.colors(
                                            thumbColor = colors.accentCopperBright,
                                            activeTrackColor = colors.accentCopperBright
                                        ),
                                        modifier = Modifier.testTag("audio_automix_slider")
                                    )
                                }
                                HorizontalDivider(color = colors.borderHighlight.copy(alpha = 0.5f))
                                SettingsSwitchRow(
                                    title = stringResource(R.string.audio_gapless_title),
                                    checked = prefs.sameAlbumGapless,
                                    onCheckedChange = onSameAlbumGaplessChange,
                                    switchColors = switchColors,
                                    tag = "audio_gapless_switch"
                                )
                                HorizontalDivider(color = colors.borderHighlight.copy(alpha = 0.5f))
                                SettingsSwitchRow(
                                    title = stringResource(R.string.audio_normalize_title),
                                    checked = prefs.normalizeVolume,
                                    onCheckedChange = onNormalizeVolumeChange,
                                    switchColors = switchColors,
                                    tag = "audio_normalize_switch"
                                )
                            }
                        }
                    }
                }

                item(key = "settings_eq") {
                    AnimatedEntranceItem(index = 2) {
                        ClayPanel(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                SettingsSectionHeader(
                                    icon = Icons.Default.GraphicEq,
                                    title = stringResource(R.string.audio_eq_title),
                                    accent = colors.textMuted
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    eqPresets.forEach { (label, bands, tag) ->
                                        val isSelected = abs(prefs.eqBassDb - bands.first) < 0.5f &&
                                            abs(prefs.eqMidDb - bands.second) < 0.5f &&
                                            abs(prefs.eqTrebleDb - bands.third) < 0.5f
                                        FilterChip(
                                            selected = isSelected,
                                            onClick = { onEqChange(bands.first, bands.second, bands.third) },
                                            label = { Text(label, maxLines = 1) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = colors.accentCrimson,
                                                selectedLabelColor = Color.White
                                            ),
                                            modifier = Modifier
                                                .defaultMinSize(minHeight = 48.dp)
                                                .testTag(tag)
                                        )
                                    }
                                }
                                Spacer(Modifier.height(2.dp))
                                EqBandSlider("Low · 60Hz", prefs.eqBassDb) {
                                    onEqChange(it, prefs.eqMidDb, prefs.eqTrebleDb)
                                }
                                EqBandSlider("Mid · 1kHz", prefs.eqMidDb) {
                                    onEqChange(prefs.eqBassDb, it, prefs.eqTrebleDb)
                                }
                                EqBandSlider("High · 12kHz", prefs.eqTrebleDb) {
                                    onEqChange(prefs.eqBassDb, prefs.eqMidDb, it)
                                }
                            }
                        }
                    }
                }

                item(key = "settings_sleep") {
                    AnimatedEntranceItem(index = 3) {
                        ClayPanel(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    SettingsSectionHeader(
                                        icon = Icons.Default.Timer,
                                        title = stringResource(R.string.audio_sleep_title),
                                        accent = colors.textMuted
                                    )
                                    if (playerState.sleepRemainingMs > 0L) {
                                        TerminalBadge(
                                            text = formatDurationMs(playerState.sleepRemainingMs),
                                            accent = colors.accentCopperBright
                                        )
                                    }
                                }
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    SleepTimerOption.entries.forEach { opt ->
                                        FilterChip(
                                            selected = playerState.sleepTimerOption == opt,
                                            onClick = { onSleepTimerSelect(opt) },
                                            label = { Text(opt.label, maxLines = 1) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = colors.accentCrimson,
                                                selectedLabelColor = Color.White
                                            ),
                                            modifier = Modifier
                                                .defaultMinSize(minHeight = 48.dp)
                                                .testTag("sleep_timer_${opt.name.lowercase()}")
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                item(key = "settings_offline") {
                    AnimatedEntranceItem(index = 4) {
                        ClayPanel(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                SettingsSectionHeader(
                                    icon = Icons.Default.Wifi,
                                    title = stringResource(R.string.settings_offline_section),
                                    accent = colors.textMuted
                                )
                                SettingsSwitchRow(
                                    title = stringResource(R.string.settings_wifi_title),
                                    subtitle = if (waitingForWifi) {
                                        stringResource(R.string.settings_wifi_waiting)
                                    } else {
                                        stringResource(R.string.settings_wifi_sub)
                                    },
                                    subtitleColor = if (waitingForWifi) colors.accentCopperBright else colors.textMuted,
                                    checked = prefs.wifiOnlyDownloads,
                                    onCheckedChange = onWifiOnlyChange,
                                    switchColors = switchColors,
                                    tag = "settings_wifi_only_switch"
                                )
                                HorizontalDivider(color = colors.borderHighlight.copy(alpha = 0.5f))
                                SettingsSwitchRow(
                                    title = stringResource(R.string.settings_precache_title),
                                    subtitle = stringResource(R.string.settings_precache_sub),
                                    checked = prefs.smartPrecacheNext,
                                    onCheckedChange = onSmartPrecacheChange,
                                    switchColors = SwitchDefaults.colors(
                                        checkedThumbColor = Color.White,
                                        checkedTrackColor = colors.accentGreen,
                                        uncheckedThumbColor = colors.textMuted,
                                        uncheckedTrackColor = colors.backgroundDeep
                                    ),
                                    tag = "settings_precache_switch"
                                )
                            }
                        }
                    }
                }

                item(key = "settings_appearance") {
                    AnimatedEntranceItem(index = 5) {
                        ClayPanel(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                SettingsSectionHeader(
                                    icon = Icons.Default.Palette,
                                    title = stringResource(R.string.settings_appearance_section),
                                    accent = colors.accentCrimson
                                )
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = 48.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                                        Text(
                                            text = stringResource(R.string.settings_dark_theme_title),
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.SemiBold
                                            ),
                                            color = colors.textPrimary
                                        )
                                        Text(
                                            text = stringResource(R.string.settings_dark_theme_sub),
                                            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp),
                                            color = colors.textMuted
                                        )
                                    }
                                    PiFlixThemeSwitch(
                                        isDark = isDarkTheme,
                                        onToggle = onToggleTheme,
                                        modifier = Modifier.testTag("settings_theme_switch")
                                    )
                                }
                            }
                        }
                    }
                }

                item(key = "settings_widgets") {
                    AnimatedEntranceItem(index = 6) {
                        ClayPanel(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(onClick = onOpenWidgets)
                                .testTag("settings_open_widgets"),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 64.dp)
                                    .padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Widgets,
                                    contentDescription = null,
                                    tint = colors.accentCrimson,
                                    modifier = Modifier.size(22.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(R.string.settings_widgets_title),
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.SemiBold
                                        ),
                                        color = colors.textPrimary
                                    )
                                    Text(
                                        text = stringResource(R.string.settings_widgets_sub),
                                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp),
                                        color = colors.textMuted
                                    )
                                }
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    contentDescription = null,
                                    tint = colors.textMuted,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsSectionHeader(
    icon: ImageVector,
    title: String,
    accent: Color
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = accent,
            modifier = Modifier.size(18.dp)
        )
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = accent
        )
    }
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    switchColors: androidx.compose.material3.SwitchColors,
    tag: String,
    subtitle: String? = null,
    subtitleColor: Color = PiFlixTheme.colors.textMuted
) {
    val colors = PiFlixTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = colors.textPrimary
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp),
                    color = subtitleColor
                )
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = switchColors,
            modifier = Modifier.testTag(tag)
        )
    }
}

@Composable
private fun EqBandSlider(label: String, valueDb: Float, onChange: (Float) -> Unit) {
    val colors = PiFlixTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "$label ${if (valueDb >= 0) "+" else ""}${valueDb.roundToInt()}dB",
            style = MaterialTheme.typography.labelMedium,
            color = colors.textMuted,
            modifier = Modifier.width(126.dp)
        )
        Slider(
            value = valueDb.coerceIn(-20f, 20f),
            onValueChange = onChange,
            valueRange = -20f..20f,
            colors = SliderDefaults.colors(
                thumbColor = colors.accentCrimson,
                activeTrackColor = colors.accentCrimson
            ),
            modifier = Modifier.weight(1f)
        )
    }
}
