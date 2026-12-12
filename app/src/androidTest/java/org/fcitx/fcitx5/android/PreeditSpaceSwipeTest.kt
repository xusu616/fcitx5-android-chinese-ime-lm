/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */
package org.fcitx.fcitx5.android

import android.view.ViewGroup
import android.widget.TextView
import androidx.test.platform.app.InstrumentationRegistry
import org.fcitx.fcitx5.android.core.FcitxEvent
import org.fcitx.fcitx5.android.core.FormattedText
import org.fcitx.fcitx5.android.core.TextFormatFlag
import org.fcitx.fcitx5.android.data.theme.ThemePreset
import org.fcitx.fcitx5.android.input.preedit.PreeditUi
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.FutureTask

class PreeditSpaceSwipeTest {
    private fun onMain(block: () -> Unit) {
        val task = FutureTask { block() }
        InstrumentationRegistry.getInstrumentation().runOnMainSync(task)
        task.get()
    }

    private fun panel(spelling: String, editable: Boolean = true) =
        FcitxEvent.InputPanelEvent.Data().copy(preedit = FormattedText(
            arrayOf(spelling),
            intArrayOf(if (editable) TextFormatFlag.DontCommit.flag else 0),
            spelling.length
        ))

    @Test
    fun firstRightSwipeEntersAfterTheFirstLetterAndEnlargesTheSpelling() = onMain {
        val moves = mutableListOf<Pair<Int, String>>()
        val ui = PreeditUi(InstrumentationRegistry.getInstrumentation().targetContext,
            ThemePreset.PixelLight, moveSpellingCursor = { offset, text -> moves.add(offset to text) })
        val text = (ui.root as ViewGroup).getChildAt(0) as TextView
        val normalSize = text.textSize
        ui.setRimeActive(true)
        ui.update(panel("hh"))

        assertTrue(ui.beginSpaceSwipe(forward = true))
        assertEquals(listOf(1 to "hh"), moves)
        assertEquals(normalSize * 1.5f, text.textSize, 0.01f)
        // Further steps go to the engine; they must not reset the cursor to the beginning.
        assertFalse(ui.beginSpaceSwipe(forward = true))
        assertEquals(1, moves.size)
    }

    @Test
    fun leftSwipeEnlargesTheSpellingAndLeavesMovementToTheEngine() = onMain {
        var moves = 0
        val ui = PreeditUi(InstrumentationRegistry.getInstrumentation().targetContext,
            ThemePreset.PixelLight, moveSpellingCursor = { _, _ -> moves++ })
        val text = (ui.root as ViewGroup).getChildAt(0) as TextView
        val normalSize = text.textSize
        ui.setRimeActive(true)
        ui.update(panel("ni'hao"))

        assertFalse(ui.beginSpaceSwipe(forward = false))
        assertEquals(0, moves)
        assertEquals(normalSize * 1.5f, text.textSize, 0.01f)
        assertFalse(ui.beginSpaceSwipe(forward = true))
    }

    @Test
    fun aNewCompositionRestoresTheSizeAndCanEnterFromTheBeginningAgain() = onMain {
        val moves = mutableListOf<Int>()
        val ui = PreeditUi(InstrumentationRegistry.getInstrumentation().targetContext,
            ThemePreset.PixelLight, moveSpellingCursor = { offset, _ -> moves.add(offset) })
        val text = (ui.root as ViewGroup).getChildAt(0) as TextView
        val normalSize = text.textSize
        ui.setRimeActive(true)
        ui.update(panel("h"))
        assertTrue(ui.beginSpaceSwipe(forward = true))
        ui.update(FcitxEvent.InputPanelEvent.Data())
        assertEquals(normalSize, text.textSize, 0.01f)
        ui.update(panel("hao"))
        assertTrue(ui.beginSpaceSwipe(forward = true))
        assertEquals(listOf(1, 1), moves)
    }

    @Test
    fun ordinaryPreeditAndOtherInputMethodsKeepTheirArrowKeyBehavior() = onMain {
        var moves = 0
        val ui = PreeditUi(InstrumentationRegistry.getInstrumentation().targetContext,
            ThemePreset.PixelLight, moveSpellingCursor = { _, _ -> moves++ })
        val text = (ui.root as ViewGroup).getChildAt(0) as TextView
        val normalSize = text.textSize
        ui.setRimeActive(true)
        ui.update(panel("hh", editable = false))
        assertFalse(ui.beginSpaceSwipe(forward = true))
        ui.setRimeActive(false)
        ui.update(panel("hh"))
        assertFalse(ui.beginSpaceSwipe(forward = true))
        assertEquals(0, moves)
        assertEquals(normalSize, text.textSize, 0.01f)
    }
}
