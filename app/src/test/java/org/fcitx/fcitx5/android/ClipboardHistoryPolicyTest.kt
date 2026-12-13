/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */
package org.fcitx.fcitx5.android

import org.fcitx.fcitx5.android.data.clipboard.ClipboardHistoryPolicy
import org.fcitx.fcitx5.android.data.clipboard.db.ClipboardEntry
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ClipboardHistoryPolicyTest {
    @Test
    fun delayedScreenshotDoesNotReplaceNewerTextOrAPendingClipboardUpdate() {
        assertFalse(ClipboardHistoryPolicy.canPromoteScreenshot(1000, 2000, 2000))
        assertFalse(ClipboardHistoryPolicy.canPromoteScreenshot(1000, null, 2000))
        assertFalse(ClipboardHistoryPolicy.canPromoteScreenshot(1000, 2000, 500))
        assertTrue(ClipboardHistoryPolicy.canPromoteScreenshot(3000, 2000, 2000))
        assertTrue(ClipboardHistoryPolicy.canPromoteScreenshot(1000, null, -1))
    }

    @Test
    fun delayedImageCannotEvictNewerTextAtTheHistoryLimit() {
        val text = ClipboardEntry(id = 1, text = "newer text", timestamp = 2000)
        val delayedImage = ClipboardEntry(id = 2, text = "", imagePath = "/copy.png", timestamp = 1000)
        assertArrayEquals(intArrayOf(2), ClipboardHistoryPolicy.outdatedIds(listOf(text, delayedImage), 1))
    }

    @Test
    fun simultaneousImagesPruneExactlyTheExcessWithoutDeletingNewerText() {
        val entries = listOf(
            ClipboardEntry(id = 1, text = "newer text", timestamp = 2000),
            ClipboardEntry(id = 3, text = "", imagePath = "/third.png", timestamp = 1000),
            ClipboardEntry(id = 2, text = "", imagePath = "/second.png", timestamp = 1000)
        )
        assertArrayEquals(intArrayOf(2), ClipboardHistoryPolicy.outdatedIds(entries, 2))
        assertArrayEquals(intArrayOf(2, 3), ClipboardHistoryPolicy.outdatedIds(entries, 1))
    }

    @Test
    fun zeroHistoryLimitDeletesAllUnpinnedEntriesAndLargerLimitKeepsThem() {
        val entries = listOf(ClipboardEntry(id = 1, text = "text", timestamp = 1000))
        assertArrayEquals(intArrayOf(1), ClipboardHistoryPolicy.outdatedIds(entries, 0))
        assertArrayEquals(intArrayOf(), ClipboardHistoryPolicy.outdatedIds(entries, 1))
        assertArrayEquals(intArrayOf(), ClipboardHistoryPolicy.outdatedIds(entries, Int.MAX_VALUE))
    }
}
