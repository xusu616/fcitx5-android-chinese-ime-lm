/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */
package org.fcitx.fcitx5.android

import org.fcitx.fcitx5.android.data.clipboard.ScreenshotCaptureState
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ScreenshotCaptureStateTest {
    @Test
    fun deletingLatestImageDoesNotExposeEarlierSessionImages() {
        val state = ScreenshotCaptureState(startedAtSeconds = 100, existingIds = listOf(1, 2))
        assertTrue(state.shouldCapture(id = 3, dateAdded = 101, nowSeconds = 101))

        // A collection notification after deleting 3 now returns the previous row.
        assertFalse(state.shouldCapture(id = 2, dateAdded = 100, nowSeconds = 102))
        assertFalse(state.shouldCapture(id = 0, dateAdded = 99, nowSeconds = 102))
        assertTrue(state.shouldCapture(id = 4, dateAdded = 102, nowSeconds = 102))
    }

    @Test
    fun failedReadIsNotRetriedByLaterMediaNotifications() {
        val state = ScreenshotCaptureState(startedAtSeconds = 100, existingIds = emptyList())
        assertTrue(state.shouldCapture(id = 1, dateAdded = 100, nowSeconds = 100))
        // The source disappears before the asynchronous copy can open it.
        repeat(5) {
            assertFalse(state.shouldCapture(id = 1, dateAdded = 100, nowSeconds = 101))
        }
    }

    @Test
    fun batchNotificationsDoNotEvictPreviouslyAttemptedImages() {
        val state = ScreenshotCaptureState(startedAtSeconds = 100, existingIds = emptyList())
        for (id in 1L..2001L) {
            assertTrue(state.shouldCapture(id, dateAdded = 100, nowSeconds = 100))
        }
        for (id in 2001L downTo 1L) {
            assertFalse(state.shouldCapture(id, dateAdded = 100, nowSeconds = 101))
        }
    }

    @Test
    fun restartingObservationDoesNotImportExistingImagesFromTheSameSecond() {
        val state = ScreenshotCaptureState(startedAtSeconds = 100, existingIds = listOf(1))
        assertFalse(state.shouldCapture(id = 1, dateAdded = 100, nowSeconds = 100))
        assertTrue(state.shouldCapture(id = 2, dateAdded = 100, nowSeconds = 100))
    }

    @Test
    fun delayedReadyImagesCanArriveOutOfOrder() {
        val state = ScreenshotCaptureState(startedAtSeconds = 100, existingIds = emptyList())
        assertTrue(state.shouldCapture(id = 2, dateAdded = 102, nowSeconds = 102))
        assertTrue(state.shouldCapture(id = 1, dateAdded = 101, nowSeconds = 103))
        assertFalse(state.shouldCapture(id = 2, dateAdded = 102, nowSeconds = 103))
    }

    @Test
    fun onlyRecentImagesWithNonFutureTimestampsAreCaptured() {
        val state = ScreenshotCaptureState(startedAtSeconds = 100, existingIds = emptyList())
        assertFalse(state.shouldCapture(id = 1, dateAdded = 100, nowSeconds = 116))
        assertFalse(state.shouldCapture(id = 2, dateAdded = 117, nowSeconds = 116))
        assertTrue(state.shouldCapture(id = 3, dateAdded = 101, nowSeconds = 116))
    }
}
