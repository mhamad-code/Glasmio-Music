package com.glasmio.music.config

import android.content.Context
import com.glasmio.music.BuildConfig
import com.glasmio.music.data.GlassThemePreset
import com.glasmio.music.design.DesignConfig
import com.glasmio.music.design.DesignConfigParser
import com.glasmio.music.design.DesignPresets
import com.glasmio.music.design.SongDisplayConfig
import com.glasmio.music.update.GitHubSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.TimeUnit

data class RemoteSection(val id: String, val visible: Boolean, val order: Int)

/**
 * Remote configuration: UI-only data. It can reorder/hide existing settings
 * sections, toggle built-in features, override a small set of texts, pick the
 * default theme, and drive the design system (tokens, component variants,
 * layout, motion) and song list appearance. It never loads code, scripts or
 * creates new screens/components; JSON can only choose what already exists in
 * [com.glasmio.music.design.DesignRegistry].
 */
data class RemoteConfig(
    val configVersion: Int = 0,
    val updatedAt: String? = null,
    val minAppVersionCode: Int = 0,
    val sections: List<RemoteSection>? = null,
    val features: Map<String, Boolean> = emptyMap(),
    val texts: Map<String, String> = emptyMap(),
    val defaultTheme: GlassThemePreset? = null,
    val design: DesignConfig = DesignPresets.liquidGlass(),
    val songDisplay: SongDisplayConfig = SongDisplayConfig(),
) {
    fun featureEnabled(name: String, fallback: Boolean = true): Boolean = features[name] ?: fallback

    /** Applies remote order and visibility to the built-in settings sections. */
    fun orderedSectionIds(defaultOrder: List<String>): List<String> {
        val configs = sections ?: return defaultOrder
        val byId = configs.associateBy { it.id }
        val ordered = configs.sortedBy { it.order }.map { it.id }.filter { it in defaultOrder }
        val rest = defaultOrder.filter { it !in ordered }
        return (ordered + rest).filter { byId[it]?.visible ?: true }
    }

    companion object {
        val SECTION_IDS = listOf(
            "appearance", "app_icon", "updates", "audio", "playback", "library",
            "widgets", "lockscreen", "lyrics", "storage", "about",
        )

        /** Returns null for any invalid, incompatible or downgraded config. */
        fun parse(raw: String, currentVersion: Int, appVersionCode: Int): RemoteConfig? {
            return try {
                val root = JSONObject(raw)
                val version = root.getInt("configVersion")
                if (version <= 0 || version < currentVersion) return null
                val minApp = root.optInt("minAppVersionCode", 0)
                if (minApp > appVersionCode) return null

                var sections: List<RemoteSection>? = null
                if (root.has("sections") && !root.isNull("sections")) {
                    val arr = root.getJSONArray("sections")
                    val list = ArrayList<RemoteSection>()
                    val seen = HashSet<String>()
                    for (i in 0 until arr.length()) {
                        val o = arr.getJSONObject(i)
                        val id = o.getString("id")
                        if (id !in SECTION_IDS || !seen.add(id)) return null
                        val visible = o.getBoolean("visible")
                        val order = o.getInt("order")
                        list += RemoteSection(id, visible, order)
                    }
                    sections = list
                }

                val features = HashMap<String, Boolean>()
                if (root.has("features") && !root.isNull("features")) {
                    val f = root.getJSONObject("features")
                    val keys = f.keys()
                    while (keys.hasNext()) {
                        val key = keys.next()
                        features[key] = f.getBoolean(key)
                    }
                }

                val texts = HashMap<String, String>()
                if (root.has("texts") && !root.isNull("texts")) {
                    val t = root.getJSONObject("texts")
                    val keys = t.keys()
                    while (keys.hasNext()) {
                        val key = keys.next()
                        val value = t.getString(key)
                        if (value.length > 400) return null
                        texts[key] = value
                    }
                }

                val themeName = root.optString("defaultTheme", "").trim()
                val theme = if (themeName.isEmpty()) null else {
                    GlassThemePreset.entries.firstOrNull { it.name.equals(themeName, ignoreCase = true) }
                        ?: return null
                }

                // Design tokens are sanitized field by field: invalid values
                // fall back to the selected preset / local defaults.
                val design = DesignConfigParser.parse(root)
                val songDisplay = DesignConfigParser.parseSongDisplay(root)

                RemoteConfig(
                    configVersion = version,
                    updatedAt = root.optString("updatedAt", "").takeIf { it.isNotBlank() },
                    minAppVersionCode = minApp,
                    sections = sections,
                    features = features,
                    texts = texts,
                    defaultTheme = theme,
                    design = design,
                    songDisplay = songDisplay,
                )
            } catch (t: Throwable) {
                null
            }
        }
    }
}

