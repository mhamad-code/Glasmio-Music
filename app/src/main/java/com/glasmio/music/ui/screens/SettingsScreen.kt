package com.glasmio.music.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.glasmio.music.BuildConfig
import com.glasmio.music.MusicViewModel
import com.glasmio.music.ScanState
import com.glasmio.music.data.AppLanguage
import com.glasmio.music.data.AppSettings
import com.glasmio.music.data.FolderInfo
import com.glasmio.music.data.GlassThemePreset
import com.glasmio.music.data.LayoutOverride
import com.glasmio.music.data.SongStylePreference
import com.glasmio.music.data.ThemeMode
import com.glasmio.music.data.Track
import com.glasmio.music.ui.AppStrings
import com.glasmio.music.ui.LocalStrings
import com.glasmio.music.ui.components.folderLabel
import com.glasmio.music.ui.formatTime
import com.glasmio.music.ui.isRtlLayout
import com.glasmio.music.update.GitHubSource
import io.github.neoruaa.glasmio.core.GlasmioTheme
import io.github.neoruaa.glasmio.core.IosTypography
import io.github.neoruaa.glasmio.glass.render.isRuntimeShaderSupported
import io.github.neoruaa.glasmio.icons.SfIcon
import io.github.neoruaa.glasmio.preference.GlasmioListPreference
import io.github.neoruaa.glasmio.preference.GlasmioPreferenceEntry
import io.github.neoruaa.glasmio.preference.GlasmioPreferenceGroupTitle
import io.github.neoruaa.glasmio.preference.GlasmioSwitchPreference
import io.github.neoruaa.glasmio.ui.GlasmioActionSheetContent
import io.github.neoruaa.glasmio.ui.GlasmioBottomSheet
import io.github.neoruaa.glasmio.ui.GlasmioGroupedList
import io.github.neoruaa.glasmio.ui.GlasmioIconButton
import io.github.neoruaa.glasmio.ui.GlasmioListRow
import io.github.neoruaa.glasmio.ui.GlasmioListRowText
import io.github.neoruaa.glasmio.ui.GlasmioSegmentedControl
import io.github.neoruaa.glasmio.ui.GlasmioSheetToolbarButton
import io.github.neoruaa.glasmio.ui.GlasmioSheetTopToolbar
import io.github.neoruaa.glasmio.ui.GlasmioSlider
import io.github.neoruaa.glasmio.ui.GlasmioSwitch
import io.github.neoruaa.glasmio.ui.GlasmioTopBar
import io.github.neoruaa.glasmio.ui.LocalGlasmioSheetContentPadding
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/** Every settings section has its own page. IDs are the Remote Config contract. */
private enum class SettingsSection(val id: String, val icon: String) {
    Appearance("appearance", "paintpalette"),
    AppIcon("app_icon", "photo"),
    Updates("updates", "arrow.down.circle"),
    Audio("audio", "waveform"),
    Playback("playback", "play.fill"),
    Library("library", "music.note.list"),
    Widgets("widgets", "square.stack.3d.up"),
    LockScreen("lockscreen", "lock"),
    Lyrics("lyrics", "text.badge.plus"),
    Storage("storage", "folder"),
    About("about", "info.circle"),
}

@Composable
private fun SettingsSection.title(strings: AppStrings): String = when (this) {
    SettingsSection.Appearance -> strings.sectionAppearanceTitle
    SettingsSection.AppIcon -> strings.sectionAppIconTitle
    SettingsSection.Updates -> strings.sectionUpdatesTitle
    SettingsSection.Audio -> strings.sectionAudioTitle
    SettingsSection.Playback -> strings.sectionPlaybackTitle
    SettingsSection.Library -> strings.sectionLibraryTitle
    SettingsSection.Widgets -> strings.sectionWidgetsTitle
    SettingsSection.LockScreen -> strings.sectionLockScreenTitle
    SettingsSection.Lyrics -> strings.sectionLyricsTitle
    SettingsSection.Storage -> strings.sectionStorageTitle
    SettingsSection.About -> strings.sectionAboutTitle
}

@Composable
private fun SettingsSection.description(strings: AppStrings): String = when (this) {
    SettingsSection.Appearance -> strings.sectionAppearanceDesc
    SettingsSection.AppIcon -> strings.sectionAppIconDesc
    SettingsSection.Updates -> strings.sectionUpdatesDesc
    SettingsSection.Audio -> strings.sectionAudioDesc
    SettingsSection.Playback -> strings.sectionPlaybackDesc
    SettingsSection.Library -> strings.sectionLibraryDesc
    SettingsSection.Widgets -> strings.sectionWidgetsDesc
    SettingsSection.LockScreen -> strings.sectionLockScreenDesc
    SettingsSection.Lyrics -> strings.sectionLyricsDesc
    SettingsSection.Storage -> strings.sectionStorageDesc
    SettingsSection.About -> strings.sectionAboutDesc
}

