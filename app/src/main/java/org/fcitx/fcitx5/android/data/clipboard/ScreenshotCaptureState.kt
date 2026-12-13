/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */
package org.fcitx.fcitx5.android.data.clipboard

internal class ScreenshotCaptureState(
    val startedAtSeconds: Long,
    existingIds: Collection<Long>
) {
    // Keep attempted IDs for this observer's lifetime, including failed reads.
    // Evicting by count lets a later collection notification import an old image again.
    private val handledIds = existingIds.toMutableSet()

    fun shouldCapture(id: Long, dateAdded: Long, nowSeconds: Long): Boolean {
        if (dateAdded < startedAtSeconds || nowSeconds - dateAdded !in 0L..MAX_AGE_SECONDS) {
            return false
        }
        return handledIds.add(id)
    }

    companion object {
        const val MAX_AGE_SECONDS = 15L
    }
}
