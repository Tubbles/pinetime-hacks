package com.tubbles.hub.integrations.weather

import com.tubbles.hub.integrations.WatchCommand
import com.tubbles.hub.watch.Icon

/** The rules of doc/DESIGN-hub.md, "The weather integration". */
object WeatherRules {
    /** How long after Breezy Weather's refresh the text still shows. */
    const val MAXIMUM_AGE_SECONDS = 3L * 60L * 60L

    /** Whole, because Breezy Weather has already rounded its Kelvin. */
    const val KELVIN_AT_ZERO_CELSIUS = 273

    /** From -100 to 100 degrees Celsius. */
    private val PLAUSIBLE_KELVIN = 173..373

    /** The location marked current, otherwise the first; null without any. */
    fun readingToShow(readings: List<WeatherReading>): WeatherReading? =
        readings.firstOrNull { reading -> reading.isCurrentLocation } ?: readings.firstOrNull()

    /**
     * Turns values that only a broken sender produces into missing ones. The
     * watch's frame cannot carry them, and once stored they would fail every
     * poll, the printer's included.
     */
    fun withoutImplausibleValues(reading: WeatherReading, nowUtcSeconds: Long): WeatherReading = reading.copy(
        timestampSeconds = reading.timestampSeconds?.takeIf { seconds -> seconds in 0..nowUtcSeconds },
        temperatureKelvin = reading.temperatureKelvin?.takeIf { kelvin -> kelvin in PLAUSIBLE_KELVIN },
    )

    /**
     * null, so no command, without a reading, a temperature or a timestamp,
     * and once the text would already have stopped showing. The watch then
     * keeps what it has until that expires by itself.
     */
    fun command(reading: WeatherReading?, nowUtcSeconds: Long): WatchCommand? {
        if (reading == null) {
            return null
        }
        val temperatureKelvin = reading.temperatureKelvin ?: return null
        val timestampSeconds = reading.timestampSeconds ?: return null
        val untilUtcSeconds = timestampSeconds + MAXIMUM_AGE_SECONDS
        if (untilUtcSeconds <= nowUtcSeconds) {
            return null
        }
        val text = "${degreesCelsius(temperatureKelvin)}°"
        return WatchCommand.SetText(text, untilUtcSeconds, icon(reading, nowUtcSeconds))
    }

    fun degreesCelsius(temperatureKelvin: Int): Int = temperatureKelvin - KELVIN_AT_ZERO_CELSIUS

    /** The codes Breezy Weather sends, which are OpenWeatherMap's; it has 3200 for weather it does not know. */
    fun weatherType(conditionCode: Int?): WeatherType = when (conditionCode) {
        800 -> WeatherType.CLEAR
        801, 802 -> WeatherType.PARTLY_CLOUDY
        803, 804 -> WeatherType.CLOUDY
        500 -> WeatherType.RAIN
        210, 211 -> WeatherType.THUNDER
        600 -> WeatherType.SNOW
        616 -> WeatherType.SLEET
        611 -> WeatherType.HAIL
        721, 741 -> WeatherType.FOG
        771 -> WeatherType.WIND
        else -> WeatherType.UNKNOWN
    }

    private fun icon(reading: WeatherReading, nowUtcSeconds: Long): Icon {
        val type = weatherType(reading.conditionCode)
        return if (isNight(reading, nowUtcSeconds)) type.nightIcon else type.dayIcon
    }

    /** Without both sunrise and sunset it is day. */
    private fun isNight(reading: WeatherReading, nowUtcSeconds: Long): Boolean {
        val sunriseSeconds = reading.sunriseSeconds ?: return false
        val sunsetSeconds = reading.sunsetSeconds ?: return false
        return nowUtcSeconds < sunriseSeconds || nowUtcSeconds >= sunsetSeconds
    }
}
