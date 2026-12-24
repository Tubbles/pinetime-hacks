package com.tubbles.hub.integrations.weather

import com.tubbles.hub.integrations.WatchCommand
import com.tubbles.hub.watch.EventFrame
import com.tubbles.hub.watch.Icon
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class WeatherRulesTest {

    private val now = 1_800_000_000L
    private val threeHours = 10_800L

    /** Snow at -12 °C in the middle of the day, refreshed a minute ago. */
    private val snowyDay = WeatherReading(
        location = "Stockholm",
        isCurrentLocation = true,
        timestampSeconds = now - 60,
        temperatureKelvin = 261,
        conditionCode = 600,
        sunriseSeconds = now - 3600,
        sunsetSeconds = now + 3600,
    )

    private val clearDay = snowyDay.copy(conditionCode = 800)

    private fun textAt(temperatureKelvin: Int): String =
        setText(snowyDay.copy(temperatureKelvin = temperatureKelvin), now).text

    private fun iconOf(reading: WeatherReading, nowUtcSeconds: Long = now): Icon = setText(reading, nowUtcSeconds).icon

    private fun setText(reading: WeatherReading, nowUtcSeconds: Long): WatchCommand.SetText =
        WeatherRules.command(reading, nowUtcSeconds) as WatchCommand.SetText

    @Test
    fun readingBecomesTextWithIconUntilThreeHoursAfterItsTimestamp() {
        assertEquals(
            WatchCommand.SetText("-12°", now - 60 + threeHours, WeatherIcons.SNOW),
            WeatherRules.command(snowyDay, now),
        )
    }

    @Test
    fun temperaturesReadAsWholeDegreesCelsius() {
        assertEquals("-12°", textAt(261))
        assertEquals("-5°", textAt(268))
        assertEquals("0°", textAt(273))
        assertEquals("7°", textAt(280))
        assertEquals("25°", textAt(298))
    }

    @Test
    fun everyCodeOfTheDesignHasItsIconByDay() {
        val iconsByCode = mapOf(
            800 to WeatherIcons.CLEAR_DAY,
            801 to WeatherIcons.PARTLY_CLOUDY_DAY,
            802 to WeatherIcons.PARTLY_CLOUDY_DAY,
            803 to WeatherIcons.CLOUDY,
            804 to WeatherIcons.CLOUDY,
            500 to WeatherIcons.RAIN,
            210 to WeatherIcons.THUNDER,
            211 to WeatherIcons.THUNDER,
            600 to WeatherIcons.SNOW,
            616 to WeatherIcons.SLEET,
            611 to WeatherIcons.HAIL,
            721 to WeatherIcons.FOG,
            741 to WeatherIcons.FOG,
            771 to WeatherIcons.WIND,
        )
        for ((code, icon) in iconsByCode) {
            assertEquals("code $code", icon, iconOf(snowyDay.copy(conditionCode = code)))
        }
    }

    @Test
    fun onlyClearAndPartlyCloudyHaveTheirOwnNightIcon() {
        val night = now + 3600
        assertEquals(WeatherIcons.CLEAR_NIGHT, iconOf(snowyDay.copy(conditionCode = 800), night))
        assertEquals(WeatherIcons.PARTLY_CLOUDY_NIGHT, iconOf(snowyDay.copy(conditionCode = 801), night))
        assertEquals(WeatherIcons.PARTLY_CLOUDY_NIGHT, iconOf(snowyDay.copy(conditionCode = 802), night))
        assertEquals(WeatherIcons.CLOUDY, iconOf(snowyDay.copy(conditionCode = 803), night))
        assertEquals(WeatherIcons.SNOW, iconOf(snowyDay, night))
    }

    @Test
    fun unknownAndMissingCodesShowTheThermometer() {
        assertEquals(WeatherIcons.UNKNOWN, iconOf(snowyDay.copy(conditionCode = 3200)))
        assertEquals(WeatherIcons.UNKNOWN, iconOf(snowyDay.copy(conditionCode = null)))
    }

    @Test
    fun nightIsBeforeSunriseAndFromSunsetOn() {
        val sunrise = now + 100
        val sunset = now + 200
        val reading = clearDay.copy(sunriseSeconds = sunrise, sunsetSeconds = sunset)

        assertEquals(WeatherIcons.CLEAR_NIGHT, iconOf(reading, sunrise - 1))
        assertEquals(WeatherIcons.CLEAR_DAY, iconOf(reading, sunrise))
        assertEquals(WeatherIcons.CLEAR_DAY, iconOf(reading, sunset - 1))
        assertEquals(WeatherIcons.CLEAR_NIGHT, iconOf(reading, sunset))
    }

    @Test
    fun withoutBothSunriseAndSunsetItIsDay() {
        val night = now + 3600
        assertEquals(WeatherIcons.CLEAR_DAY, iconOf(clearDay.copy(sunriseSeconds = null), night))
        assertEquals(WeatherIcons.CLEAR_DAY, iconOf(clearDay.copy(sunsetSeconds = null), night))
        assertEquals(WeatherIcons.CLEAR_DAY, iconOf(clearDay.copy(sunriseSeconds = null, sunsetSeconds = null), night))
    }

    @Test
    fun readingIsTooOldFromThreeHoursOn() {
        val refreshed = now - threeHours

        assertNull(WeatherRules.command(snowyDay.copy(timestampSeconds = refreshed - 1), now))
        assertNull(WeatherRules.command(snowyDay.copy(timestampSeconds = refreshed), now))
        assertEquals(
            WatchCommand.SetText("-12°", now + 1, WeatherIcons.SNOW),
            WeatherRules.command(snowyDay.copy(timestampSeconds = refreshed + 1), now),
        )
    }

    @Test
    fun missingReadingTemperatureOrTimestampHasNoOpinion() {
        assertNull(WeatherRules.command(null, now))
        assertNull(WeatherRules.command(snowyDay.copy(temperatureKelvin = null), now))
        assertNull(WeatherRules.command(snowyDay.copy(timestampSeconds = null), now))
    }

    @Test
    fun currentLocationIsShownWhereverItStands() {
        val home = snowyDay.copy(location = "Home", isCurrentLocation = false)
        val here = snowyDay.copy(location = "Here", isCurrentLocation = true)

        assertEquals(here, WeatherRules.readingToShow(listOf(home, here)))
        assertEquals(here, WeatherRules.readingToShow(listOf(here, home)))
    }

    @Test
    fun firstLocationIsShownWhenNoneIsCurrent() {
        val first = snowyDay.copy(location = "First", isCurrentLocation = false)
        val second = snowyDay.copy(location = "Second", isCurrentLocation = false)

        assertEquals(first, WeatherRules.readingToShow(listOf(first, second)))
        assertNull(WeatherRules.readingToShow(emptyList()))
    }

    @Test
    fun implausibleValuesCountAsMissing() {
        // Milliseconds instead of seconds, and degrees Celsius instead of Kelvin.
        val broken = snowyDay.copy(timestampSeconds = now * 1000, temperatureKelvin = -12)

        assertEquals(
            snowyDay.copy(timestampSeconds = null, temperatureKelvin = null),
            WeatherRules.withoutImplausibleValues(broken, now),
        )
        assertEquals(snowyDay, WeatherRules.withoutImplausibleValues(snowyDay, now))
    }

    @Test
    fun everyIconAndTheLongestTemperatureFitTheFrame() {
        val coldest = "${WeatherRules.degreesCelsius(173)}°"
        for (type in WeatherType.entries) {
            for (icon in listOf(type.dayIcon, type.nightIcon)) {
                val frame = EventFrame.encode(2, WatchCommand.SetText(coldest, now, icon))

                assertEquals(10 + 3 * 20 + 6, frame.size)
            }
        }
    }
}
