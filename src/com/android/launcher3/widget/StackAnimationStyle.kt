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
package com.android.launcher3.widget

import android.content.Context
import android.view.animation.Interpolator
import android.view.animation.OvershootInterpolator
import android.view.animation.PathInterpolator
import com.android.launcher3.LauncherPrefs
import kotlin.math.abs
import kotlin.math.min

/** Motion styles for widget stacks. Each style changes how cards move during a swipe. */
enum class StackAnimationStyle(val prefValue: String, val interpolator: Interpolator) {
    FLUID("fluid", PathInterpolator(0.16f, 1f, 0.3f, 1f)),
    FADE("fade", PathInterpolator(0.4f, 0f, 0.2f, 1f)),
    ZOOM("zoom", PathInterpolator(0.2f, 0.8f, 0.2f, 1f)),
    TILT("tilt", PathInterpolator(0.16f, 1f, 0.3f, 1f)),
    BOUNCE("bounce", OvershootInterpolator(1.1f)),
    PEEL("peel", PathInterpolator(0.16f, 1f, 0.3f, 1f));

    companion object {
        const val PREF_KEY = "pref_stack_animation"

        fun fromPref(value: String?): StackAnimationStyle =
            values().firstOrNull { it.prefValue == value } ?: FLUID

        fun current(context: Context): StackAnimationStyle = try {
            fromPref(LauncherPrefs.getPrefs(context).getString(PREF_KEY, FLUID.prefValue))
        } catch (e: RuntimeException) {
            FLUID
        }
    }
}

/** Per-card motion values produced by [StackMotion]. */
class StackTransform {
    var offset = 0f
    var scale = 1f
    var alpha = 1f
    var rotationX = 0f
    var rotationY = 0f
    var rotationZ = 0f
    var pivotAtCorner = false

    fun reset() {
        offset = 0f
        scale = 1f
        alpha = 1f
        rotationX = 0f
        rotationY = 0f
        rotationZ = 0f
        pivotAtCorner = false
    }
}

/**
 * Shared card motion for widget stacks, used by the live stack and by the settings preview so
 * both always show the same thing.
 */
object StackMotion {
    private const val TILT_DEGREES = 20f
    private const val PEEL_DEGREES = 10f
    private const val ZOOM_AMOUNT = 0.12f

    /**
     * [position] is in pages relative to the top card: 0 is on top, positive values are cards
     * waiting behind it, negative values are cards swiped away.
     */
    fun compute(
        style: StackAnimationStyle,
        position: Float,
        extent: Float,
        density: Float,
        fanProgress: Float,
        vertical: Boolean,
        out: StackTransform,
    ) {
        val waiting = position > 0f
        val depth = if (waiting) min(position, WidgetStackView.DECK_MAX_DEPTH) else 0f
        val absPos = abs(position)
        val peekPx = WidgetStackView.DECK_PEEK_DP * density
        val fanStepPx = WidgetStackView.FAN_STEP_DP * density
        val top = WidgetStackView.DECK_TOP_SCALE
        val step = WidgetStackView.DECK_SCALE_STEP

        // Deck layout: waiting cards peek out from the top card's edge.
        val deckOffset = if (waiting) depth * peekPx else position * extent
        val deckScale = if (waiting) top - step * depth else top
        val deckAlpha = if (waiting) 1f else (1f - absPos).coerceIn(0f, 1f)

        // Fanned layout (while swiping): waiting cards spread into a neat column.
        val fanOffset = if (waiting) depth * fanStepPx else position * extent
        val fanScale = top - step * depth
        val fanAlpha = if (waiting) WidgetStackView.FAN_BEHIND_ALPHA else (1f - absPos).coerceIn(0f, 1f)

        var offset = deckOffset + (fanOffset - deckOffset) * fanProgress
        var scale = deckScale + (fanScale - deckScale) * fanProgress
        val alpha = deckAlpha + (fanAlpha - deckAlpha) * fanProgress

        out.reset()
        when (style) {
            StackAnimationStyle.FLUID, StackAnimationStyle.BOUNCE -> Unit
            StackAnimationStyle.FADE -> {
                if (!waiting) offset = 0f
            }
            StackAnimationStyle.ZOOM -> {
                if (!waiting) {
                    offset = 0f
                    scale = top * (1f - ZOOM_AMOUNT * absPos).coerceIn(0.7f, 1f)
                }
            }
            StackAnimationStyle.TILT -> {
                if (!waiting) {
                    val angle = -position * TILT_DEGREES
                    if (vertical) out.rotationX = -angle else out.rotationY = angle
                }
            }
            StackAnimationStyle.PEEL -> {
                if (!waiting) {
                    out.rotationZ = -position * PEEL_DEGREES
                    out.pivotAtCorner = true
                }
            }
        }
        out.offset = offset
        out.scale = scale
        out.alpha = alpha.coerceIn(0f, 1f)
    }
}