/**
 * Fetches config/remote-config.json from GitHub and keeps the last good copy
 * locally. Invalid, incompatible or downgraded files are ignored, and any apply
 * failure rolls back to the previous good config.
 */
class RemoteConfigManager(private val context: Context) {

    private val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    private val _state = MutableStateFlow(loadStored())
    val state: StateFlow<RemoteConfig> = _state.asStateFlow()

    val lastFetchedAt: Long get() = prefs.getLong(KEY_FETCHED_AT, 0L)

    private fun loadStored(): RemoteConfig {
        val raw = prefs.getString(KEY_JSON, null) ?: return RemoteConfig()
        val storedVersion = prefs.getInt(KEY_VERSION, 0)
        return RemoteConfig.parse(raw, storedVersion, BuildConfig.VERSION_CODE) ?: RemoteConfig()
    }

    suspend fun refreshIfStale(maxAgeMs: Long = STALE_MS) {
        if (System.currentTimeMillis() - lastFetchedAt < maxAgeMs) return
        refresh()
    }

    suspend fun refresh() = withContext(Dispatchers.IO) {
        val raw = runCatching { fetch() }.getOrNull() ?: return@withContext
        val previous = _state.value
        val parsed = RemoteConfig.parse(raw, previous.configVersion, BuildConfig.VERSION_CODE)
            ?: return@withContext
        try {
            _state.value = parsed
            prefs.edit()
                .putString(KEY_JSON, raw)
                .putInt(KEY_VERSION, parsed.configVersion)
                .putLong(KEY_FETCHED_AT, System.currentTimeMillis())
                .apply()
        } catch (t: Throwable) {
            // Roll back to the last known good configuration.
            _state.value = previous
        }
    }

    private fun fetch(): String {
        val conn = (URL(GitHubSource.RAW_CONFIG_URL).openConnection() as HttpURLConnection).apply {
            connectTimeout = 15_000
            readTimeout = 20_000
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", "GlasmioMusic/${BuildConfig.VERSION_NAME}")
            setRequestProperty("Cache-Control", "no-cache")
        }
        try {
            val code = conn.responseCode
            if (code != HttpURLConnection.HTTP_OK) throw IOException("HTTP $code")
            val text = conn.inputStream.bufferedReader(Charsets.UTF_8).use { reader ->
                val builder = StringBuilder()
                val buffer = CharArray(4096)
                while (true) {
                    val read = reader.read(buffer)
                    if (read < 0) break
                    builder.append(buffer, 0, read)
                    if (builder.length > MAX_BYTES) throw IOException("Remote config too large")
                }
                builder.toString()
            }
            return text
        } finally {
            conn.disconnect()
        }
    }

    companion object {
        private const val PREFS = "remote_config"
        private const val KEY_JSON = "last_good_json"
        private const val KEY_VERSION = "config_version"
        private const val KEY_FETCHED_AT = "fetched_at"
        private const val MAX_BYTES = 64 * 1024
        private val STALE_MS = TimeUnit.HOURS.toMillis(6)
    }
}
