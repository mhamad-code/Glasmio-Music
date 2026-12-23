package com.glasmio.music.update

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.Signature
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.Settings
import androidx.core.content.FileProvider
import com.glasmio.music.BuildConfig
import com.glasmio.music.data.UpdateChannel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.util.concurrent.TimeUnit

data class ReleaseAsset(val name: String, val url: String, val size: Long)

data class ReleaseInfo(
    val tag: String,
    val version: String,
    val title: String,
    val notes: String,
    val prerelease: Boolean,
    val publishedAt: String,
    val apk: ReleaseAsset?,
)

enum class DownloadError {
    Network, Incomplete, InvalidPackage, PackageMismatch, VersionNotNewer,
    SignatureMismatch, SignatureUnreadable, Io,
}

data class DownloadUiState(
    val downloading: Boolean = false,
    val progress: Float = 0f,
    val downloadedBytes: Long = 0L,
    val totalBytes: Long = 0L,
    val filePath: String? = null,
    val verified: Boolean = false,
    val error: DownloadError? = null,
)

data class UpdateUiState(
    val channel: UpdateChannel = UpdateChannel.Stable,
    val checking: Boolean = false,
    val checked: Boolean = false,
    val lastCheckedAt: Long? = null,
    val release: ReleaseInfo? = null,
    val updateAvailable: Boolean = false,
    val upToDate: Boolean = false,
    val noRelease: Boolean = false,
    val error: Boolean = false,
    val download: DownloadUiState = DownloadUiState(),
)

/** Semantic version parser/comparator. A plain release is newer than a pre-release. */
data class SemVer(val major: Int, val minor: Int, val patch: Int, val pre: String?) : Comparable<SemVer> {
    override fun compareTo(other: SemVer): Int {
        compareValues(major, other.major).let { if (it != 0) return it }
        compareValues(minor, other.minor).let { if (it != 0) return it }
        compareValues(patch, other.patch).let { if (it != 0) return it }
        return when {
            pre == null && other.pre == null -> 0
            pre == null -> 1
            other.pre == null -> -1
            else -> comparePre(pre, other.pre)
        }
    }

    private fun comparePre(a: String, b: String): Int {
        val left = a.split('.')
        val right = b.split('.')
        for (i in 0 until maxOf(left.size, right.size)) {
            val l = left.getOrNull(i) ?: return -1
            val r = right.getOrNull(i) ?: return 1
            val ln = l.toIntOrNull()
            val rn = r.toIntOrNull()
            val cmp = when {
                ln != null && rn != null -> ln.compareTo(rn)
                ln != null -> -1
                rn != null -> 1
                else -> l.compareTo(r)
            }
            if (cmp != 0) return cmp
        }
        return 0
    }

    companion object {
        fun parse(raw: String): SemVer? {
            val text = raw.trim().removePrefix("v").removePrefix("V").substringBefore("+")
            if (text.isEmpty()) return null
            val main = text.substringBefore("-")
            val pre = text.substringAfter("-", "").ifBlank { null }
            val parts = main.split('.')
            if (parts.size < 2) return null
            val nums = parts.take(3).map { it.toIntOrNull() ?: return null }
            return SemVer(nums[0], nums[1], nums.getOrElse(2) { 0 }, pre)
        }
    }
}

/**
 * GitHub Releases based updater. Two channels (Stable / Beta) are separated by
 * GitHub pre-release flags and beta tags. Downloads are always manual, and the
 * APK is verified (size, package, version, signing certificate) before install.
 */
class UpdateManager(private val context: Context) {

    private val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private val _state = MutableStateFlow(
        UpdateUiState(
            lastCheckedAt = prefs.getLong(KEY_LAST_CHECK, 0L).takeIf { it > 0L },
        )
    )
    val state: StateFlow<UpdateUiState> = _state.asStateFlow()

    /** Background/open check. Skips GitHub when the same channel was checked within 24 hours. */
    suspend fun checkIfDue(channel: UpdateChannel) {
        val last = prefs.getLong(KEY_LAST_CHECK, 0L)
        val lastChannel = prefs.getString(KEY_LAST_CHANNEL, null)
        val fresh = lastChannel == channel.name &&
            System.currentTimeMillis() - last in 0 until CHECK_INTERVAL_MS
        if (fresh) {
            _state.value = _state.value.copy(lastCheckedAt = last)
            return
        }
        check(channel, manual = false)
    }

