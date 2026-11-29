package me.roskos.lcarsweather.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first

private val Context.dataStore by preferencesDataStore(name = "lcars_weather_prefs")

object WidgetStore {
    private val KEY_SITE_URL = stringPreferencesKey("site_url")
    private val KEY_REFRESH_MINUTES = intPreferencesKey("refresh_minutes")
    private val KEY_BACKDROP_OPACITY = intPreferencesKey("backdrop_opacity")
    private val KEY_SHOW_SECONDARY = booleanPreferencesKey("show_secondary")
    private val KEY_SHOW_FORECAST = booleanPreferencesKey("show_forecast")
    private val KEY_SHOW_ALERTS = booleanPreferencesKey("show_alerts")
    private val KEY_SNAPSHOT_JSON = stringPreferencesKey("snapshot_json")
    private val KEY_LAST_ERROR = stringPreferencesKey("last_error")

    suspend fun readConfig(context: Context): WidgetConfig {
        val prefs = context.dataStore.data.first()
        return WidgetConfig(
            siteUrl = prefs[KEY_SITE_URL] ?: "https://wx.roskos.me",
            refreshMinutes = (prefs[KEY_REFRESH_MINUTES] ?: 15).coerceIn(15, 180),
            backdropOpacity = (prefs[KEY_BACKDROP_OPACITY] ?: 0).coerceIn(0, 100),
            showSecondary = prefs[KEY_SHOW_SECONDARY] ?: true,
            showForecast = prefs[KEY_SHOW_FORECAST] ?: true,
            showAlerts = prefs[KEY_SHOW_ALERTS] ?: true
        )
    }

    suspend fun saveConfig(context: Context, config: WidgetConfig) {
        context.dataStore.edit { prefs ->
            prefs[KEY_SITE_URL] = WeatherFetcher.normalizeBaseUrl(config.siteUrl)
            prefs[KEY_REFRESH_MINUTES] = config.refreshMinutes.coerceIn(15, 180)
            prefs[KEY_BACKDROP_OPACITY] = config.backdropOpacity.coerceIn(0, 100)
            prefs[KEY_SHOW_SECONDARY] = config.showSecondary
            prefs[KEY_SHOW_FORECAST] = config.showForecast
            prefs[KEY_SHOW_ALERTS] = config.showAlerts
        }
    }

    suspend fun readSnapshot(context: Context): Pair<WeatherSnapshot?, String> {
        val prefs = context.dataStore.data.first()
        val snap = WeatherSnapshot.fromJsonString(prefs[KEY_SNAPSHOT_JSON].orEmpty())
        val err = prefs[KEY_LAST_ERROR].orEmpty()
        return snap to err
    }

    suspend fun saveSnapshot(context: Context, snapshot: WeatherSnapshot) {
        context.dataStore.edit { prefs ->
            prefs[KEY_SNAPSHOT_JSON] = snapshot.toJsonString()
            prefs[KEY_LAST_ERROR] = ""
        }
    }

    suspend fun saveError(context: Context, message: String) {
        context.dataStore.edit { prefs ->
            prefs[KEY_LAST_ERROR] = message
        }
    }
}
