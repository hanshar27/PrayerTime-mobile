package com.hanshar.prayertime

import android.content.Context
import android.content.res.Configuration
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first
import java.util.Locale

private val Context.settingsDataStore by preferencesDataStore(name = "settings")

fun Context.withAppLocale(language: String): Context {
    val locale = Locale.forLanguageTag(if (language == "id") "id" else "en")
    val configuration = Configuration(resources.configuration).apply {
        setLocale(locale)
        setLayoutDirection(locale)
    }
    return createConfigurationContext(configuration)
}

data class AppSettings(
    val cityId: String = "1219",
    val city: String = "Bandung",
    val province: String = "Jawa Barat",
    val timezone: String = "Asia/Jakarta",
    val notificationsEnabled: Boolean = true,
    val audioEnabled: Boolean = true,
    val muted: Boolean = false,
    val volume: Int = 70,
    val audioTreeUri: String? = null,
    val syncIntervalHours: Int = 6,
    val language: String = "en",
    val theme: String = "dark",
    val enabledPrayers: Set<String> = PrayerRules.allPrayerTimes.toSet(),
    /** Penyesuaian tanggal Hijriah dalam hari: -1, 0, atau +1. */
    val hijriAdjustDays: Int = 0,
)

class SettingsStore(private val context: Context) {
    private object Keys {
        val cityId = stringPreferencesKey("city_id")
        val city = stringPreferencesKey("city")
        val province = stringPreferencesKey("province")
        val timezone = stringPreferencesKey("timezone")
        val notifications = booleanPreferencesKey("notifications_enabled")
        val audio = booleanPreferencesKey("audio_enabled")
        val mute = booleanPreferencesKey("audio_muted")
        val volume = intPreferencesKey("audio_volume")
        val audioTree = stringPreferencesKey("audio_tree_uri")
        val syncHours = intPreferencesKey("sync_interval_hours")
        val language = stringPreferencesKey("language")
        val theme = stringPreferencesKey("theme")
        val hijriAdjust = intPreferencesKey("hijri_adjust_days")
        fun prayer(name: String) = booleanPreferencesKey("notification_prayer_$name")
    }

    suspend fun read(): AppSettings {
        val values = context.settingsDataStore.data.first()
        return readFrom(values)
    }

    suspend fun update(transform: (AppSettings) -> AppSettings): AppSettings {
        var result = AppSettings()
        context.settingsDataStore.edit { preferences ->
            val current = readFrom(preferences)
            result = transform(current)
            preferences[Keys.cityId] = result.cityId
            preferences[Keys.city] = result.city
            preferences[Keys.province] = result.province
            preferences[Keys.timezone] = result.timezone
            preferences[Keys.notifications] = result.notificationsEnabled
            preferences[Keys.audio] = result.audioEnabled
            preferences[Keys.mute] = result.muted
            preferences[Keys.volume] = result.volume.coerceIn(0, 100)
            preferences[Keys.syncHours] = result.syncIntervalHours
            preferences[Keys.language] = normalizeLanguage(result.language)
            preferences[Keys.theme] = if (result.theme == "light") "light" else "dark"
            preferences[Keys.hijriAdjust] = result.hijriAdjustDays.coerceIn(-1, 1)
            result.audioTreeUri?.let { preferences[Keys.audioTree] = it } ?: preferences.remove(Keys.audioTree)
            PrayerRules.allPrayerTimes.forEach { name ->
                preferences[Keys.prayer(name)] = name in result.enabledPrayers
            }
        }
        return result
    }

    private fun readFrom(values: Preferences) = AppSettings(
        cityId = values[Keys.cityId] ?: "1219",
        city = values[Keys.city] ?: "Bandung",
        province = values[Keys.province] ?: "Jawa Barat",
        timezone = values[Keys.timezone] ?: "Asia/Jakarta",
        notificationsEnabled = values[Keys.notifications] ?: true,
        audioEnabled = values[Keys.audio] ?: true,
        muted = values[Keys.mute] ?: false,
        volume = (values[Keys.volume] ?: 70).coerceIn(0, 100),
        audioTreeUri = values[Keys.audioTree],
        syncIntervalHours = values[Keys.syncHours] ?: 6,
        language = normalizeLanguage(values[Keys.language]),
        theme = values[Keys.theme] ?: "dark",
        enabledPrayers = PrayerRules.allPrayerTimes.filter { values[Keys.prayer(it)] ?: true }.toSet(),
        hijriAdjustDays = (values[Keys.hijriAdjust] ?: 0).coerceIn(-1, 1),
    )

    private fun normalizeLanguage(value: String?): String =
        if (value == "id" || value == "Indonesian") "id" else "en"
}