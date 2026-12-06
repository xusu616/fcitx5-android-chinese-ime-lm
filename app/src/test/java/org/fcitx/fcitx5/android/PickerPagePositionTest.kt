/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */
package org.fcitx.fcitx5.android

import org.fcitx.fcitx5.android.input.picker.PickerPagePosition
import org.junit.Assert.assertEquals
import org.junit.Test

class PickerPagePositionTest {
    private val ranges = listOf(0..0, 1..3, 4..7)

    @Test
    fun recentEmojiIsRestoredInsteadOfTheFirstCategory() {
        val saved = PickerPagePosition.fromPage(0, ranges)
        assertEquals(PickerPagePosition(0, 0), saved)
        assertEquals(0, saved.resolvePage(ranges))
    }

    @Test
    fun retainsCategoryAndRelativePageWhenEarlierCategoriesChangeSize() {
        val saved = PickerPagePosition.fromPage(6, ranges)
        assertEquals(PickerPagePosition(2, 2), saved)
        assertEquals(4, saved.resolvePage(listOf(0..0, 1..1, 2..5)))
    }

    @Test
    fun removedGlyphsRestoreTheLastRemainingPageOfTheSameCategory() {
        val saved = PickerPagePosition.fromPage(7, ranges)
        assertEquals(5, saved.resolvePage(listOf(0..0, 1..3, 4..5)))
    }

    @Test
    fun emptyOrRemovedCategoriesChooseAnAvailableCategory() {
        assertEquals(1, PickerPagePosition(2, 0).resolvePage(listOf(0..0, 1..3, 4..3)))
        assertEquals(1, PickerPagePosition(20, 0).resolvePage(ranges))
        assertEquals(0, PickerPagePosition(1, 0).resolvePage(listOf(0..0, 1..0)))
    }

    @Test
    fun firstVisitKeepsTheExistingDefaultAndInvalidSavedOffsetsAreBounded() {
        assertEquals(1, PickerPagePosition(1, 0).resolvePage(ranges))
        assertEquals(1, PickerPagePosition(1, -1).resolvePage(ranges))
    }
}
