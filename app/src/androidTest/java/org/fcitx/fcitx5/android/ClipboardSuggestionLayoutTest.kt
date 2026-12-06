/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */
package org.fcitx.fcitx5.android

import android.view.View
import android.widget.FrameLayout
import androidx.test.platform.app.InstrumentationRegistry
import org.fcitx.fcitx5.android.data.theme.ThemePreset
import org.fcitx.fcitx5.android.input.bar.ui.idle.ClipboardSuggestionUi
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.FutureTask
import kotlin.math.roundToInt

class ClipboardSuggestionLayoutTest {
    @Test
    fun suggestionStaysAtTheWholeBarCenterWithOrWithoutTheExtraStartButton() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val assertions = FutureTask {
            val context = instrumentation.targetContext
            val density = context.resources.displayMetrics.density
            val buttonSize = (40 * density).roundToInt()
            for (direction in listOf(View.LAYOUT_DIRECTION_LTR, View.LAYOUT_DIRECTION_RTL)) {
                val bar = FrameLayout(context).apply { layoutDirection = direction }
                val ui = ClipboardSuggestionUi(context, ThemePreset.PixelLight)
                bar.addView(ui.root, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, buttonSize))
                for (widthDp in listOf(240, 280, 320, 412, 800)) {
                    val width = (widthDp * density).roundToInt()
                    for (showEmoji in listOf(false, true, false)) {
                        val extraWidth = if (showEmoji) buttonSize else 0
                        ui.setExtraStartButtonWidth(extraWidth)
                        ui.root.layoutParams = (ui.root.layoutParams as FrameLayout.LayoutParams).apply {
                            marginStart = buttonSize + extraWidth
                            marginEnd = buttonSize
                        }
                        for (text in listOf("[图片]", "A long clipboard suggestion that is ellipsized")) {
                            ui.text.text = text
                            bar.measure(
                                View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
                                View.MeasureSpec.makeMeasureSpec(buttonSize, View.MeasureSpec.EXACTLY)
                            )
                            bar.layout(0, 0, width, buttonSize)
                            val center = ui.root.left + (ui.suggestionView.left + ui.suggestionView.right) / 2f
                            assertEquals("direction=$direction width=$widthDp emoji=$showEmoji", width / 2f, center, 1f)
                            assertTrue("Suggestion exceeds start boundary", ui.suggestionView.left >= ui.root.paddingLeft)
                            assertTrue("Suggestion exceeds end boundary", ui.suggestionView.right <= ui.root.width - ui.root.paddingRight)
                            val textParent = ui.text.parent as View
                            assertTrue("Text exceeds start boundary", ui.text.left >= 0)
                            assertTrue("Text exceeds end boundary", ui.text.right <= textParent.width)
                        }
                    }
                }
            }
        }
        instrumentation.runOnMainSync(assertions)
        assertions.get()
    }
}
