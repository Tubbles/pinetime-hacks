package com.tubbles.hub.ui

import com.tubbles.hub.integrations.weather.WeatherIcons
import com.tubbles.hub.watch.Icon

/**
 * What the "Send test event" and "Send test text" buttons put on the watch:
 * one slot of their own, far from the real integrations' ids, so a test
 * never overwrites the printer's.
 */
object TestEvent {
    const val SOURCE_ID = 250
    const val LEAD_SECONDS = 30L * 60L
    const val TEXT = "-12°"
    val TEXT_ICON: Icon = WeatherIcons.SNOW

    val ICON: Icon = Icon.fromPicture(
        listOf(
            "......####......",
            "....########....",
            "...##########...",
            "..############..",
            ".##############.",
            ".##############.",
            "################",
            "################",
            "################",
            "################",
            ".##############.",
            ".##############.",
            "..############..",
            "...##########...",
            "....########....",
            "......####......",
        )
    )
}
