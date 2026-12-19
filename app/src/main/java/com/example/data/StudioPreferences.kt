package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.engine.JarvisAiClient
import com.example.model.ExportResolution
import com.example.model.GridOverlayMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.studioDataStore: DataStore<Preferences> by preferencesDataStore(name = "kadr_prefs")

data class StudioSettings(
    val defaultResolution: ExportResolution = ExportResolution.FHD_1080,
    val defaultFps: Int = 30,
    val snapEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val autoSaveEnabled: Boolean = true,
    val defaultGrid: GridOverlayMode = GridOverlayMode.NONE,
    val useJarvisAi: Boolean = false,
    val jarvisModelId: String = "gpt-4o-mini"
)

class StudioPreferences(private val context: Context) {
    private object Keys {
        val RESOLUTION = stringPreferencesKey("default_resolution")
        val FPS = intPreferencesKey("default_fps")
        val SNAP = booleanPreferencesKey("snap_enabled")
        val HAPTICS = booleanPreferencesKey("haptics_enabled")
        val AUTO_SAVE = booleanPreferencesKey("auto_save_enabled")
        val GRID = stringPreferencesKey("default_grid")
        val USE_JARVIS_AI = booleanPreferencesKey("use_jarvis_ai")
        val JARVIS_MODEL_ID = stringPreferencesKey("jarvis_model_id")
    }

    val settings: Flow<StudioSettings> = context.studioDataStore.data.map { prefs ->
        StudioSettings(
            defaultResolution = runCatching {
                ExportResolution.valueOf(prefs[Keys.RESOLUTION] ?: ExportResolution.FHD_1080.name)
            }.getOrDefault(ExportResolution.FHD_1080),
            defaultFps = prefs[Keys.FPS] ?: 30,
            snapEnabled = prefs[Keys.SNAP] ?: true,
            hapticsEnabled = prefs[Keys.HAPTICS] ?: true,
            autoSaveEnabled = prefs[Keys.AUTO_SAVE] ?: true,
            defaultGrid = runCatching {
                GridOverlayMode.valueOf(prefs[Keys.GRID] ?: GridOverlayMode.NONE.name)
            }.getOrDefault(GridOverlayMode.NONE),
            useJarvisAi = prefs[Keys.USE_JARVIS_AI] ?: false,
            jarvisModelId = prefs[Keys.JARVIS_MODEL_ID]
                ?.takeIf { JarvisAiClient.isAllowedModel(it) }
                ?: JarvisAiClient.DEFAULT_MODEL
        )
    }

    suspend fun setDefaultResolution(res: ExportResolution) {
        context.studioDataStore.edit { it[Keys.RESOLUTION] = res.name }
    }

    suspend fun setDefaultFps(fps: Int) {
        context.studioDataStore.edit { it[Keys.FPS] = fps }
    }

    suspend fun setSnapEnabled(enabled: Boolean) {
        context.studioDataStore.edit { it[Keys.SNAP] = enabled }
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        context.studioDataStore.edit { it[Keys.HAPTICS] = enabled }
    }

    suspend fun setAutoSaveEnabled(enabled: Boolean) {
        context.studioDataStore.edit { it[Keys.AUTO_SAVE] = enabled }
    }

    suspend fun setDefaultGrid(mode: GridOverlayMode) {
        context.studioDataStore.edit { it[Keys.GRID] = mode.name }
    }

    suspend fun setUseJarvisAi(enabled: Boolean) {
        context.studioDataStore.edit { it[Keys.USE_JARVIS_AI] = enabled }
    }

    suspend fun setJarvisModelId(modelId: String) {
        val clean = modelId.trim().takeIf { JarvisAiClient.isAllowedModel(it) }
            ?: JarvisAiClient.DEFAULT_MODEL
        context.studioDataStore.edit { it[Keys.JARVIS_MODEL_ID] = clean }
    }
}
