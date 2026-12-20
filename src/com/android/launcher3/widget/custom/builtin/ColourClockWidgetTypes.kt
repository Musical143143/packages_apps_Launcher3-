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

import android.content.Context
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextClock
import com.android.launcher3.model.data.LauncherAppWidgetInfo
import kotlin.random.Random

/** Card colors a clock can pick from. Each placed copy picks one at random, once. */
private val CLOCK_CARD_COLORS = listOf(
    "#FF7F50", "#4DB6AC", "#9575CD", "#FFB74D",
    "#81C784", "#64B5F6", "#F06292", "#A1887F",
)

private const val KEY_CARD_COLOR = "card_color"
private const val KEY_HOUR_COLOR = "hour_color"
private const val KEY_MINUTE_COLOR = "minute_color"

/**
 * A rounded card with a time in it. The card's color is picked at random the first time this
 * placed copy attaches, saved under [colorKey], and reused after that.
 */
private class ClockCard(
    context: Context,
    private val host: View,
    pattern12Hour: String,
    pattern24Hour: String,
    private val colorKey: String,
) : TextClock(context) {

    init {
        format12Hour = pattern12Hour
        format24Hour = pattern24Hour
        textSize = 36f
        gravity = Gravity.CENTER
        setTextColor(Color.WHITE)
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        background = GradientDrawable().apply {
            cornerRadius = 40f
            setColor(cardColor(context, host, colorKey))
        }
    }
}

/**
 * Returns the saved color for [key] on this placed copy. If none is saved yet, a random color is
 * picked and saved. Without a placed item id, a color is picked each time and nothing is saved.
 */
private fun cardColor(context: Context, host: View, key: String): Int {
    val itemId = (host.tag as? LauncherAppWidgetInfo)?.id
    if (itemId != null) {
        val saved = WidgetConfigStore.getString(context, itemId, key, "")
        runCatching { Color.parseColor(saved) }.getOrNull()?.let { return it }
    }
    val picked = CLOCK_CARD_COLORS[Random.nextInt(CLOCK_CARD_COLORS.size)]
    if (itemId != null) WidgetConfigStore.putString(context, itemId, key, picked)
    return Color.parseColor(picked)
}

/** A single colour card showing the time, such as 9:41 PM. */
class ColourClockWidgetType : CustomWidgetType {
    override val id = "colour_clock"
    override val label = "Colour clock"
    override val spanX = 2
    override val spanY = 1
    override val minSpanX = 2
    override val minSpanY = 1

    override fun createContentView(context: Context, host: View): View =
        ClockCard(context, host, "h:mm a", "HH:mm", KEY_CARD_COLOR)
}

/** Two colour cards side by side: hours on the left, minutes on the right. */
class ColourClockStackedWidgetType : CustomWidgetType {
    override val id = "colour_clock_stacked"
    override val label = "Colour clock stacked"
    override val spanX = 2
    override val spanY = 1
    override val minSpanX = 2
    override val minSpanY = 1

    override fun createContentView(context: Context, host: View): View =
        LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            val margin = 8
            addView(
                ClockCard(context, host, "h", "HH", KEY_HOUR_COLOR),
                LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f)
                    .apply { setMargins(margin, margin, margin, margin) },
            )
            addView(
                ClockCard(context, host, "mm", "mm", KEY_MINUTE_COLOR),
                LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f)
                    .apply { setMargins(margin, margin, margin, margin) },
            )
        }
}