@Composable
fun SettingsScreen(
    vm: MusicViewModel,
    settings: AppSettings,
    tracks: List<Track>,
    excludedFolders: Set<String>,
    listState: LazyListState,
    bottomPadding: Dp,
) {
    val strings = LocalStrings.current
    val colors = GlasmioTheme.colors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val scanState by vm.scanState.collectAsStateWithLifecycle()
    val sleepTimer by vm.sleepTimer.collectAsStateWithLifecycle()
    val audioState by vm.audioEffectState.collectAsStateWithLifecycle()
    val playerState by vm.playerState.collectAsStateWithLifecycle()
    val remoteConfig by vm.remoteConfig.collectAsStateWithLifecycle()
    val updateState by vm.updateState.collectAsStateWithLifecycle()
    val cacheVersion by vm.artworkRepository.cacheVersion.collectAsStateWithLifecycle()
    val cacheStats = remember(cacheVersion) { vm.artworkRepository.cacheStats() }

    var sectionId by rememberSaveable { mutableStateOf<String?>(null) }
    var showFolders by rememberSaveable { mutableStateOf(false) }
    var showSleep by rememberSaveable { mutableStateOf(false) }

    val folders = remember(tracks, excludedFolders, strings.arabic) {
        val counts = tracks.groupingBy { it.folder }.eachCount()
        (counts.keys + excludedFolders).distinct()
            .sortedBy { folderLabel(it, strings).lowercase() }
            .map { path -> FolderInfo(path, counts[path] ?: 0, path in excludedFolders) }
    }

    val sleepSubtitle = when {
        !sleepTimer.active -> strings.sleepTimerDesc
        sleepTimer.endOfTrack -> strings.sleepEndOfTrackActive
        sleepTimer.remainingMs != null -> "${strings.sleepActive} · ${formatTime(sleepTimer.remainingMs ?: 0L)}"
        else -> strings.sleepTimerDesc
    }
    val rtl = isRtlLayout(settings, strings.arabic)
    val activeSection = SettingsSection.entries.firstOrNull { it.id == sectionId }
    val closeSection: () -> Unit = { sectionId = null }
    BackHandler(enabled = activeSection != null) { closeSection() }

    if (activeSection == null) {
        Column(Modifier.fillMaxSize()) {
            Box(Modifier.statusBarsPadding()) {
                GlasmioTopBar(title = strings.settings)
            }
            LazyColumn(
                state = listState,
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = bottomPadding + 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                item(key = "settings-sections") {
                    Column {
                        val order = remoteConfig.orderedSectionIds(SettingsSection.entries.map { it.id })
                        GlasmioGroupedList {
                            var first = true
                            order.forEach { id ->
                                val section = SettingsSection.entries.firstOrNull { it.id == id } ?: return@forEach
                                GlasmioListRow(
                                    title = section.title(strings),
                                    subtitle = section.description(strings),
                                    detail = if (section == SettingsSection.Updates && updateState.updateAvailable) {
                                        strings.updateAvailableBadge
                                    } else null,
                                    systemName = section.icon,
                                    showTopSeparator = !first,
                                    onClick = { sectionId = section.id },
                                )
                                first = false
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = strings.settingsAutoSaved,
                            style = IosTypography.caption,
                            color = colors.secondaryContent,
                            modifier = Modifier.padding(horizontal = 8.dp),
                        )
                    }
                }
            }
        }
    } else {
        when (activeSection) {
            SettingsSection.Appearance -> AppearanceSettingsPage(vm, settings, rtl, strings, closeSection, bottomPadding)
            SettingsSection.AppIcon -> SettingsDetailPage(strings.sectionAppIconTitle, closeSection, bottomPadding) {
                Column {
                    GlasmioPreferenceGroupTitle(strings.appIconSection)
                    AppIconSection(vm = vm, settings = settings)
                }
            }
            SettingsSection.Updates -> SettingsDetailPage(strings.sectionUpdatesTitle, closeSection, bottomPadding) {
                UpdateCenterContent(vm = vm, settings = settings)
            }
            SettingsSection.Audio -> AudioSettingsPage(vm, settings, audioState, strings, closeSection, bottomPadding)
            SettingsSection.Playback -> PlaybackSettingsPage(
                vm, settings, sleepSubtitle, strings,
                sleepEnabled = remoteConfig.featureEnabled("sleep_timer"),
                onOpenSleep = { showSleep = true },
                onBack = closeSection,
                bottomPadding = bottomPadding,
            )
            SettingsSection.Library -> LibrarySettingsPage(
                vm, settings, tracks, folders, scanState, strings,
                onOpenFolders = { showFolders = true },
                onBack = closeSection,
                bottomPadding = bottomPadding,
            )
            SettingsSection.Widgets -> WidgetsSettingsPage(strings, closeSection, bottomPadding)
            SettingsSection.LockScreen -> LockScreenSettingsPage(strings, closeSection, bottomPadding)
            SettingsSection.Lyrics -> LyricsSettingsPage(strings, closeSection, bottomPadding)
            SettingsSection.Storage -> StorageSettingsPage(
                tracks, cacheStats, strings,
                onClearCache = {
                    scope.launch {
                        vm.artworkRepository.clearCache()
                        Toast.makeText(context, strings.clearCacheDone, Toast.LENGTH_SHORT).show()
                    }
                },
                onBack = closeSection,
                bottomPadding = bottomPadding,
            )
            SettingsSection.About -> AboutSettingsPage(strings, closeSection, bottomPadding)
        }
    }

    GlasmioBottomSheet(
        onDismissRequest = { showFolders = false },
        visible = showFolders,
        title = strings.musicFolders,
        topBar = {
            GlasmioSheetTopToolbar(
                title = strings.musicFolders,
                actions = {
                    GlasmioSheetToolbarButton(onClick = { showFolders = false }) {
                        SfIcon("xmark", strings.close, size = 19.dp)
                    }
                },
            )
        },
    ) {
        val chrome = LocalGlasmioSheetContentPadding.current
        Column(
            Modifier.fillMaxWidth().padding(chrome).verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
        ) {
            Text(
                text = strings.excludeFolderDesc,
                style = IosTypography.subheadline,
                color = colors.secondaryContent,
                modifier = Modifier.padding(start = 4.dp, bottom = 12.dp),
            )
            if (folders.isEmpty()) {
                Text(
                    text = strings.noFolders,
                    style = IosTypography.body,
                    color = colors.secondaryContent,
                    modifier = Modifier.padding(20.dp),
                )
            } else {
                GlasmioGroupedList {
                    folders.forEachIndexed { index, folder ->
                        GlasmioListRow(
                            title = folderLabel(folder.path, strings),
                            subtitle = "${strings.songs(folder.trackCount)} · ${
                                if (folder.excluded) strings.excludedFolder else strings.includedFolder
                            }",
                            showTopSeparator = index != 0,
                            trailing = {
                                GlasmioSwitch(
                                    checked = !folder.excluded,
                                    onCheckedChange = { included ->
                                        vm.setFolderExcluded(folder.path, !included)
                                    },
                                )
                            },
                        )
                    }
                }
            }
            Spacer(Modifier.padding(bottom = 24.dp))
        }
    }

    GlasmioBottomSheet(
        onDismissRequest = { showSleep = false },
        visible = showSleep,
        fitContent = true,
    ) {
        GlasmioActionSheetContent(title = strings.sleepTimer, message = sleepSubtitle) {
            if (sleepTimer.active) {
                GlasmioListRow(
                    title = strings.sleepOff,
                    systemName = "xmark.circle.fill",
                    showTopSeparator = false,
                    onClick = {
                        vm.cancelSleepTimer()
                        showSleep = false
                    },
                )
            }
            GlasmioListRow(
                title = strings.sleepEndOfTrack,
                systemName = "music.note",
                showTopSeparator = !sleepTimer.active,
                enabled = playerState.currentTrackId != null,
                onClick = {
                    vm.setSleepAtEndOfTrack()
                    showSleep = false
                },
            )
            listOf(5, 10, 15, 30, 45, 60).forEach { minutes ->
                GlasmioListRow(
                    title = strings.sleepAfterMinutes.replace("%d", minutes.toString()),
                    systemName = "timer",
                    onClick = {
                        vm.setSleepTimer(minutes)
                        showSleep = false
                    },
                )
            }
        }
    }
}

