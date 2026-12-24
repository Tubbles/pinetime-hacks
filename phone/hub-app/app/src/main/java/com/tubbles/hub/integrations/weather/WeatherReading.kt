package com.tubbles.hub.integrations.weather

/**
 * One location's current weather in the units Breezy Weather broadcasts:
 * whole Kelvin and epoch seconds. null is a value the broadcast did not have.
 * [timestampSeconds] is when Breezy Weather last refreshed the location, and
 * sunrise and sunset are those of that day.
 */
data class WeatherReading(
    val location: String?,
    val isCurrentLocation: Boolean,
    val timestampSeconds: Long?,
    val temperatureKelvin: Int?,
    val conditionCode: Int?,
    val sunriseSeconds: Long?,
    val sunsetSeconds: Long?,
)
