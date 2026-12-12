/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */
package org.fcitx.fcitx5.android

import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.view.children
import androidx.test.platform.app.InstrumentationRegistry
import org.fcitx.fcitx5.android.data.theme.ThemePreset
import org.fcitx.fcitx5.android.input.bar.ui.TitleUi
import org.fcitx.fcitx5.android.input.bar.ui.ToolButton
import org.fcitx.fcitx5.android.input.clipboard.ClipboardToolbarUi
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.FutureTask
import kotlin.math.roundToInt

class TitleUiLayoutTest {
    @Test
    fun theClipboardToolbarKeepsDeleteAndExitActionsVisibleWhenSelectionStarts() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val assertions = FutureTask {
            val context = instrumentation.targetContext
            val density = context.resources.displayMetrics.density
            val height = (40 * density).roundToInt()
            for (direction in listOf(View.LAYOUT_DIRECTION_LTR, View.LAYOUT_DIRECTION_RTL)) {
                for (widthDp in listOf(240, 412)) {
                    val toolbar = ClipboardToolbarUi(context, ThemePreset.PixelLight)
                    val ui = TitleUi(context, ThemePreset.PixelLight)
                    ui.root.layoutDirection = direction
                    ui.setTitle("Clipboard")
                    ui.addExtension(toolbar.root, showTitle = true)
                    val width = (widthDp * density).roundToInt()
                    fun layout() {
                        ui.root.measure(View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
                            View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.EXACTLY))
                        ui.root.layout(0, 0, width, height)
                    }
                    layout()
                    assertEquals(View.GONE, toolbar.deleteSelectedButton.visibility)
                    assertEquals(View.VISIBLE, toolbar.deleteAllButton.visibility)
                    assertEquals(View.VISIBLE, toolbar.deleteScreenshotSourcesButton.visibility)

                    toolbar.updateSelection(true, 1, transferDockAvailable = true)
                    layout()
                    val actions = listOf(toolbar.deleteAllButton, toolbar.deleteScreenshotSourcesButton,
                        toolbar.deleteSelectedButton, toolbar.cancelButton)
                    actions.forEach { button ->
                        assertEquals(View.VISIBLE, button.visibility)
                        assertTrue(button.left >= toolbar.root.scrollX)
                        assertTrue(button.right <= toolbar.root.scrollX + toolbar.root.width)
                    }
                    assertEquals(View.VISIBLE, toolbar.moreButton.visibility)
                    if (widthDp == 240) {
                        assertTrue(toolbar.root.canScrollHorizontally(
                            if (direction == View.LAYOUT_DIRECTION_RTL) -1 else 1
                        ))
                    }

                    toolbar.updateSelection(true, 0, transferDockAvailable = true)
                    assertEquals(View.GONE, toolbar.deleteSelectedButton.visibility)
                    assertEquals(View.GONE, toolbar.moreButton.visibility)
                    assertEquals(View.VISIBLE, toolbar.cancelButton.visibility)
                }
            }
        }
        instrumentation.runOnMainSync(assertions)
        assertions.get()
    }

    @Test
    fun aNarrowTitleBarKeepsImageActionsAndBackButtonApartInBothDirections() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val assertions = FutureTask {
            val context = instrumentation.targetContext
            val density = context.resources.displayMetrics.density
            val size = (40 * density).roundToInt()
            for (direction in listOf(View.LAYOUT_DIRECTION_LTR, View.LAYOUT_DIRECTION_RTL)) {
                for (widthDp in listOf(240, 280, 412)) {
                    for (count in listOf(1, 100)) {
                        val ui = TitleUi(context, ThemePreset.PixelLight)
                        ui.root.layoutDirection = direction
                        ui.setTitle("剪贴板 Clipboard selection")
                        val extension = LinearLayout(context).apply {
                            addView(TextView(context).apply {
                                text = count.toString()
                                textSize = 12f
                                val padding = (4 * density).roundToInt()
                                setPadding(padding, 0, padding, 0)
                            }, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, size))
                            repeat(if (count == 1) 4 else 3) {
                                addView(View(context), LinearLayout.LayoutParams(size, size))
                            }
                        }
                        ui.addExtension(extension, showTitle = true)
                        val width = (widthDp * density).roundToInt()
                        fun layout() {
                            ui.root.measure(
                                View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
                                View.MeasureSpec.makeMeasureSpec(size, View.MeasureSpec.EXACTLY)
                            )
                            ui.root.layout(0, 0, width, size)
                        }
                        layout()
                        val back = ui.root.children.filterIsInstance<ToolButton>().single()
                        val title = ui.root.children.filterIsInstance<TextView>().single()
                        assertTrue(extension.left >= 0 && extension.right <= width)
                        if (direction == View.LAYOUT_DIRECTION_LTR) {
                            assertTrue("Actions overlap back button at $widthDp", extension.left >= back.right)
                            assertTrue("Title overlaps actions at $widthDp", title.right <= extension.left)
                        } else {
                            assertTrue("Actions overlap back button at $widthDp RTL", extension.right <= back.left)
                            assertTrue("Title overlaps actions at $widthDp RTL", title.left >= extension.right)
                        }
                        ui.removeExtension()
                        ui.addExtension(extension, showTitle = false)
                        layout()
                        assertEquals(0, extension.left)
                        assertEquals(width, extension.right)
                    }
                }
            }
        }
        instrumentation.runOnMainSync(assertions)
        assertions.get()
    }
}
