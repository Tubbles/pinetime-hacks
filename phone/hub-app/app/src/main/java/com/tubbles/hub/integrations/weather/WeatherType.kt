package com.tubbles.hub.integrations.weather

import com.tubbles.hub.watch.Icon

/** The weather the watch can tell apart, with its name on the status screen. */
enum class WeatherType(val label: String, val dayIcon: Icon, val nightIcon: Icon = dayIcon) {
    CLEAR("clear", WeatherIcons.CLEAR_DAY, WeatherIcons.CLEAR_NIGHT),
    PARTLY_CLOUDY("partly cloudy", WeatherIcons.PARTLY_CLOUDY_DAY, WeatherIcons.PARTLY_CLOUDY_NIGHT),
    CLOUDY("cloudy", WeatherIcons.CLOUDY),
    RAIN("rain", WeatherIcons.RAIN),
    THUNDER("thunder", WeatherIcons.THUNDER),
    SNOW("snow", WeatherIcons.SNOW),
    SLEET("sleet", WeatherIcons.SLEET),
    HAIL("hail", WeatherIcons.HAIL),
    FOG("fog", WeatherIcons.FOG),
    WIND("wind", WeatherIcons.WIND),
    UNKNOWN("unknown weather", WeatherIcons.UNKNOWN),
}
