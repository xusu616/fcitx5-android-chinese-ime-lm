/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */
package org.fcitx.fcitx5.android

import org.fcitx.fcitx5.android.input.clipboard.ClipboardImageSelection
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ClipboardImageSelectionTest {
    @Test
    fun aLongPressWithMenuEnabledKeepsSelectedImagesAndAddsNewOnes() {
        val selection = ClipboardImageSelection()
        selection.longPress(42, showMenu = true)
        selection.longPress(7, showMenu = true)
        selection.longPress(42, showMenu = true)
        assertTrue(selection.isActive)
        assertEquals(listOf(42, 7), selection.ids)
    }

    @Test
    fun aLongPressWithTheDefaultMenuSettingStillTogglesImages() {
        val selection = ClipboardImageSelection()
        selection.longPress(42)
        assertEquals(listOf(42), selection.ids)
        selection.longPress(42)
        assertTrue(selection.isActive)
        assertEquals(emptyList<Int>(), selection.ids)
    }

    @Test
    fun selectionUsesIdsAndKeepsTheOrderInWhichImagesWereChosen() {
        val selection = ClipboardImageSelection()
        selection.start(42)
        selection.toggle(7)
        selection.toggle(100)
        selection.toggle(7)
        selection.toggle(7)
        assertEquals(listOf(42, 100, 7), selection.ids)
        assertEquals(3, selection.count)
        assertTrue(selection.contains(100))
    }

    @Test
    fun removingTheLastImageKeepsSelectionModeUntilTheUserCancels() {
        val selection = ClipboardImageSelection()
        selection.start(42)
        selection.toggle(42)
        assertTrue(selection.isActive)
        assertEquals(0, selection.count)
        selection.clear()
        assertFalse(selection.isActive)
    }

    @Test
    fun aShareRequestKeepsItsOwnSnapshotWhenSelectionChanges() {
        val selection = ClipboardImageSelection()
        selection.start(42)
        selection.toggle(7)
        val requestedIds = selection.ids
        selection.remove(42)
        selection.toggle(100)
        assertEquals(listOf(42, 7), requestedIds)
        assertEquals(listOf(7, 100), selection.ids)
        selection.clear()
        assertTrue(selection.ids.isEmpty())
        assertEquals(listOf(42, 7), requestedIds)
    }
}
