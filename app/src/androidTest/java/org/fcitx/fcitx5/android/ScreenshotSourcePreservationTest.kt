/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */
package org.fcitx.fcitx5.android

import androidx.room.Room
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.runBlocking
import org.fcitx.fcitx5.android.data.clipboard.db.ClipboardDatabase
import org.fcitx.fcitx5.android.data.clipboard.db.ClipboardEntry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ScreenshotSourcePreservationTest {
    @Test
    fun clearingSystemSourcesPreservesClipboardCopiesAndPinnedRecords() = runBlocking {
        // A private in-memory database; no access to the user's clipboard database or photos.
        val database = Room.inMemoryDatabaseBuilder(
            InstrumentationRegistry.getInstrumentation().targetContext,
            ClipboardDatabase::class.java
        ).build()
        try {
            val dao = database.clipboardDao()
            val source = "content://media/external/images/media/123"
            val entry = ClipboardEntry(text = "", imagePath = "/test-copy.png", sourceUri = source, pinned = true)
            val row = dao.insert(entry)
            val pinned = requireNotNull(dao.get(row))
            val second = dao.insert(entry.copy(pinned = false))
            val text = dao.insert(ClipboardEntry(text = "retained text"))
            val deleted = dao.insert(entry.copy(deleted = true))
            assertEquals(setOf(pinned.id, requireNotNull(dao.get(second)).id), dao.imageEntriesWithSource().map { it.id }.toSet())

            dao.clearSourceUriByUri(source)

            assertEquals(pinned.copy(sourceUri = null), dao.get(row))
            val retained = requireNotNull(dao.get(second))
            assertEquals("/test-copy.png", retained.imagePath)
            assertFalse(retained.deleted)
            assertEquals("retained text", dao.get(text)?.text)
            assertTrue(requireNotNull(dao.getAny(deleted.toInt())).deleted)
            assertEquals(3, dao.itemCount())
        } finally {
            database.close()
        }
    }
}
