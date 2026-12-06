/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */
package org.fcitx.fcitx5.android

import android.content.Context
import androidx.core.content.edit
import androidx.recyclerview.widget.RecyclerView
import androidx.test.platform.app.InstrumentationRegistry
import org.fcitx.fcitx5.android.data.RecentlyUsed
import org.fcitx.fcitx5.android.data.theme.ThemePreset
import org.fcitx.fcitx5.android.input.keyboard.KeyActionListener
import org.fcitx.fcitx5.android.input.picker.DefaultPickerPolicy
import org.fcitx.fcitx5.android.input.picker.PickerData
import org.fcitx.fcitx5.android.input.picker.PickerPageUi
import org.fcitx.fcitx5.android.input.picker.PickerPagesAdapter
import org.fcitx.fcitx5.android.input.popup.PopupActionListener
import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.UUID
import java.util.concurrent.FutureTask

class PickerRecentPageTest {
    @Test
    fun tappingRecentEmojiPersistsUsageWithoutMovingTheVisibleSnapshot() {
        val historyKey = "test-picker-${UUID.randomUUID()}"
        val preferences = FcitxApplication.getInstance().directBootAwareContext
            .getSharedPreferences(RecentlyUsed.PREFERENCE_NAME, Context.MODE_PRIVATE)
        try {
            val assertions = FutureTask {
                val adapter = PickerPagesAdapter(
                    ThemePreset.PixelLight, KeyActionListener { _, _ -> },
                    PopupActionListener { },
                    listOf(PickerData.Category("test") to arrayOf("😀", "😃")),
                    PickerPageUi.Density.Medium, historyKey, false, DefaultPickerPolicy()
                )
                val changedPages = mutableListOf<Int>()
                adapter.registerAdapterDataObserver(object : RecyclerView.AdapterDataObserver() {
                    override fun onItemRangeChanged(positionStart: Int, itemCount: Int) {
                        assertEquals(1, itemCount)
                        changedPages.add(positionStart)
                    }
                })
                adapter.insertRecent("😀")
                adapter.insertRecent("1")
                adapter.insertRecent("１")
                adapter.insertRecent("😃")
                assertEquals(emptyList<Int>(), changedPages)
                adapter.refreshRecent()
                assertEquals(listOf(0), changedPages)
                assertEquals(listOf("😃", "😀"), adapter.recentItems)

                // Repeatedly tapping the second item must keep it at the same position.
                adapter.insertRecent("😀")
                adapter.insertRecent("😀")
                assertEquals(listOf("😃", "😀"), adapter.recentItems)
                assertEquals(listOf(0), changedPages)
                assertEquals(listOf("😀", "😃"), RecentlyUsed(historyKey, 20).items)

                // Leaving and returning refreshes the order once, including cached pages.
                adapter.refreshRecent()
                assertEquals(listOf("😀", "😃"), adapter.recentItems)
                assertEquals(listOf(0, 0), changedPages)
                adapter.refreshRecent()
                adapter.insertRecent("1")
                adapter.insertRecent("１")
                adapter.refreshRecent()
                assertEquals(listOf(0, 0), changedPages)
            }
            InstrumentationRegistry.getInstrumentation().runOnMainSync(assertions)
            assertions.get()
        } finally {
            // Remove only this test's unique key, never the user's Emoji history.
            preferences.edit { remove(historyKey) }
        }
    }
}
