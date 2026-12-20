/*
 * Copyright (C) 2026 The Android Open Source Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package com.android.launcher3.widget.custom.builtin

import android.app.TimePickerDialog
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.provider.AlarmClock
import android.text.format.DateFormat
import android.view.Gravity
import android.view.View
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import com.android.launcher3.Launcher
import com.android.launcher3.model.data.LauncherAppWidgetInfo
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import kotlin.math.roundToInt
import kotlin.random.Random
import org.json.JSONObject

private const val KEY_EMOJI_INDEX = "emoji_index"
private const val KEY_ALARM_TIME = "alarm_time"
private const val KEY_WEATHER_LOCATION = "weather_location"
private const val KEY_WEATHER_TEXT = "weather_text"
private const val KEY_WEATHER_FETCHED_AT = "weather_fetched_at"

/** Weather data older than this is fetched again when the widget attaches. */
private const val WEATHER_REFRESH_MILLIS = 30 * 60 * 1000L

private val EMOJIS = listOf("😀", "🌤", "🎵", "⭐", "🌙", "🔥", "🌈", "🍀")

/** The placed item id, read from the host view's tag. Null until the item is placed or loaded. */
private fun itemIdOf(host: View): Int? = (host.tag as? LauncherAppWidgetInfo)?.id

/* ---------------------------------------------------------------- Emoji */

/** Shows one emoji per placed copy. Tapping it moves to the next emoji. */
class EmojiWidgetType : CustomWidgetType {
    override val id = "emoji"
    override val label = "Emoji"
    override val spanX = 1
    override val spanY = 1
    override val minSpanX = 1
    override val minSpanY = 1

    override fun createContentView(context: Context, host: View): View =
        EmojiView(context, host)

    private class EmojiView(context: Context, private val host: View) : TextView(context) {
        init {
            textSize = 40f
            gravity = Gravity.CENTER
            contentDescription = "Emoji. Tap to change."
            setOnClickListener { next() }
        }

        override fun onAttachedToWindow() {
            super.onAttachedToWindow()
            text = EMOJIS[currentIndex()]
        }

        /** Returns the saved index, or a random one saved on first use. */
        private fun currentIndex(): Int {
            val itemId = itemIdOf(host) ?: return 0
            val saved = WidgetConfigStore.getString(context, itemId, KEY_EMOJI_INDEX, "")
            saved.toIntOrNull()?.takeIf { it in EMOJIS.indices }?.let { return it }
            val picked = Random.nextInt(EMOJIS.size)
            WidgetConfigStore.putString(context, itemId, KEY_EMOJI_INDEX, picked.toString())
            return picked
        }

        private fun next() {
            val itemId = itemIdOf(host) ?: return
            val index = (currentIndex() + 1) % EMOJIS.size
            WidgetConfigStore.putString(context, itemId, KEY_EMOJI_INDEX, index.toString())
            text = EMOJIS[index]
        }
    }
}

/* ---------------------------------------------------------------- Alarm */

/**
 * Shows the alarm time saved for this copy. Tapping it picks a time, saves it, and asks the
 * system clock app to set an alarm for it.
 */
class AlarmWidgetType : CustomWidgetType {
    override val id = "alarm"
    override val label = "Alarm"
    override val spanX = 2
    override val spanY = 1
    override val minSpanX = 2
    override val minSpanY = 1

    override fun createContentView(context: Context, host: View): View =
        AlarmView(context, host)

    private class AlarmView(context: Context, private val host: View) : TextView(context) {
        init {
            textSize = 24f
            gravity = Gravity.CENTER
            contentDescription = "Alarm. Tap to set."
            setOnClickListener { pickTime() }
        }

        override fun onAttachedToWindow() {
            super.onAttachedToWindow()
            text = savedTime()?.let { formatTime(it.first, it.second) } ?: "Set alarm"
        }

        private fun savedTime(): Pair<Int, Int>? {
            val itemId = itemIdOf(host) ?: return null
            val parts = WidgetConfigStore.getString(context, itemId, KEY_ALARM_TIME, "")
                .split(":")
            if (parts.size != 2) return null
            val hour = parts[0].toIntOrNull() ?: return null
            val minute = parts[1].toIntOrNull() ?: return null
            return hour to minute
        }

        private fun formatTime(hour: Int, minute: Int) = String.format(Locale.US, "%02d:%02d",
            hour, minute)

        private fun pickTime() {
            val itemId = itemIdOf(host) ?: return
            val launcher = Launcher.getLauncher(context) ?: return
            val (hour, minute) = savedTime() ?: (7 to 0)
            TimePickerDialog(
                launcher,
                { _, h, m ->
                    WidgetConfigStore.putString(context, itemId, KEY_ALARM_TIME,
                        formatTime(h, m))
                    text = formatTime(h, m)
                    setSystemAlarm(launcher, h, m)
                },
                hour,
                minute,
                DateFormat.is24HourFormat(launcher),
            ).show()
        }

        private fun setSystemAlarm(launcher: Launcher, hour: Int, minute: Int) {
            val intent = Intent(AlarmClock.ACTION_SET_ALARM)
                .putExtra(AlarmClock.EXTRA_HOUR, hour)
                .putExtra(AlarmClock.EXTRA_MINUTES, minute)
                .putExtra(AlarmClock.EXTRA_MESSAGE, "Launcher alarm")
                .putExtra(AlarmClock.EXTRA_SKIP_UI, true)
            try {
                launcher.startActivity(intent)
            } catch (e: ActivityNotFoundException) {
                Toast.makeText(launcher, "No clock app can set this alarm", Toast.LENGTH_SHORT)
                    .show()
            }
        }
    }
}

