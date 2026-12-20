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
import android.view.Gravity
import android.view.View
import android.widget.TextClock

/** Shows the current weekday and date. */
class DateWidgetType : CustomWidgetType {
    override val id = "date"
    override val label = "Date"
    override val spanX = 2
    override val spanY = 1
    override val minSpanX = 2
    override val minSpanY = 1

    override fun createContentView(context: Context, host: View): View =
        TextClock(context).apply {
            format12Hour = DATE_FORMAT
            format24Hour = DATE_FORMAT
            textSize = 18f
            gravity = Gravity.CENTER
        }

    private companion object {
        const val DATE_FORMAT = "EEEE, d MMMM"
    }
}
