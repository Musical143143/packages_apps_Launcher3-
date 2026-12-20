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
import android.view.View

/**
 * A widget implemented inside the launcher. It is listed in the widget picker and placed on the
 * home screen like a plugin-provided custom widget.
 */
interface CustomWidgetType {
    /**
     * Stable identifier used in the widget's component name. Do not change it after release,
     * because saved home screen items refer to widgets by this name.
     */
    val id: String

    /** Label shown in the widget picker. */
    val label: String

    val spanX: Int
    val spanY: Int
    val minSpanX: Int
    val minSpanY: Int

    /**
     * Creates the widget content. Called on the main thread, before the host view has its item
     * tag, so content that depends on the placed item must read [host]'s tag when it attaches.
     */
    fun createContentView(context: Context, host: View): View
}
