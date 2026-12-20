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

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.util.AttributeSet
import android.view.View
import kotlin.math.cos

/** Looping preview of the selected stack animation, drawn with the same [StackMotion] values. */
class StackAnimationPreviewView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
) : View(context, attrs) {

    private val density = resources.displayMetrics.density
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val rect = RectF()
    private val transform = StackTransform()
    private val cardColors = intArrayOf(0xFFE8B4A8.toInt(), 0xFFB9C8E8.toInt(), 0xFFC7E3C0.toInt())
    private var style = StackAnimationStyle.FLUID
    private var progress = 0f
    private var animator: ValueAnimator? = null

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        if (animator != null) return
        style = StackAnimationStyle.current(context)
        animator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = LOOP_MS
            repeatCount = ValueAnimator.INFINITE
            addUpdateListener {
                progress = it.animatedFraction
                invalidate()
            }
            // Pick up a newly selected style at the start of each loop.
            addListener(object : AnimatorListenerAdapter() {
                override fun onAnimationRepeat(animation: Animator) {
                    style = StackAnimationStyle.current(context)
                }
            })
            start()
        }
    }

    override fun onDetachedFromWindow() {
        animator?.cancel()
        animator = null
        super.onDetachedFromWindow()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val inset = INSET_DP * density
        val cardW = width - 2 * inset
        val cardH = height - 2 * inset
        if (cardW <= 0f || cardH <= 0f) return
        val extent = cardW + GAP_DP * density
        val radius = CORNER_DP * density
        val p = style.interpolator.getInterpolation(progress)

        // Back cards first, so the top card is drawn last.
        for (i in cardColors.indices.reversed()) {
            val position = i - p
            if (position <= -1f || position >= cardColors.size) continue
            StackMotion.compute(style, position, extent, density, 0f, false, transform)
            // Approximate a Y-axis tilt by squashing the card horizontally.
            val squash = cos(Math.toRadians(transform.rotationY.toDouble())).toFloat()
                .coerceAtLeast(0.05f)
            canvas.save()
            canvas.translate(width / 2f + transform.offset, height / 2f)
            canvas.rotate(transform.rotationZ)
            canvas.scale(transform.scale * squash, transform.scale)
            paint.color = cardColors[i]
            paint.alpha = (transform.alpha * 255).toInt()
            rect.set(-cardW / 2, -cardH / 2, cardW / 2, cardH / 2)
            canvas.drawRoundRect(rect, radius, radius, paint)
            canvas.restore()
        }
    }

    private companion object {
        const val INSET_DP = 14f
        const val GAP_DP = 16f
        const val CORNER_DP = 18f
        const val LOOP_MS = 1800L
    }
}
