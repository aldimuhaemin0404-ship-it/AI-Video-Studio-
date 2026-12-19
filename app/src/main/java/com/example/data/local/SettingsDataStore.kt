package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AspectRatioOption
import com.example.model.StudioSettings
import com.example.model.VideoFps
import com.example.model.VideoQuality
import com.example.model.VideoResolution
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.studioPrefs by preferencesDataStore(name = "studio_settings_v3")

class SettingsDataStore(private val context: Context) {
    private object Keys {
        val STUDIO_NAME = stringPreferencesKey("studio_name")
        val RESOLUTION = stringPreferencesKey("default_resolution")
        val ASPECT_RATIO = stringPreferencesKey("default_aspect_ratio")
        val DURATION_SEC = intPreferencesKey("default_duration_sec")
        val QUALITY = stringPreferencesKey("default_quality")
        val FPS = intPreferencesKey("default_fps")
        val AUTO_SUBTITLES = booleanPreferencesKey("auto_subtitles")
    }

    val settingsFlow: Flow<StudioSettings> = context.studioPrefs.data.map { prefs ->
        val resName = prefs[Keys.RESOLUTION] ?: VideoResolution.FHD_1080P.name
        val aspectName = prefs[Keys.ASPECT_RATIO] ?: AspectRatioOption.PORTRAIT_9_16.name
        val qualityName = prefs[Keys.QUALITY] ?: VideoQuality.HIGH.name
        val fpsValue = prefs[Keys.FPS] ?: VideoFps.FPS_30.fps

        StudioSettings(
            studioName = (prefs[Keys.STUDIO_NAME] ?: "AI VIDEO STUDIO V4").ifBlank { "AI VIDEO STUDIO V4" },
            defaultResolution = VideoResolution.entries.firstOrNull { it.name == resName }
                ?: VideoResolution.FHD_1080P,
            defaultAspectRatio = AspectRatioOption.entries.firstOrNull { it.name == aspectName }
                ?: AspectRatioOption.PORTRAIT_9_16,
            defaultDurationSec = (prefs[Keys.DURATION_SEC] ?: 30).coerceIn(15, 300),
            defaultQuality = VideoQuality.entries.firstOrNull { it.name == qualityName }
                ?: VideoQuality.HIGH,
            defaultFps = VideoFps.entries.firstOrNull { it.fps == fpsValue }
                ?: VideoFps.FPS_30,
            autoSubtitles = prefs[Keys.AUTO_SUBTITLES] ?: true
        )
    }

    suspend fun updateSettings(settings: StudioSettings) {
        context.studioPrefs.edit { prefs ->
            prefs[Keys.STUDIO_NAME] = settings.studioName.trim().ifBlank { "AI VIDEO STUDIO V4" }
            prefs[Keys.RESOLUTION] = settings.defaultResolution.name
            prefs[Keys.ASPECT_RATIO] = settings.defaultAspectRatio.name
            prefs[Keys.DURATION_SEC] = settings.defaultDurationSec.coerceIn(15, 300)
            prefs[Keys.QUALITY] = settings.defaultQuality.name
            prefs[Keys.FPS] = settings.defaultFps.fps
            prefs[Keys.AUTO_SUBTITLES] = settings.autoSubtitles
        }
    }
}
