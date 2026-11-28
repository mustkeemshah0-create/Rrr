package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ui.i18n.AppLanguage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.studioDataStore: DataStore<Preferences> by preferencesDataStore(name = "procut_settings")

enum class PreviewQuality(val label: String, val maxDim: Int) {
    AUTO("Auto (Smart)", 720),
    PROXY_480("Low / 480p Proxy", 480),
    BALANCED_720("Balanced 720p", 720),
    HIGH_1080("High 1080p", 1080)
}

data class StudioPreferences(
    val darkTheme: Boolean = true,
    val language: AppLanguage = AppLanguage.ENGLISH,
    val previewQuality: PreviewQuality = PreviewQuality.AUTO,
    val lowRamMode: Boolean = false,
    val hardwareAcceleration: Boolean = true,
    val autoSaveEnabled: Boolean = true,
    val lastActiveProjectId: String = ""
)

class SettingsStore(private val context: Context) {
    private object Keys {
        val DARK_THEME = booleanPreferencesKey("dark_theme")
        val LANGUAGE = stringPreferencesKey("language")
        val PREVIEW_QUALITY = stringPreferencesKey("preview_quality")
        val LOW_RAM_MODE = booleanPreferencesKey("low_ram_mode")
        val HARDWARE_ACCEL = booleanPreferencesKey("hardware_accel")
        val AUTO_SAVE = booleanPreferencesKey("auto_save")
        val LAST_PROJECT_ID = stringPreferencesKey("last_project_id")
    }

    val preferencesFlow: Flow<StudioPreferences> = context.studioDataStore.data.map { prefs ->
        StudioPreferences(
            darkTheme = prefs[Keys.DARK_THEME] ?: true,
            language = if (prefs[Keys.LANGUAGE] == AppLanguage.HINDI.code) AppLanguage.HINDI else AppLanguage.ENGLISH,
            previewQuality = PreviewQuality.entries.firstOrNull { it.name == prefs[Keys.PREVIEW_QUALITY] } ?: PreviewQuality.AUTO,
            lowRamMode = prefs[Keys.LOW_RAM_MODE] ?: false,
            hardwareAcceleration = prefs[Keys.HARDWARE_ACCEL] ?: true,
            autoSaveEnabled = prefs[Keys.AUTO_SAVE] ?: true,
            lastActiveProjectId = prefs[Keys.LAST_PROJECT_ID] ?: ""
        )
    }

    suspend fun setDarkTheme(enabled: Boolean) {
        context.studioDataStore.edit { it[Keys.DARK_THEME] = enabled }
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.studioDataStore.edit { it[Keys.LANGUAGE] = language.code }
    }

    suspend fun setPreviewQuality(quality: PreviewQuality) {
        context.studioDataStore.edit { it[Keys.PREVIEW_QUALITY] = quality.name }
    }

    suspend fun setLowRamMode(enabled: Boolean) {
        context.studioDataStore.edit { it[Keys.LOW_RAM_MODE] = enabled }
    }

    suspend fun setHardwareAcceleration(enabled: Boolean) {
        context.studioDataStore.edit { it[Keys.HARDWARE_ACCEL] = enabled }
    }

    suspend fun setAutoSave(enabled: Boolean) {
        context.studioDataStore.edit { it[Keys.AUTO_SAVE] = enabled }
    }

    suspend fun setLastActiveProjectId(id: String) {
        context.studioDataStore.edit { it[Keys.LAST_PROJECT_ID] = id }
    }
}
