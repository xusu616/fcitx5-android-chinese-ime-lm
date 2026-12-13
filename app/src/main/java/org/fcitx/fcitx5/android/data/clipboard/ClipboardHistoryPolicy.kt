/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */
package org.fcitx.fcitx5.android.data.clipboard

import org.fcitx.fcitx5.android.data.clipboard.db.ClipboardEntry

internal object ClipboardHistoryPolicy {
    fun canPromoteScreenshot(capturedAt: Long, lastEntryTimestamp: Long?, lastClipTimestamp: Long): Boolean =
        capturedAt >= lastClipTimestamp && (lastEntryTimestamp == null || capturedAt >= lastEntryTimestamp)

    fun outdatedIds(unpinned: List<ClipboardEntry>, limit: Int): IntArray {
        // Import order can differ from capture/copy order. Equal timestamps still
        // need a stable tie-breaker so pruning removes exactly the excess entries.
        val ordered = unpinned.sortedWith(compareBy<ClipboardEntry> { it.timestamp }.thenBy { it.id })
        val outdated = if (limit <= 0) ordered else ordered.dropLast(limit)
        return outdated.map { it.id }.toIntArray()
    }
}