    /** Fetches releases for [channel]. Never throws. */
    suspend fun check(channel: UpdateChannel, manual: Boolean = false) {
        if (_state.value.checking) return
        val previous = _state.value
        val channelChanged = channel != previous.channel
        _state.value = previous.copy(
            channel = channel,
            checking = true,
            error = false,
            checked = false,
            upToDate = false,
            noRelease = false,
            updateAvailable = false,
            release = if (channelChanged) null else previous.release,
            download = if (channelChanged) DownloadUiState() else previous.download,
        )
        val result = withContext(Dispatchers.IO) { runCatching { fetchReleases() } }
        result.fold(
            onSuccess = { releases ->
                val candidates = releases
                    .filter { release -> release.apk != null && (if (channel == UpdateChannel.Beta) release.prerelease else !release.prerelease) }
                val candidate = candidates.maxWithOrNull(
                    compareBy<ReleaseInfo> { SemVer.parse(it.version) ?: SemVer(0, 0, 0, null) }
                )
                val now = System.currentTimeMillis()
                if (candidate == null) {
                    _state.value = _state.value.copy(
                        checking = false, checked = true, noRelease = true,
                        upToDate = false, updateAvailable = false, release = null, error = false,
                    )
                } else {
                    val newer = isNewer(candidate.version, BuildConfig.VERSION_NAME)
                    _state.value = _state.value.copy(
                        checking = false,
                        checked = true,
                        noRelease = false,
                        error = false,
                        release = candidate,
                        updateAvailable = newer,
                        upToDate = !newer,
                        lastCheckedAt = now,
                    )
                }
                prefs.edit()
                    .putLong(KEY_LAST_CHECK, now)
                    .putString(KEY_LAST_CHANNEL, channel.name)
                    .apply()
            },
            onFailure = {
                _state.value = _state.value.copy(
                    checking = false,
                    checked = true,
                    error = true,
                )
            },
        )
    }

