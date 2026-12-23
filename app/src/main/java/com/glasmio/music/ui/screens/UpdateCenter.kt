package com.glasmio.music.ui.screens

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.glasmio.music.BuildConfig
import com.glasmio.music.MusicViewModel
import com.glasmio.music.data.AppSettings
import com.glasmio.music.data.UpdateChannel
import com.glasmio.music.ui.LocalStrings
import com.glasmio.music.update.DownloadError
import io.github.neoruaa.glasmio.core.GlasmioTheme
import io.github.neoruaa.glasmio.core.IosTypography
import io.github.neoruaa.glasmio.glass.GlassEmphasis
import io.github.neoruaa.glasmio.preference.GlasmioPreferenceEntry
import io.github.neoruaa.glasmio.preference.GlasmioPreferenceGroupTitle
import io.github.neoruaa.glasmio.ui.GlasmioButton
import io.github.neoruaa.glasmio.ui.GlasmioButtonSize
import io.github.neoruaa.glasmio.ui.GlasmioGroupedList
import io.github.neoruaa.glasmio.ui.GlasmioListRow
import io.github.neoruaa.glasmio.ui.GlasmioListRowText
import io.github.neoruaa.glasmio.ui.GlasmioSegmentedControl
import io.github.neoruaa.glasmio.ui.GlasmioSlider
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/** Content of the Update Center settings page. Downloaded APKs are installed only by user action. */
@Composable
fun UpdateCenterContent(
    vm: MusicViewModel,
    settings: AppSettings,
) {
    val strings = LocalStrings.current
    val colors = GlasmioTheme.colors
    val context = LocalContext.current
    val state by vm.updateState.collectAsStateWithLifecycle()
    val download = state.download

    Column {
        GlasmioPreferenceGroupTitle(strings.updateChannelTitle)
        GlasmioGroupedList {
            GlasmioPreferenceEntry(
                title = { GlasmioListRowText(strings.updateChannelTitle) },
                description = if (settings.updateChannel == UpdateChannel.Beta) {
                    strings.updateBetaDesc
                } else {
                    strings.updateStableDesc
                },
                content = {
                    GlasmioSegmentedControl(
                        items = listOf(
                            UpdateChannel.Stable to strings.updateChannelStable,
                            UpdateChannel.Beta to strings.updateChannelBeta,
                        ),
                        selected = settings.updateChannel,
                        onSelected = { channel -> vm.setUpdateChannel(channel) },
                        modifier = Modifier.fillMaxWidth(),
                        height = 36.dp,
                    )
                },
                showTopSeparator = false,
            )
            GlasmioListRow(
                title = strings.version,
                detail = BuildConfig.VERSION_NAME,
                systemName = "info.circle",
            )
            GlasmioListRow(
                title = strings.updateLastCheck,
                subtitle = state.lastCheckedAt?.let { formatTimestamp(context, it) } ?: strings.updateNeverChecked,
                systemName = "arrow.clockwise",
            )
            GlasmioListRow(
                title = if (state.checking) strings.updateChecking else strings.updateCheckNow,
                systemName = "arrow.down.circle",
                enabled = !state.checking,
                onClick = { vm.checkForUpdates() },
                showTopSeparator = false,
            )
        }
    }

    Text(
        text = strings.updateChannelHint,
        style = IosTypography.caption,
        color = colors.secondaryContent,
        modifier = Modifier.padding(horizontal = 8.dp),
    )

    when {
        state.error -> MessageText(strings.updateCheckFailed, error = true)
        state.checked && !state.checking && !state.updateAvailable -> {
            val message = when {
                state.noRelease -> strings.updateNoRelease
                state.upToDate -> strings.updateUpToDate
                else -> null
            }
            if (message != null) MessageText(message, error = false)
        }
    }

    val release = state.release
    if (state.updateAvailable && release != null) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            GlasmioPreferenceGroupTitle(strings.updateAvailableTitle)
            GlasmioGroupedList {
                GlasmioListRow(
                    title = if (release.prerelease) strings.updateBetaNote else strings.updateStableNote,
                    detail = "v${release.version}",
                    systemName = "arrow.down.circle",
                    showTopSeparator = false,
                )
                GlasmioListRow(
                    title = strings.updateSize,
                    detail = formatBytes(release.apk?.size ?: 0L),
                    systemName = "info.circle",
                )
                GlasmioListRow(
                    title = strings.updatePublished,
                    detail = formatIsoDate(release.publishedAt),
                    systemName = "clock",
                )
                GlasmioListRow(
                    title = strings.updateChangelog,
                    subtitle = release.notes.ifBlank { strings.updateNotesEmpty },
                    systemName = "info.circle",
                )
            }

            when {
                download.downloading -> Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "${strings.updateDownloading} ${(download.progress * 100f).toInt()}%",
                        style = IosTypography.subheadline,
                        color = colors.content,
                        modifier = Modifier.padding(horizontal = 8.dp),
                    )
                    GlasmioSlider(
                        value = download.progress.coerceIn(0f, 1f),
                        onValueChange = {},
                        enabled = false,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Text(
                        text = "${formatBytes(download.downloadedBytes)} / ${formatBytes(download.totalBytes)}",
                        style = IosTypography.caption,
                        color = colors.secondaryContent,
                        modifier = Modifier.padding(horizontal = 8.dp),
                    )
                }
                download.verified && download.filePath != null -> Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    MessageText(strings.updateDownloaded, error = false)
                    GlasmioButton(
                        onClick = {
                            val launched = vm.installUpdate(context)
                            if (!launched) {
                                Toast.makeText(context, strings.updateAllowInstall, Toast.LENGTH_LONG).show()
                            }
                        },
                        size = GlasmioButtonSize.Large,
                        emphasis = GlassEmphasis.Prominent,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(strings.updateInstall)
                    }
                }
                else -> Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    download.error?.let { error ->
                        MessageText(downloadErrorText(error, strings), error = true)
                    }
                    GlasmioButton(
                        onClick = { vm.downloadUpdate() },
                        size = GlasmioButtonSize.Large,
                        emphasis = GlassEmphasis.Prominent,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(strings.updateDownload)
                    }
                }
            }
        }
    }
}