@Composable
private fun SettingsDetailPage(
    title: String,
    onBack: () -> Unit,
    bottomPadding: Dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    val strings = LocalStrings.current
    val colors = GlasmioTheme.colors
    Column(Modifier.fillMaxSize()) {
        Box(Modifier.statusBarsPadding()) {
            GlasmioTopBar(
                title = title,
                navigation = {
                    GlasmioIconButton(onClick = onBack, size = 48.dp) {
                        SfIcon("chevron.left", strings.back, size = 20.dp)
                    }
                },
            )
        }
        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = bottomPadding + 24.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            content()
            Text(
                text = strings.settingsAutoSaved,
                style = IosTypography.caption,
                color = colors.secondaryContent,
                modifier = Modifier.padding(horizontal = 8.dp),
            )
        }
    }
}

@Composable
private fun AppearanceSettingsPage(
    vm: MusicViewModel,
    settings: AppSettings,
    rtl: Boolean,
    strings: AppStrings,
    onBack: () -> Unit,
    bottomPadding: Dp,
) {
    SettingsDetailPage(strings.sectionAppearanceTitle, onBack, bottomPadding) {
        Column {
            GlasmioPreferenceGroupTitle(strings.themeStudio)
            GlasmioGroupedList {
                GlasmioListPreference(
                    title = { GlasmioListRowText(strings.themePreset) },
                    description = strings.themePresetDesc,
                    selectedValue = settings.glassTheme,
                    values = GlassThemePreset.entries,
                    valueText = { preset ->
                        when (preset) {
                            GlassThemePreset.Emerald -> strings.themeEmerald
                            GlassThemePreset.Midnight -> strings.themeMidnight
                            GlassThemePreset.Frost -> strings.themeFrost
                            GlassThemePreset.Rose -> strings.themeRose
                        }
                    },
                    onValueSelected = { preset ->
                        vm.updateSettings { it.copy(glassTheme = preset, themeUserSet = true) }
                    },
                    showTopSeparator = false,
                )
                GlasmioPreferenceEntry(
                    title = { GlasmioListRowText(strings.theme) },
                    content = {
                        GlasmioSegmentedControl(
                            items = listOf(
                                ThemeMode.System to strings.themeSystem,
                                ThemeMode.Light to strings.themeLight,
                                ThemeMode.Dark to strings.themeDark,
                            ),
                            selected = settings.themeMode,
                            onSelected = { mode ->
                                vm.updateSettings { it.copy(themeMode = mode) }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            height = 36.dp,
                        )
                    },
                )
                GlasmioSwitchPreference(
                    title = { GlasmioListRowText(strings.dynamicAlbumColors) },
                    description = if (settings.dynamicAlbumColors) {
                        strings.dynamicAlbumColorsDesc
                    } else {
                        strings.dynamicAlbumColorsOff
                    },
                    checked = settings.dynamicAlbumColors,
                    onCheckedChange = { enabled ->
                        vm.updateSettings { it.copy(dynamicAlbumColors = enabled) }
                    },
                    rowClickable = true,
                )
            }
        }
        Column {
            GlasmioPreferenceGroupTitle(strings.appearance)
            GlasmioGroupedList {
                GlasmioSwitchPreference(
                    title = { GlasmioListRowText(strings.liquidGlass) },
                    description = strings.liquidGlassDesc,
                    checked = settings.liquidGlassEnabled,
                    onCheckedChange = { enabled ->
                        vm.updateSettings { it.copy(liquidGlassEnabled = enabled) }
                    },
                    rowClickable = true,
                    showTopSeparator = false,
                )
                GlasmioSwitchPreference(
                    title = { GlasmioListRowText(strings.reduceTransparency) },
                    description = strings.reduceTransparencyDesc,
                    checked = settings.reduceTransparency,
                    onCheckedChange = { enabled ->
                        vm.updateSettings { it.copy(reduceTransparency = enabled) }
                    },
                    rowClickable = true,
                )
                GlasmioSwitchPreference(
                    title = { GlasmioListRowText(strings.adaptiveColor) },
                    description = strings.adaptiveColorDesc,
                    checked = settings.adaptiveColorScheme,
                    onCheckedChange = { enabled ->
                        vm.updateSettings { it.copy(adaptiveColorScheme = enabled) }
                    },
                    rowClickable = true,
                )
                SliderPreference(
                    title = strings.glassTransparency,
                    description = strings.glassTransparencyDesc,
                    value = settings.glassDiffusion,
                    valueRange = 0f..1f,
                    label = { "${(it * 100f).roundToInt()}%" },
                    onCommit = { value ->
                        vm.updateSettings { it.copy(glassDiffusion = value) }
                    },
                )
                SliderPreference(
                    title = strings.blurIntensity,
                    description = strings.blurIntensityDesc,
                    value = settings.blurIntensity,
                    valueRange = 0f..1f,
                    label = { "${(it * 100f).roundToInt()}%" },
                    onCommit = { value ->
                        vm.updateSettings { it.copy(blurIntensity = value) }
                    },
                )
                GlasmioSwitchPreference(
                    title = { GlasmioListRowText(strings.animationEffects) },
                    description = strings.animationEffectsDesc,
                    checked = settings.animationEffects,
                    onCheckedChange = { enabled ->
                        vm.updateSettings { it.copy(animationEffects = enabled) }
                    },
                    rowClickable = true,
                )
                GlasmioSwitchPreference(
                    title = { GlasmioListRowText(strings.reduceMotion) },
                    description = strings.reduceMotionDesc,
                    checked = settings.reduceMotion,
                    onCheckedChange = { enabled ->
                        vm.updateSettings { it.copy(reduceMotion = enabled) }
                    },
                    rowClickable = true,
                )
            }
        }
        Column {
            GlasmioPreferenceGroupTitle(strings.layout)
            GlasmioGroupedList {
                GlasmioSwitchPreference(
                    title = { GlasmioListRowText(strings.separateNavItem) },
                    description = strings.separateNavItemDesc,
                    checked = settings.separateNavItem,
                    onCheckedChange = { enabled ->
                        vm.updateSettings { it.copy(separateNavItem = enabled) }
                    },
                    rowClickable = true,
                    showTopSeparator = false,
                )
                GlasmioSwitchPreference(
                    title = { GlasmioListRowText(strings.alwaysExpandNav) },
                    description = strings.alwaysExpandNavDesc,
                    checked = settings.alwaysExpandNavigationBar,
                    onCheckedChange = { enabled ->
                        vm.updateSettings { it.copy(alwaysExpandNavigationBar = enabled) }
                    },
                    rowClickable = true,
                )
                GlasmioSwitchPreference(
                    title = { GlasmioListRowText(strings.rightToLeft) },
                    description = strings.rightToLeftDesc,
                    checked = rtl,
                    onCheckedChange = { enabled ->
                        vm.updateSettings {
                            it.copy(layoutOverride = if (enabled) LayoutOverride.Rtl else LayoutOverride.Ltr)
                        }
                    },
                    rowClickable = true,
                )
                GlasmioListPreference(
                    title = { GlasmioListRowText(strings.language) },
                    selectedValue = settings.language,
                    values = AppLanguage.entries,
                    valueText = { language ->
                        when (language) {
                            AppLanguage.System -> strings.languageSystem
                            AppLanguage.Arabic -> strings.languageArabic
                            AppLanguage.English -> strings.languageEnglish
                        }
                    },
                    onValueSelected = { language ->
                        vm.updateSettings { it.copy(language = language, layoutOverride = LayoutOverride.Auto) }
                    },
                )
            }
        }
    }
}

@Composable
private fun AudioSettingsPage(
    vm: MusicViewModel,
    settings: AppSettings,
    audioState: com.glasmio.music.playback.AudioEffectState,
    strings: AppStrings,
    onBack: () -> Unit,
    bottomPadding: Dp,
) {
    val presets = audioState.presets
    val presetValues = remember(presets) { listOf(-1) + presets.indices.toList() }
    val selectedPreset = settings.equalizerPreset.takeIf { it in presets.indices } ?: -1
    SettingsDetailPage(strings.sectionAudioTitle, onBack, bottomPadding) {
        Column {
            GlasmioPreferenceGroupTitle(strings.audio)
            GlasmioGroupedList {
                GlasmioSwitchPreference(
                    title = { GlasmioListRowText(strings.equalizer) },
                    description = when {
                        !audioState.attached -> strings.audioStartsOnPlayback
                        !audioState.equalizerSupported -> strings.audioUnavailable
                        else -> strings.equalizerDesc
                    },
                    checked = settings.equalizerEnabled,
                    onCheckedChange = { enabled ->
                        vm.updateSettings { it.copy(equalizerEnabled = enabled) }
                    },
                    rowClickable = true,
                    isEnabled = audioState.equalizerSupported,
                    showTopSeparator = false,
                )
                GlasmioListPreference(
                    title = { GlasmioListRowText(strings.preset) },
                    description = if (!audioState.attached) strings.audioStartsOnPlayback else null,
                    selectedValue = selectedPreset,
                    values = presetValues,
                    valueText = { index ->
                        if (index in presets.indices) presets[index] else strings.presetDefault
                    },
                    onValueSelected = { index ->
                        vm.updateSettings { it.copy(equalizerPreset = index) }
                    },
                    isEnabled = settings.equalizerEnabled && audioState.attached &&
                        audioState.equalizerSupported && presets.isNotEmpty(),
                )
                GlasmioSwitchPreference(
                    title = { GlasmioListRowText(strings.bassBoost) },
                    description = when {
                        !audioState.attached -> strings.audioStartsOnPlayback
                        !audioState.bassBoostSupported -> strings.audioUnavailable
                        else -> strings.bassBoostDesc
                    },
                    checked = settings.bassBoostEnabled,
                    onCheckedChange = { enabled ->
                        vm.updateSettings { it.copy(bassBoostEnabled = enabled) }
                    },
                    rowClickable = true,
                    isEnabled = audioState.bassBoostSupported,
                )
                SliderPreference(
                    title = strings.bassStrength,
                    description = strings.bassBoostDesc,
                    value = settings.bassBoostStrength,
                    valueRange = 0f..1f,
                    label = { "${(it * 100f).roundToInt()}%" },
                    enabled = settings.bassBoostEnabled && audioState.bassBoostSupported,
                    onCommit = { value ->
                        vm.updateSettings { it.copy(bassBoostStrength = value) }
                    },
                )
            }
        }
    }
}

@Composable
private fun PlaybackSettingsPage(
    vm: MusicViewModel,
    settings: AppSettings,
    sleepSubtitle: String,
    strings: AppStrings,
    sleepEnabled: Boolean,
    onOpenSleep: () -> Unit,
    onBack: () -> Unit,
    bottomPadding: Dp,
) {
    SettingsDetailPage(strings.sectionPlaybackTitle, onBack, bottomPadding) {
        Column {
            GlasmioPreferenceGroupTitle(strings.playback)
            GlasmioGroupedList {
                GlasmioSwitchPreference(
                    title = { GlasmioListRowText(strings.autoplayOnOpen) },
                    description = strings.autoplayOnOpenDesc,
                    checked = settings.autoplayOnOpen,
                    onCheckedChange = { enabled ->
                        vm.updateSettings { it.copy(autoplayOnOpen = enabled) }
                    },
                    rowClickable = true,
                    showTopSeparator = false,
                )
                GlasmioSwitchPreference(
                    title = { GlasmioListRowText(strings.shuffleDefault) },
                    description = strings.shuffleDefaultDesc,
                    checked = settings.shuffleByDefault,
                    onCheckedChange = { enabled ->
                        vm.updateSettings { it.copy(shuffleByDefault = enabled) }
                    },
                    rowClickable = true,
                )
                GlasmioSwitchPreference(
                    title = { GlasmioListRowText(strings.repeatDefault) },
                    description = strings.repeatDefaultDesc,
                    checked = settings.repeatAllByDefault,
                    onCheckedChange = { enabled ->
                        vm.updateSettings { it.copy(repeatAllByDefault = enabled) }
                    },
                    rowClickable = true,
                )
                SliderPreference(
                    title = strings.playbackSpeed,
                    description = strings.playbackSpeedDesc,
                    value = settings.playbackSpeed,
                    valueRange = 0.5f..2f,
                    label = { "%.2fx".format(java.util.Locale.US, it) },
                    onPreview = { vm.previewSpeed(it) },
                    onCommit = { vm.commitSpeed(it) },
                    showTopSeparator = !sleepEnabled,
                )
                if (sleepEnabled) {
                    GlasmioListRow(
                        title = strings.sleepTimer,
                        subtitle = sleepSubtitle,
                        systemName = "moon.zzz.fill",
                        onClick = onOpenSleep,
                    )
                }
            }
        }
    }
}

@Composable
private fun LibrarySettingsPage(
    vm: MusicViewModel,
    settings: AppSettings,
    tracks: List<Track>,
    folders: List<FolderInfo>,
    scanState: ScanState,
    strings: AppStrings,
    onOpenFolders: () -> Unit,
    onBack: () -> Unit,
    bottomPadding: Dp,
) {
    SettingsDetailPage(strings.sectionLibraryTitle, onBack, bottomPadding) {
        Column {
            GlasmioPreferenceGroupTitle(strings.librarySection)
            GlasmioGroupedList {
                GlasmioListRow(
                    title = if (scanState.scanning) strings.scanning else strings.scanLibrary,
                    subtitle = when {
                        scanState.scanning -> strings.scanning
                        scanState.error != null -> scanState.error
                        scanState.lastCount != null -> strings.songs(scanState.lastCount)
                        else -> strings.scanLibraryDesc
                    },
                    systemName = "arrow.clockwise",
                    showTopSeparator = false,
                    enabled = !scanState.scanning,
                    onClick = { vm.scanLibrary() },
                )
                GlasmioListRow(
                    title = strings.musicFolders,
                    subtitle = strings.musicFoldersDesc,
                    detail = folders.size.toString(),
                    systemName = "folder",
                    onClick = onOpenFolders,
                )
                GlasmioListPreference(
                    title = { GlasmioListRowText(strings.minDuration) },
                    description = strings.minDurationDesc,
                    selectedValue = settings.minDurationSec,
                    values = listOf(0, 15, 30, 60),
                    valueText = { seconds ->
                        when (seconds) {
                            0 -> strings.durationAll
                            15 -> strings.duration15
                            30 -> strings.duration30
                            else -> strings.duration60
                        }
                    },
                    onValueSelected = { seconds -> vm.setMinDuration(seconds) },
                )
            }
        }
        Column {
            GlasmioPreferenceGroupTitle(strings.songDisplaySize)
            GlasmioGroupedList {
                GlasmioListPreference(
                    title = { GlasmioListRowText(strings.songDisplayStyle) },
                    description = strings.songDisplayStyleDesc,
                    selectedValue = settings.songStylePreference,
                    values = SongStylePreference.entries,
                    valueText = { style ->
                        when (style) {
                            SongStylePreference.Auto -> strings.styleAuto
                            SongStylePreference.CompactList -> strings.styleCompactList
                            SongStylePreference.CardList -> strings.styleCardList
                            SongStylePreference.Grid -> strings.styleGrid
                            SongStylePreference.LargeList -> strings.styleLargeList
                        }
                    },
                    onValueSelected = { style ->
                        vm.updateSettings { it.copy(songStylePreference = style) }
                    },
                    showTopSeparator = false,
                )
            }
        }
    }
}

@Composable
private fun WidgetsSettingsPage(strings: AppStrings, onBack: () -> Unit, bottomPadding: Dp) {
    SettingsDetailPage(strings.sectionWidgetsTitle, onBack, bottomPadding) {
        Column {
            GlasmioPreferenceGroupTitle(strings.sectionWidgetsTitle)
            GlasmioGroupedList {
                GlasmioListRow(
                    title = "Glasmio Small",
                    subtitle = strings.widgetSmallDescLong,
                    systemName = "square.stack.3d.up",
                    showTopSeparator = false,
                )
                GlasmioListRow(
                    title = "Glasmio Medium",
                    subtitle = strings.widgetMediumDescLong,
                    systemName = "square.stack.3d.up",
                )
                GlasmioListRow(
                    title = "Glasmio Large",
                    subtitle = strings.widgetLargeDescLong,
                    systemName = "square.stack.3d.up",
                )
            }
        }
        Column {
            GlasmioPreferenceGroupTitle(strings.widgetsHowTo)
            GlasmioGroupedList {
                GlasmioListRow(
                    title = strings.widgetsHowTo,
                    subtitle = strings.widgetsHowToSteps,
                    systemName = "plus.circle",
                    showTopSeparator = false,
                )
                GlasmioListRow(
                    title = strings.dynamicAlbumColors,
                    subtitle = strings.widgetsColorNote,
                    systemName = "paintpalette",
                )
            }
        }
    }
}

@Composable
private fun LockScreenSettingsPage(strings: AppStrings, onBack: () -> Unit, bottomPadding: Dp) {
    val context = LocalContext.current
    val notificationsGranted = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
    val openNotificationSettings = {
        val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
            .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }
        Unit
    }
    SettingsDetailPage(strings.sectionLockScreenTitle, onBack, bottomPadding) {
        Column {
            GlasmioPreferenceGroupTitle(strings.sectionLockScreenTitle)
            GlasmioGroupedList {
                GlasmioListRow(
                    title = strings.lockScreenControls,
                    subtitle = strings.lockScreenIntro,
                    systemName = "lock",
                    showTopSeparator = false,
                )
                GlasmioListRow(
                    title = strings.lockScreenFeature1,
                    systemName = "play.fill",
                )
                GlasmioListRow(
                    title = strings.lockScreenFeature2,
                    systemName = "paintpalette",
                )
            }
        }
        Column {
            GlasmioPreferenceGroupTitle(strings.lockScreenNotificationPermission)
            GlasmioGroupedList {
                GlasmioListRow(
                    title = strings.lockScreenNotificationPermission,
                    subtitle = if (notificationsGranted) strings.lockScreenPermissionGranted else strings.lockScreenPermissionDenied,
                    detail = if (notificationsGranted) strings.storageGranted else strings.storageDenied,
                    systemName = "bell",
                    showTopSeparator = false,
                    onClick = openNotificationSettings,
                )
                GlasmioListRow(
                    title = strings.lockScreenOpenSettings,
                    systemName = "gear",
                    onClick = openNotificationSettings,
                )
                GlasmioListRow(
                    title = "Android",
                    subtitle = strings.lockScreenNote,
                    systemName = "info.circle",
                )
            }
        }
    }
}

