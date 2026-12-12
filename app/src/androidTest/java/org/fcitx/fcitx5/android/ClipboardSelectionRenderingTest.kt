/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */
package org.fcitx.fcitx5.android

import android.view.View
import android.widget.CheckBox
import android.widget.FrameLayout
import androidx.core.view.children
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.paging.PagingData
import androidx.recyclerview.widget.RecyclerView
import androidx.test.platform.app.InstrumentationRegistry
import org.fcitx.fcitx5.android.data.clipboard.db.ClipboardEntry
import org.fcitx.fcitx5.android.data.theme.ThemePreset
import org.fcitx.fcitx5.android.input.clipboard.ClipboardAdapter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.CountDownLatch
import java.util.concurrent.FutureTask
import java.util.concurrent.TimeUnit

class ClipboardSelectionRenderingTest {
    private class Owner : LifecycleOwner {
        override val lifecycle = LifecycleRegistry(this)
    }

    private fun onMain(block: () -> Unit) {
        val task = FutureTask { block() }
        InstrumentationRegistry.getInstrumentation().runOnMainSync(task)
        task.get()
    }

    @Test
    fun checkingImagesDoesNotNotifyRebindTheListOrResizeImageCards() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        lateinit var adapter: ClipboardAdapter
        lateinit var owner: Owner
        val loaded = CountDownLatch(1)
        var changes = 0
        var pastes = 0
        onMain {
            owner = Owner().apply { lifecycle.currentState = Lifecycle.State.RESUMED }
            adapter = object : ClipboardAdapter(ThemePreset.PixelLight, 12f, false) {
                override fun onPaste(entry: ClipboardEntry) { pastes++ }
                override fun onPin(id: Int) {}
                override fun onUnpin(id: Int) {}
                override fun onEdit(id: Int) {}
                override fun onShare(entry: ClipboardEntry) {}
                override fun onDelete(id: Int) {}
            }
            adapter.registerAdapterDataObserver(object : RecyclerView.AdapterDataObserver() {
                override fun onItemRangeInserted(positionStart: Int, itemCount: Int) {
                    if (adapter.itemCount == 3) loaded.countDown()
                }
                override fun onItemRangeChanged(positionStart: Int, itemCount: Int) { changes++ }
                override fun onChanged() { changes++ }
            })
            adapter.submitData(owner.lifecycle, PagingData.from(listOf(
                ClipboardEntry(id = 42, text = "", type = "image/png",
                    imagePath = context.filesDir.resolve("absent-first-image.png").path),
                ClipboardEntry(id = 7, text = "", type = "image/png",
                    imagePath = context.filesDir.resolve("absent-second-image.png").path),
                ClipboardEntry(id = 100, text = "Text stays inactive during image selection")
            )))
        }
        try {
            assertTrue("Paging did not present test rows", loaded.await(10, TimeUnit.SECONDS))
            onMain {
                val holders = List(3) { position ->
                    adapter.onCreateViewHolder(FrameLayout(context), 0).also {
                        adapter.onBindViewHolder(it, position)
                        adapter.onViewAttachedToWindow(it)
                    }
                }
                val first = holders[0].entryUi
                first.root.measure(View.MeasureSpec.makeMeasureSpec(300, View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec(400, View.MeasureSpec.AT_MOST))
                first.root.layout(0, 0, first.root.measuredWidth, first.root.measuredHeight)
                val height = first.root.height
                val checkbox = first.layout.children.filterIsInstance<CheckBox>().single()
                assertEquals(View.INVISIBLE, checkbox.visibility)
                changes = 0

                first.root.performLongClick()
                holders[1].entryUi.root.performClick()
                holders[2].entryUi.root.performClick()

                assertEquals(listOf(42, 7), adapter.selectedImageIds)
                assertEquals(0, pastes)
                assertEquals(0, changes)
                assertEquals(View.VISIBLE, checkbox.visibility)
                assertTrue(checkbox.isChecked)
                assertFalse(first.root.isLayoutRequested)
                assertEquals(height, first.root.height)
                assertFalse(holders[2].entryUi.root.isEnabled)

                adapter.cancelImageSelection()
                assertEquals(0, changes)
                assertEquals(View.INVISIBLE, checkbox.visibility)
                holders.forEach { adapter.onViewDetachedFromWindow(it) }
            }
        } finally {
            onMain {
                adapter.onDetached()
                owner.lifecycle.currentState = Lifecycle.State.DESTROYED
            }
        }
    }
}
