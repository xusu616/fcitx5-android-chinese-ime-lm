/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */
package org.fcitx.fcitx5.android.input.picker

internal data class PickerPagePosition(val categoryIndex: Int, val pageInCategory: Int) {
    fun resolvePage(categoryRanges: List<IntRange>): Int {
        // Stored navigation can outlive changes to the available glyphs/categories.
        val range = categoryRanges.getOrNull(categoryIndex)?.takeUnless { it.isEmpty() }
            ?: return (categoryRanges.drop(1).firstOrNull { !it.isEmpty() }
                ?: categoryRanges.first()).first
        return range.first + pageInCategory.coerceIn(0, range.last - range.first)
    }

    companion object {
        fun fromPage(page: Int, categoryRanges: List<IntRange>): PickerPagePosition {
            val category = categoryRanges.indexOfFirst { page in it }
            require(category >= 0) { "Picker page $page has no category" }
            return PickerPagePosition(category, page - categoryRanges[category].first)
        }
    }
}