@Composable
private fun MessageText(text: String, error: Boolean) {
    val colors = GlasmioTheme.colors
    Text(
        text = text,
        style = IosTypography.subheadline,
        color = if (error) Color(0xFFFF453A) else colors.secondaryContent,
        modifier = Modifier.padding(horizontal = 8.dp),
    )
}

private fun downloadErrorText(error: DownloadError, strings: com.glasmio.music.ui.AppStrings): String = when (error) {
    DownloadError.Network, DownloadError.Io -> strings.updateDownloadFailed
    DownloadError.Incomplete -> strings.updateDownloadIncomplete
    DownloadError.VersionNotNewer -> strings.updateErrVersion
    DownloadError.PackageMismatch -> strings.updateErrPackage
    DownloadError.InvalidPackage, DownloadError.SignatureMismatch, DownloadError.SignatureUnreadable -> strings.updateVerifyFailed
}

private fun formatBytes(bytes: Long): String = when {
    bytes <= 0L -> "—"
    bytes >= 1024L * 1024L -> "%.1f MB".format(Locale.US, bytes / (1024f * 1024f))
    else -> "%d KB".format(Locale.US, (bytes / 1024L).coerceAtLeast(1L))
}

private fun formatTimestamp(context: android.content.Context, millis: Long): String =
    runCatching {
        android.text.format.DateFormat.getMediumDateFormat(context).format(Date(millis)) + " " +
            android.text.format.DateFormat.getTimeFormat(context).format(Date(millis))
    }.getOrDefault(Date(millis).toString())

private fun formatIsoDate(iso: String?): String {
    if (iso.isNullOrBlank()) return "—"
    return runCatching {
        val parser = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        val date = parser.parse(iso.substringBefore('.').removeSuffix("Z")) ?: return@runCatching iso
        java.text.DateFormat.getDateInstance(java.text.DateFormat.MEDIUM).format(date)
    }.getOrDefault(iso)
}