@Composable
private fun LyricsSettingsPage(strings: AppStrings, onBack: () -> Unit, bottomPadding: Dp) {
    SettingsDetailPage(strings.sectionLyricsTitle, onBack, bottomPadding) {
        Column {
            GlasmioPreferenceGroupTitle(strings.sectionLyricsTitle)
            GlasmioGroupedList {
                GlasmioListRow(
                    title = strings.lyrics,
                    subtitle = strings.lyricsSettingsIntro,
                    systemName = "text.badge.plus",
                    showTopSeparator = false,
                )
                GlasmioListRow(
                    title = strings.lyricsEmbedded,
                    subtitle = strings.syncedLyrics + " · " + strings.plainLyrics,
                    systemName = "music.note",
                )
                GlasmioListRow(
                    title = strings.lyricsSidecar,
                    systemName = "music.note",
                )
                GlasmioListRow(
                    title = strings.lyricsImportedSource,
                    subtitle = strings.lyricsSyncFeature,
                    systemName = "square.and.arrow.up",
                )
                GlasmioListRow(
                    title = strings.importLyrics,
                    subtitle = strings.lyricsImportHint,
                    systemName = "plus.circle",
                )
            }
        }
    }
}

@Composable
private fun StorageSettingsPage(
    tracks: List<Track>,
    cacheStats: Pair<Int, Long>,
    strings: AppStrings,
    onClearCache: () -> Unit,
    onBack: () -> Unit,
    bottomPadding: Dp,
) {
    val context = LocalContext.current
    val audioPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        Manifest.permission.READ_MEDIA_AUDIO
    } else {
        Manifest.permission.READ_EXTERNAL_STORAGE
    }
    val audioGranted = ContextCompat.checkSelfPermission(context, audioPermission) == PackageManager.PERMISSION_GRANTED
    val notificationsGranted = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
    val openAppSettings = {
        val intent = Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.parse("package:${context.packageName}"),
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }
        Unit
    }
    SettingsDetailPage(strings.sectionStorageTitle, onBack, bottomPadding) {
        Column {
            GlasmioPreferenceGroupTitle(strings.sectionStorageTitle)
            GlasmioGroupedList {
                GlasmioListRow(
                    title = strings.storageAudioPermission,
                    subtitle = strings.storageIntro,
                    detail = if (audioGranted) strings.storageGranted else strings.storageDenied,
                    systemName = "folder",
                    showTopSeparator = false,
                    onClick = openAppSettings,
                )
                GlasmioListRow(
                    title = strings.lockScreenNotificationPermission,
                    detail = if (notificationsGranted) strings.storageGranted else strings.storageDenied,
                    systemName = "bell",
                )
                GlasmioListRow(
                    title = strings.storageOpenSettings,
                    systemName = "gear",
                    onClick = openAppSettings,
                )
            }
        }
        Column {
            GlasmioPreferenceGroupTitle(strings.diagnostics)
            GlasmioGroupedList {
                GlasmioListRow(
                    title = strings.indexedTracks,
                    detail = tracks.size.toString(),
                    systemName = "music.note.list",
                    showTopSeparator = false,
                )
                GlasmioListRow(
                    title = strings.artworkCache,
                    detail = strings.cacheValue
                        .replace("%d", cacheStats.first.toString())
                        .replace("%.1f", "%.1f".format(java.util.Locale.US, cacheStats.second / (1024f * 1024f))),
                    systemName = "photo.on.rectangle",
                )
                GlasmioListRow(
                    title = strings.clearCache,
                    systemName = "trash",
                    enabled = cacheStats.first > 0,
                    onClick = onClearCache,
                )
                GlasmioListRow(
                    title = strings.glassRefraction,
                    subtitle = if (isRuntimeShaderSupported()) strings.supported else strings.blurFallback,
                    systemName = "sparkles",
                )
                GlasmioListRow(
                    title = strings.storageNoDataNote,
                    systemName = "lock",
                )
            }
        }
    }
}

