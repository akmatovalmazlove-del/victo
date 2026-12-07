package com.stepflow.pedometer.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

enum class ThemeMode(val label: String) {
    SYSTEM("Система"),
    DARK("Темная"),
    LIGHT("Светлая");

    companion object {
        fun fromStored(value: String?): ThemeMode {
            return entries.firstOrNull { it.name == value } ?: DARK
        }
    }
}

enum class AccentPreset(
    val darkHex: Long,
    val darkSecondaryHex: Long,
    val lightHex: Long,
    val lightSecondaryHex: Long
) {
    CYAN(0xFF00D2FF, 0xFF00B4D8, 0xFF0284C7, 0xFF0EA5E9),
    BLUE(0xFF38BDF8, 0xFF2563EB, 0xFF2563EB, 0xFF3B82F6),
    EMERALD(0xFF34D399, 0xFF10B981, 0xFF059669, 0xFF10B981),
    VIOLET(0xFFA78BFA, 0xFF8B5CF6, 0xFF7C3AED, 0xFF8B5CF6),
    ORANGE(0xFFFB923C, 0xFFF97316, 0xFFEA580C, 0xFFF97316),
    ROSE(0xFFFB7185, 0xFFF43F5E, 0xFFE11D48, 0xFFF43F5E);

    companion object {
        fun fromStored(value: String?): AccentPreset {
            return entries.firstOrNull { it.name == value } ?: CYAN
        }
    }
}

data class UserPreferences(
    val themeMode: ThemeMode = ThemeMode.DARK,
    val accentPreset: AccentPreset = AccentPreset.CYAN,
    val dailyGoal: Int = 8000,
    val weightKg: Float = 72f,
    val heightCm: Int = 176,
    val strideMeters: Float = 0.73f,
    val userName: String = "Руслан",
    val notificationsEnabled: Boolean = true
)

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "stepflow_preferences")

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val ACCENT_PRESET = stringPreferencesKey("accent_preset")
        val DAILY_GOAL = intPreferencesKey("daily_goal")
        val WEIGHT_KG = floatPreferencesKey("weight_kg")
        val HEIGHT_CM = intPreferencesKey("height_cm")
        val STRIDE_METERS = floatPreferencesKey("stride_meters")
        val USER_NAME = stringPreferencesKey("user_name")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val CLEAN_START_DONE = booleanPreferencesKey("clean_start_v2_done")
        val LAST_ACTIVE_EPOCH_DAY = androidx.datastore.preferences.core.longPreferencesKey("last_active_bishkek_epoch_day")
    }

    val userPreferencesFlow: Flow<UserPreferences> = context.dataStore.data.map { prefs ->
        val rawName = prefs[Keys.USER_NAME]
        val resolvedName = when {
            rawName.isNullOrBlank() -> "Руслан"
            rawName == "Профиль" || rawName == "Алексей" -> "Руслан"
            else -> rawName
        }
        UserPreferences(
            themeMode = ThemeMode.fromStored(prefs[Keys.THEME_MODE]),
            accentPreset = AccentPreset.fromStored(prefs[Keys.ACCENT_PRESET]),
            dailyGoal = (prefs[Keys.DAILY_GOAL] ?: 8000).coerceIn(1000, 50000),
            weightKg = (prefs[Keys.WEIGHT_KG] ?: 72f).coerceIn(35f, 200f),
            heightCm = (prefs[Keys.HEIGHT_CM] ?: 176).coerceIn(120, 225),
            strideMeters = (prefs[Keys.STRIDE_METERS] ?: 0.73f).coerceIn(0.50f, 1.10f),
            userName = resolvedName,
            notificationsEnabled = prefs[Keys.NOTIFICATIONS_ENABLED] ?: true
        )
    }

    val isCleanStartDoneFlow: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[Keys.CLEAN_START_DONE] ?: false
    }

    val lastActiveEpochDayFlow: Flow<Long?> = context.dataStore.data.map { prefs ->
        prefs[Keys.LAST_ACTIVE_EPOCH_DAY]
    }

    suspend fun setLastActiveEpochDay(epochDay: Long) {
        context.dataStore.edit { prefs ->
            prefs[Keys.LAST_ACTIVE_EPOCH_DAY] = epochDay
        }
    }

    suspend fun markCleanStartDone() {
        context.dataStore.edit { prefs ->
            prefs[Keys.CLEAN_START_DONE] = true
        }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = mode.name
        }
    }

    suspend fun setAccentPreset(preset: AccentPreset) {
        context.dataStore.edit { prefs ->
            prefs[Keys.ACCENT_PRESET] = preset.name
        }
    }

    suspend fun setDailyGoal(goal: Int) {
        context.dataStore.edit { prefs ->
            prefs[Keys.DAILY_GOAL] = goal.coerceIn(1000, 50000)
        }
    }

    suspend fun updateBodyMetrics(
        weightKg: Float,
        heightCm: Int,
        strideMeters: Float
    ) {
        context.dataStore.edit { prefs ->
            prefs[Keys.WEIGHT_KG] = weightKg.coerceIn(35f, 200f)
            prefs[Keys.HEIGHT_CM] = heightCm.coerceIn(120, 225)
            prefs[Keys.STRIDE_METERS] = strideMeters.coerceIn(0.50f, 1.10f)
        }
    }

    suspend fun setUserName(name: String) {
        context.dataStore.edit { prefs ->
            prefs[Keys.USER_NAME] = name.trim().ifEmpty { "Руслан" }
        }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.NOTIFICATIONS_ENABLED] = enabled
        }
    }
}
