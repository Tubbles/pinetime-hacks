package com.tubbles.hub.integrations.weather

import android.content.Context
import androidx.core.content.edit

/** The last reading [WeatherReceiver] got, for the polls between two broadcasts. */
class WeatherStore(context: Context) {
    private val preferences =
        context.applicationContext.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)

    fun write(reading: WeatherReading) {
        preferences.edit {
            clear()
            putBoolean(KEY_IS_CURRENT_LOCATION, reading.isCurrentLocation)
            reading.location?.let { putString(KEY_LOCATION, it) }
            reading.timestampSeconds?.let { putLong(KEY_TIMESTAMP_SECONDS, it) }
            reading.temperatureKelvin?.let { putInt(KEY_TEMPERATURE_KELVIN, it) }
            reading.conditionCode?.let { putInt(KEY_CONDITION_CODE, it) }
            reading.sunriseSeconds?.let { putLong(KEY_SUNRISE_SECONDS, it) }
            reading.sunsetSeconds?.let { putLong(KEY_SUNSET_SECONDS, it) }
        }
    }

    /** null when nothing was ever written: the one value every reading has is missing. */
    fun read(): WeatherReading? {
        if (!preferences.contains(KEY_IS_CURRENT_LOCATION)) {
            return null
        }
        return WeatherReading(
            location = preferences.getString(KEY_LOCATION, null),
            isCurrentLocation = preferences.getBoolean(KEY_IS_CURRENT_LOCATION, false),
            timestampSeconds = optionalLong(KEY_TIMESTAMP_SECONDS),
            temperatureKelvin = optionalInt(KEY_TEMPERATURE_KELVIN),
            conditionCode = optionalInt(KEY_CONDITION_CODE),
            sunriseSeconds = optionalLong(KEY_SUNRISE_SECONDS),
            sunsetSeconds = optionalLong(KEY_SUNSET_SECONDS),
        )
    }

    private fun optionalLong(key: String): Long? =
        if (preferences.contains(key)) preferences.getLong(key, 0L) else null

    private fun optionalInt(key: String): Int? =
        if (preferences.contains(key)) preferences.getInt(key, 0) else null

    private companion object {
        const val PREFERENCES_NAME = "weather"
        const val KEY_LOCATION = "location"
        const val KEY_IS_CURRENT_LOCATION = "is_current_location"
        const val KEY_TIMESTAMP_SECONDS = "timestamp_seconds"
        const val KEY_TEMPERATURE_KELVIN = "temperature_kelvin"
        const val KEY_CONDITION_CODE = "condition_code"
        const val KEY_SUNRISE_SECONDS = "sunrise_seconds"
        const val KEY_SUNSET_SECONDS = "sunset_seconds"
    }
}
