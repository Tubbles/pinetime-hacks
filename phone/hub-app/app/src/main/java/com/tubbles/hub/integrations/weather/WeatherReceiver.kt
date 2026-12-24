package com.tubbles.hub.integrations.weather

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.tubbles.hub.work.Scheduling
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import java.io.IOException
import java.util.zip.GZIPInputStream

/**
 * Takes Breezy Weather's broadcast, made for Gadgetbridge, keeps the reading
 * of the location to show and has the next refresh send it
 * (doc/DESIGN-hub.md, "The weather integration"). A broadcast that cannot be
 * read is ignored and the earlier reading stays.
 */
class WeatherReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_GENERIC_WEATHER) {
            return
        }
        val reading = WeatherRules.readingToShow(readings(intent.getByteArrayExtra(EXTRA_WEATHER_GZ))) ?: return
        WeatherStore(context).write(
            WeatherRules.withoutImplausibleValues(reading, System.currentTimeMillis() / 1000)
        )
        Scheduling.enqueueRefreshNow(context)
    }

    private fun readings(compressedJson: ByteArray?): List<WeatherReading> {
        if (compressedJson == null) {
            return emptyList()
        }
        return try {
            val json = GZIPInputStream(compressedJson.inputStream()).bufferedReader()
            val locations = JSONArray(json.use { reader -> reader.readText() })
            List(locations.length()) { index -> reading(locations.getJSONObject(index)) }
        } catch (error: IOException) {
            emptyList()
        } catch (error: JSONException) {
            emptyList()
        }
    }

    private fun reading(location: JSONObject): WeatherReading = WeatherReading(
        location = if (location.isNull("location")) null else location.getString("location"),
        isCurrentLocation = location.optInt("isCurrentLocation", 0) == 1,
        timestampSeconds = optionalLong(location, "timestamp"),
        temperatureKelvin = optionalInt(location, "currentTemp"),
        conditionCode = optionalInt(location, "currentConditionCode"),
        sunriseSeconds = optionalLong(location, "sunRise"),
        sunsetSeconds = optionalLong(location, "sunSet"),
    )

    /** isNull is true for a missing name as well as for a null value. */
    private fun optionalLong(json: JSONObject, name: String): Long? =
        if (json.isNull(name)) null else json.getLong(name)

    private fun optionalInt(json: JSONObject, name: String): Int? =
        if (json.isNull(name)) null else json.getInt(name)

    private companion object {
        const val ACTION_GENERIC_WEATHER = "nodomain.freeyourgadget.gadgetbridge.ACTION_GENERIC_WEATHER"
        const val EXTRA_WEATHER_GZ = "WeatherGz"
    }
}
