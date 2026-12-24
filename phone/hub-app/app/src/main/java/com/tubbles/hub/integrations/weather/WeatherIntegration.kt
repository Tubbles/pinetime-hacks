package com.tubbles.hub.integrations.weather

import android.content.Context
import com.tubbles.hub.integrations.Integration
import com.tubbles.hub.integrations.WatchCommand
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/** The current weather, from what Breezy Weather last broadcast. */
class WeatherIntegration(context: Context) : Integration {
    private val store = WeatherStore(context)
    private var outcome = "weather: not polled yet"

    override val id: Int = SOURCE_ID

    override val lastOutcome: String
        get() = outcome

    override suspend fun refresh(): WatchCommand? {
        val reading = store.read()
        val command = WeatherRules.command(reading, System.currentTimeMillis() / 1000)
        outcome = describe(reading, command)
        return command
    }

    /** E.g. "weather: -12 °C, snow, Stockholm, from 18:20", "weather: too old, from 14:20". */
    private fun describe(reading: WeatherReading?, command: WatchCommand?): String {
        if (reading == null) {
            return "weather: nothing received yet"
        }
        if (reading.temperatureKelvin == null || reading.timestampSeconds == null) {
            return "weather: received without a temperature or a time"
        }
        val receivedFrom = "from ${localTime(reading.timestampSeconds)}"
        if (command == null) {
            return "weather: too old, $receivedFrom"
        }
        return listOfNotNull(
            "weather: ${WeatherRules.degreesCelsius(reading.temperatureKelvin)} °C",
            WeatherRules.weatherType(reading.conditionCode).label,
            reading.location,
            receivedFrom,
        ).joinToString(", ")
    }

    private fun localTime(utcSeconds: Long): String =
        TIME_FORMAT.withZone(ZoneId.systemDefault()).format(Instant.ofEpochSecond(utcSeconds))

    companion object {
        /** The weather's slot on the watch (doc/DESIGN-hub.md, event frame table: 2 = weather). */
        const val SOURCE_ID = 2

        private val TIME_FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")
    }
}
