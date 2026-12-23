package com.glasmio.music.playback

import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import com.glasmio.music.data.AppSettings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class AudioEffectState(
    val attached: Boolean = false,
    val equalizerSupported: Boolean = true,
    val bassBoostSupported: Boolean = true,
    val presets: List<String> = emptyList(),
)

/** Binds Android Equalizer and BassBoost effects to the ExoPlayer audio session. */
class AudioEffectsController {

    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null
    private var sessionId: Int = 0

    private val _state = MutableStateFlow(AudioEffectState())
    val state: StateFlow<AudioEffectState> = _state.asStateFlow()

    fun attach(newSessionId: Int, settings: AppSettings) {
        if (newSessionId == sessionId && _state.value.attached) {
            apply(settings)
            return
        }
        release()
        sessionId = newSessionId
        if (newSessionId == 0) return

        var eqSupported = false
        var bassSupported = false
        var presets = emptyList<String>()
        equalizer = try {
            Equalizer(0, newSessionId).also { eq ->
                eqSupported = true
                presets = runCatching {
                    (0 until eq.numberOfPresets.toInt()).map { index ->
                        eq.getPresetName(index.toShort()).orEmpty().ifBlank { "Preset ${index + 1}" }
                    }
                }.getOrDefault(emptyList())
            }
        } catch (_: Exception) {
            null
        }
        bassBoost = try {
            BassBoost(0, newSessionId).also { bassSupported = true }
        } catch (_: Exception) {
            null
        }
        _state.value = AudioEffectState(
            attached = true,
            equalizerSupported = eqSupported,
            bassBoostSupported = bassSupported,
            presets = presets,
        )
        apply(settings)
    }

    fun apply(settings: AppSettings) {
        equalizer?.let { eq ->
            runCatching {
                if (settings.equalizerEnabled) {
                    val preset = settings.equalizerPreset
                    val count = eq.numberOfPresets.toInt()
                    if (preset in 0 until count) eq.usePreset(preset.toShort())
                }
                eq.enabled = settings.equalizerEnabled
            }
        }
        bassBoost?.let { bass ->
            runCatching {
                bass.setStrength((settings.bassBoostStrength.coerceIn(0f, 1f) * 1000f).toInt().toShort())
                bass.enabled = settings.bassBoostEnabled && settings.bassBoostStrength > 0f
            }
        }
    }

    fun release() {
        runCatching { equalizer?.release() }
        runCatching { bassBoost?.release() }
        equalizer = null
        bassBoost = null
        sessionId = 0
        _state.value = AudioEffectState()
    }
}
