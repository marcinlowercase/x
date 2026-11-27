package marcinlowercase.x.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.Json
import marcinlowercase.x.model.GalaxyStateConfig
import marcinlowercase.x.model.LauncherThemeMode

val Context.launcherDataStore by preferencesDataStore(name = "launcher_preferences")

class LauncherPreferences(private val context: Context) {

    private val json = Json { ignoreUnknownKeys = true }

    companion object {
        val KEY_GALAXY_STATE_JSON = stringPreferencesKey("galaxy_state_json")
        val KEY_THEME_MODE = stringPreferencesKey("launcher_theme_mode")
        val KEY_HIGHLIGHT_COLOR = longPreferencesKey("launcher_highlight_color")
        val KEY_OUTSYNC_ENABLED = booleanPreferencesKey("launcher_outsync_enabled")
        val KEY_SHOW_LABELS = booleanPreferencesKey("launcher_show_labels")
        val KEY_MONOCHROME_ICONS = booleanPreferencesKey("launcher_monochrome_icons")
    }

    val galaxyState: Flow<GalaxyStateConfig> = context.launcherDataStore.data.map { prefs ->
        val raw = prefs[KEY_GALAXY_STATE_JSON]
        if (raw.isNullOrEmpty()) {
            GalaxyStateConfig()
        } else {
            runCatching { json.decodeFromString<GalaxyStateConfig>(raw) }
                .getOrElse { GalaxyStateConfig() }
        }
    }

    suspend fun saveGalaxyState(config: GalaxyStateConfig) {
        val encoded = json.encodeToString(config)
        context.launcherDataStore.edit { prefs ->
            prefs[KEY_GALAXY_STATE_JSON] = encoded
        }
    }

    val themeMode: Flow<LauncherThemeMode> = context.launcherDataStore.data.map { prefs ->
        val stored = prefs[KEY_THEME_MODE]
        LauncherThemeMode.entries.find { it.key == stored } ?: LauncherThemeMode.SYSTEM
    }

    suspend fun setThemeMode(mode: LauncherThemeMode) {
        context.launcherDataStore.edit { prefs ->
            prefs[KEY_THEME_MODE] = mode.key
        }
    }

    val highlightColorLong: Flow<Long> = context.launcherDataStore.data.map { prefs ->
        prefs[KEY_HIGHLIGHT_COLOR] ?: 0xFF001FFFL
    }

    suspend fun setHighlightColorLong(colorValue: Long) {
        context.launcherDataStore.edit { prefs ->
            prefs[KEY_HIGHLIGHT_COLOR] = colorValue
        }
    }

    val outsyncEnabled: Flow<Boolean> = context.launcherDataStore.data.map { prefs ->
        prefs[KEY_OUTSYNC_ENABLED] ?: true
    }

    suspend fun setOutsyncEnabled(enabled: Boolean) {
        context.launcherDataStore.edit { prefs ->
            prefs[KEY_OUTSYNC_ENABLED] = enabled
        }
    }

    val showLabels: Flow<Boolean> = context.launcherDataStore.data.map { prefs ->
        prefs[KEY_SHOW_LABELS] ?: false
    }

    suspend fun setShowLabels(show: Boolean) {
        context.launcherDataStore.edit { prefs ->
            prefs[KEY_SHOW_LABELS] = show
        }
    }

    val monochromeIcons: Flow<Boolean> = context.launcherDataStore.data.map { prefs ->
        prefs[KEY_MONOCHROME_ICONS] ?: true
    }

    suspend fun setMonochromeIcons(enabled: Boolean) {
        context.launcherDataStore.edit { prefs ->
            prefs[KEY_MONOCHROME_ICONS] = enabled
        }
    }
}