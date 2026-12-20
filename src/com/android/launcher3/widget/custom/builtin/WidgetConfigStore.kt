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

/**
 * Per-instance settings for built-in custom widgets. Each value is keyed by the placed item's
 * database id, so two copies of the same widget can hold different settings.
 *
 * Values are kept in SharedPreferences rather than the launcher database, so no schema
 * migration is needed. Entries are not removed when a widget is deleted; that is a known gap.
 */
object WidgetConfigStore {
    private const val PREFS_NAME = "custom_widget_config"

    fun getString(context: Context, itemId: Int, key: String, default: String): String =
        prefs(context).getString(entryKey(itemId, key), null) ?: default

    fun putString(context: Context, itemId: Int, key: String, value: String) {
        prefs(context).edit().putString(entryKey(itemId, key), value).apply()
    }

    /** Removes every setting stored for one placed item. Called when the item is deleted. */
    fun clear(context: Context, itemId: Int) {
        val prefs = prefs(context)
        val prefix = "$itemId:"
        val editor = prefs.edit()
        prefs.all.keys.filter { it.startsWith(prefix) }.forEach { editor.remove(it) }
        editor.apply()
    }

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private fun entryKey(itemId: Int, key: String) = "$itemId:$key"
}
