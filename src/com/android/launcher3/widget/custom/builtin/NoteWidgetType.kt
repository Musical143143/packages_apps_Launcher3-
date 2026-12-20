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
import android.widget.TextView
import com.android.launcher3.model.data.LauncherAppWidgetInfo

/**
 * A note whose text is stored per placed copy. The text is read when the widget attaches,
 * because the placed item's id is only available on the host view's tag by then.
 */
class NoteWidgetType : CustomWidgetType {
    override val id = "note"
    override val label = "Note"
    override val spanX = 2
    override val spanY = 2
    override val minSpanX = 2
    override val minSpanY = 2

    override fun createContentView(context: Context, host: View): View =
        NoteView(context, host)

    companion object {
        /** Config key holding the note text. */
        const val KEY_TEXT = "note_text"
        private const val DEFAULT_TEXT = "Empty note"
    }

    private class NoteView(context: Context, private val host: View) : TextView(context) {

        init {
            gravity = Gravity.TOP or Gravity.START
            textSize = 16f
            setPadding(24, 24, 24, 24)
        }

        override fun onAttachedToWindow() {
            super.onAttachedToWindow()
            val itemId = (host.tag as? LauncherAppWidgetInfo)?.id ?: return
            text = WidgetConfigStore.getString(context, itemId, KEY_TEXT, DEFAULT_TEXT)
        }
    }
}