    /** Starts a manual APK download for the release found by the last check. */
    suspend fun downloadCurrent() {
        val release = _state.value.release ?: return
        val asset = release.apk ?: return
        if (_state.value.download.downloading) return
        val declaredSize = asset.size
        _state.value = _state.value.copy(
            download = DownloadUiState(downloading = true, totalBytes = declaredSize),
        )
        withContext(Dispatchers.IO) {
            val base = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS) ?: context.filesDir
            val dir = File(base, "updates")
            if (!dir.exists() && !dir.mkdirs()) {
                _state.value = _state.value.copy(download = DownloadUiState(error = DownloadError.Io))
                return@withContext
            }
            val safeName = asset.name.replace(Regex("[^A-Za-z0-9._-]"), "_")
            val file = File(dir, safeName)
            try {
                if (!hasInternet()) {
                    _state.value = _state.value.copy(download = DownloadUiState(error = DownloadError.Network))
                    return@withContext
                }
                val conn = (URL(asset.url).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 15_000
                    readTimeout = 30_000
                    instanceFollowRedirects = true
                    setRequestProperty("User-Agent", "GlasmioMusic/${BuildConfig.VERSION_NAME}")
                }
                try {
                    val code = conn.responseCode
                    if (code !in 200..299) throw IOException("HTTP $code")
                    val expected = conn.contentLengthLong.takeIf { it > 0L } ?: declaredSize
                    conn.inputStream.use { input ->
                        file.outputStream().use { output ->
                            val buffer = ByteArray(64 * 1024)
                            var downloaded = 0L
                            var lastPercent = -1
                            while (true) {
                                val read = input.read(buffer)
                                if (read < 0) break
                                output.write(buffer, 0, read)
                                downloaded += read
                                val percent = if (expected > 0L) ((downloaded * 100L) / expected).toInt() else 0
                                if (percent != lastPercent) {
                                    lastPercent = percent
                                    val progress = if (expected > 0L) downloaded.toFloat() / expected else 0f
                                    _state.value = _state.value.copy(
                                        download = _state.value.download.copy(
                                            progress = progress.coerceIn(0f, 1f),
                                            downloadedBytes = downloaded,
                                            totalBytes = expected,
                                        ),
                                    )
                                }
                            }
                            output.flush()
                        }
                    }
                    if (expected > 0L && file.length() != expected) {
                        file.delete()
                        _state.value = _state.value.copy(download = DownloadUiState(error = DownloadError.Incomplete))
                        return@withContext
                    }
                    if (declaredSize > 0L && file.length() != declaredSize) {
                        file.delete()
                        _state.value = _state.value.copy(download = DownloadUiState(error = DownloadError.Incomplete))
                        return@withContext
                    }
                } finally {
                    conn.disconnect()
                }
                val verifyError = verifyApk(file, release.version)
                if (verifyError != null) {
                    file.delete()
                    _state.value = _state.value.copy(download = DownloadUiState(error = verifyError))
                    return@withContext
                }
                _state.value = _state.value.copy(
                    download = DownloadUiState(
                        downloading = false,
                        progress = 1f,
                        downloadedBytes = file.length(),
                        totalBytes = file.length(),
                        filePath = file.absolutePath,
                        verified = true,
                    ),
                )
            } catch (e: Exception) {
                runCatching { file.delete() }
                val error = if (!hasInternet()) DownloadError.Network else DownloadError.Io
                _state.value = _state.value.copy(download = DownloadUiState(error = error))
            }
        }
    }

    /**
     * Opens the Android package installer for the verified APK.
     * Returns false when the user must first allow installs from this app.
     */
    fun install(context: Context): Boolean {
        val download = _state.value.download
        val path = download.filePath ?: return false
        val file = File(path)
        if (!download.verified || !file.exists()) return false
        if (!context.packageManager.canRequestPackageInstalls()) {
            val intent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}"),
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            runCatching { context.startActivity(intent) }
            return false
        }
        return runCatching {
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val intent = Intent(Intent.ACTION_VIEW)
                .setDataAndType(uri, "application/vnd.android.package-archive")
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    private fun isNewer(candidate: String, current: String): Boolean {
        val next = SemVer.parse(candidate) ?: return false
        val installed = SemVer.parse(current) ?: return candidate.removePrefix("v") != current.removePrefix("v")
        return next > installed
    }

    private fun fetchReleases(): List<ReleaseInfo> {
        val body = httpGet(GitHubSource.RELEASES_API)
        val arr = JSONArray(body)
        val out = ArrayList<ReleaseInfo>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            if (o.optBoolean("draft", false)) continue
            val tag = o.optString("tag_name").trim()
            if (tag.isEmpty()) continue
            val version = tag.removePrefix("v").removePrefix("V")
            val prerelease = o.optBoolean("prerelease", false) || version.contains("beta", ignoreCase = true)
            val assets = o.optJSONArray("assets") ?: JSONArray()
            var apk: ReleaseAsset? = null
            for (j in 0 until assets.length()) {
                val a = assets.optJSONObject(j) ?: continue
                val name = a.optString("name")
                if (!name.endsWith(".apk", ignoreCase = true)) continue
                val candidate = ReleaseAsset(
                    name = name,
                    url = a.optString("browser_download_url"),
                    size = a.optLong("size", 0L),
                )
                if (apk == null || name.startsWith("GlasmioMusic", ignoreCase = true)) apk = candidate
            }
            out += ReleaseInfo(
                tag = tag,
                version = version,
                title = o.optString("name").ifBlank { tag },
                notes = o.optString("body"),
                prerelease = prerelease,
                publishedAt = o.optString("published_at"),
                apk = apk,
            )
        }
        return out
    }

    private fun httpGet(url: String): String {
        if (!hasInternet()) throw IOException("Offline")
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 15_000
            readTimeout = 20_000
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("User-Agent", "GlasmioMusic/${BuildConfig.VERSION_NAME}")
            setRequestProperty("X-GitHub-Api-Version", "2022-11-28")
        }
        try {
            val code = conn.responseCode
            if (code !in 200..299) throw IOException("HTTP $code")
            return conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }

    private fun hasInternet(): Boolean {
        val manager = context.getSystemService(ConnectivityManager::class.java) ?: return false
        val network = manager.activeNetwork ?: return false
        val caps = manager.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    /** Verifies package name, newer version code, matching version name and signing certificate. */
    private fun verifyApk(file: File, expectedVersion: String): DownloadError? {
        if (!file.exists() || file.length() <= 0L) return DownloadError.Incomplete
        val pm = context.packageManager
        val archive = pm.getPackageArchiveInfo(file.absolutePath, PackageManager.GET_SIGNING_CERTIFICATES)
            ?: return DownloadError.InvalidPackage
        if (archive.packageName != context.packageName) return DownloadError.PackageMismatch
        val archiveCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            archive.longVersionCode
        } else {
            @Suppress("DEPRECATION")
            archive.versionCode.toLong()
        }
        if (archiveCode <= BuildConfig.VERSION_CODE.toLong()) return DownloadError.VersionNotNewer
        val expectedName = expectedVersion.removePrefix("v").removePrefix("V").trim()
        if (!archive.versionName.isNullOrBlank() && archive.versionName != expectedName) {
            return DownloadError.VersionNotNewer
        }
        val archiveHashes = signerHashes(archive.signingInfo?.apkContentsSigners)
            .ifEmpty { signerHashes(archive.signingInfo?.signingCertificateHistory) }
        if (archiveHashes.isEmpty()) return DownloadError.SignatureUnreadable
        val installed = pm.getPackageInfo(context.packageName, PackageManager.GET_SIGNING_CERTIFICATES)
        val installedHashes = signerHashes(installed.signingInfo?.apkContentsSigners)
            .ifEmpty { signerHashes(installed.signingInfo?.signingCertificateHistory) }
        if (installedHashes.isEmpty()) return DownloadError.SignatureUnreadable
        return if (archiveHashes.any { it in installedHashes }) null else DownloadError.SignatureMismatch
    }

    private fun signerHashes(signatures: Array<Signature>?): Set<String> =
        signatures?.mapNotNull { signature ->
            runCatching {
                MessageDigest.getInstance("SHA-256")
                    .digest(signature.toByteArray())
                    .joinToString("") { "%02x".format(it) }
            }.getOrNull()
        }?.toSet().orEmpty()

    companion object {
        private const val PREFS = "update_center"
        private const val KEY_LAST_CHECK = "last_checked_at"
        private const val KEY_LAST_CHANNEL = "last_checked_channel"
        private val CHECK_INTERVAL_MS = TimeUnit.HOURS.toMillis(24)
    }
}