@Composable
private fun AboutSettingsPage(strings: AppStrings, onBack: () -> Unit, bottomPadding: Dp) {
    val context = LocalContext.current
    val openUrl = { url: String ->
        runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
        Unit
    }
    SettingsDetailPage(strings.sectionAboutTitle, onBack, bottomPadding) {
        Column {
            GlasmioPreferenceGroupTitle(strings.appInfo)
            GlasmioGroupedList {
                GlasmioListRow(
                    title = strings.appName,
                    subtitle = strings.aboutDesc,
                    systemName = "info.circle",
                    showTopSeparator = false,
                )
                GlasmioListRow(
                    title = strings.version,
                    detail = BuildConfig.VERSION_NAME,
                    systemName = "number",
                )
                GlasmioListRow(
                    title = strings.uiLibrary,
                    detail = "Glasmio 0.1.7",
                    systemName = "square.stack.3d.up",
                )
            }
        }
        Column {
            GlasmioPreferenceGroupTitle(strings.aboutGithub)
            GlasmioGroupedList {
                GlasmioListRow(
                    title = strings.aboutGithub,
                    subtitle = strings.aboutGithubDesc,
                    systemName = "square.and.arrow.up",
                    showTopSeparator = false,
                    onClick = { openUrl(GitHubSource.REPO_URL) },
                )
                GlasmioListRow(
                    title = strings.aboutLanding,
                    subtitle = strings.aboutLandingDesc,
                    systemName = "safari",
                    onClick = { openUrl(GitHubSource.PAGES_URL) },
                )
            }
        }
    }
}

@Composable
private fun SliderPreference(
    title: String,
    description: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    label: (Float) -> String,
    onCommit: (Float) -> Unit,
    enabled: Boolean = true,
    onPreview: ((Float) -> Unit)? = null,
    showTopSeparator: Boolean = true,
) {
    var draft by remember(value, enabled) { mutableFloatStateOf(value) }
    GlasmioListRow(
        title = title,
        subtitle = "$description · ${label(draft)}",
        enabled = enabled,
        showTopSeparator = showTopSeparator,
        adjustment = {
            GlasmioSlider(
                value = draft.coerceIn(valueRange.start, valueRange.endInclusive),
                onValueChange = { next ->
                    draft = next
                    onPreview?.invoke(next)
                },
                onValueChangeFinished = { onCommit(draft) },
                valueRange = valueRange,
                enabled = enabled,
                modifier = Modifier.fillMaxWidth(),
            )
        },
    )
}