/* -------------------------------------------------------------- Weather */

/**
 * Shows the current temperature and conditions for a location the user enters for this copy.
 * Data comes from Open-Meteo, which needs no API key. It is fetched in the background and
 * refreshed when the widget attaches if the saved data is more than 30 minutes old.
 */
class WeatherWidgetType : CustomWidgetType {
    override val id = "weather"
    override val label = "Weather"
    override val spanX = 2
    override val spanY = 1
    override val minSpanX = 2
    override val minSpanY = 1

    override fun createContentView(context: Context, host: View): View =
        WeatherView(context, host)

    private class WeatherView(context: Context, private val host: View) : TextView(context) {
        init {
            textSize = 20f
            gravity = Gravity.CENTER
            contentDescription = "Weather. Tap to set location."
            setOnClickListener { editLocation() }
        }

        override fun onAttachedToWindow() {
            super.onAttachedToWindow()
            val itemId = itemIdOf(host)
            if (itemId == null) {
                text = "Tap to set location"
                return
            }
            val location = WidgetConfigStore.getString(context, itemId, KEY_WEATHER_LOCATION, "")
            if (location.isEmpty()) {
                text = "Tap to set location"
                return
            }
            text = WidgetConfigStore.getString(context, itemId, KEY_WEATHER_TEXT, "Loading…")
            val fetchedAt = WidgetConfigStore.getString(context, itemId, KEY_WEATHER_FETCHED_AT, "")
                .toLongOrNull() ?: 0L
            if (System.currentTimeMillis() - fetchedAt > WEATHER_REFRESH_MILLIS) {
                refresh(itemId, location)
            }
        }

        private fun editLocation() {
            val itemId = itemIdOf(host) ?: return
            val launcher = Launcher.getLauncher(context) ?: return
            val input = EditText(launcher).apply {
                hint = "Latitude,longitude (e.g. 28.61,77.21)"
                setText(WidgetConfigStore.getString(context, itemId, KEY_WEATHER_LOCATION, ""))
            }
            android.app.AlertDialog.Builder(launcher)
                .setTitle("Weather location")
                .setView(input)
                .setPositiveButton("Save") { _, _ ->
                    val location = input.text.toString().trim()
                    if (parseLocation(location) == null) {
                        Toast.makeText(launcher, "Enter latitude,longitude",
                            Toast.LENGTH_SHORT).show()
                        return@setPositiveButton
                    }
                    WidgetConfigStore.putString(context, itemId, KEY_WEATHER_LOCATION, location)
                    WidgetConfigStore.putString(context, itemId, KEY_WEATHER_FETCHED_AT, "")
                    text = "Loading…"
                    refresh(itemId, location)
                }
                .setNegativeButton("Cancel", null)
                .show()
        }

        /** Fetches in the background and updates the view on the main thread. */
        private fun refresh(itemId: Int, location: String) {
            val appContext = context.applicationContext
            Thread {
                val result = runCatching { fetchWeather(location) }.getOrNull()
                if (result != null) {
                    WidgetConfigStore.putString(appContext, itemId, KEY_WEATHER_TEXT, result)
                    WidgetConfigStore.putString(appContext, itemId, KEY_WEATHER_FETCHED_AT,
                        System.currentTimeMillis().toString())
                }
                post {
                    if (isAttachedToWindow) {
                        text = result ?: "Weather unavailable"
                    }
                }
            }.start()
        }
    }

    companion object {
        /** Returns (latitude, longitude) for "lat,lon", or null if it is not two numbers. */
        internal fun parseLocation(location: String): Pair<Double, Double>? {
            val parts = location.split(",")
            if (parts.size != 2) return null
            val lat = parts[0].trim().toDoubleOrNull() ?: return null
            val lon = parts[1].trim().toDoubleOrNull() ?: return null
            if (lat !in -90.0..90.0 || lon !in -180.0..180.0) return null
            return lat to lon
        }

        /** Fetches current conditions, such as "☀ 21°C". Must run off the main thread. */
        internal fun fetchWeather(location: String): String {
            val (lat, lon) = parseLocation(location) ?: error("bad location")
            val url = URL("https://api.open-meteo.com/v1/forecast?latitude=$lat" +
                "&longitude=$lon&current_weather=true")
            val connection = url.openConnection() as HttpURLConnection
            connection.connectTimeout = 10_000
            connection.readTimeout = 10_000
            try {
                val body = connection.inputStream.bufferedReader().use { it.readText() }
                val current = JSONObject(body).getJSONObject("current_weather")
                val temperature = current.getDouble("temperature").roundToInt()
                val code = current.getInt("weathercode")
                return "${conditionEmoji(code)} $temperature°C"
            } finally {
                connection.disconnect()
            }
        }

        /** Maps a WMO weather code from Open-Meteo to an emoji. */
        internal fun conditionEmoji(code: Int): String = when (code) {
            0 -> "☀"
            1, 2, 3 -> "⛅"
            45, 48 -> "🌫"
            in 51..67, in 80..82 -> "🌧"
            in 71..77, 85, 86 -> "❄"
            in 95..99 -> "⛈"
            else -> "☁"
        }
    }
}
