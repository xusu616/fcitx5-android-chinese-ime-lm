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

class ClipboardImageDeletionTest {
    @Test
    fun deletingSelectedImagesKeepsTextOtherImagesAndOriginalSourceMetadataAndSupportsUndo() = runBlocking {
        val database = Room.inMemoryDatabaseBuilder(
            InstrumentationRegistry.getInstrumentation().targetContext, ClipboardDatabase::class.java
        ).build()
        try {
            val dao = database.clipboardDao()
            val image = ClipboardEntry(text = "", type = "image/png", imagePath = "/test-copy.png",
                sourceUri = "content://media/external/images/media/123")
            val first = dao.insert(image).toInt()
            val pinned = dao.insert(image.copy(pinned = true)).toInt()
            val untouched = dao.insert(image).toInt()
            val text = dao.insert(ClipboardEntry(text = "Keep this text")).toInt()
            val oldDeleted = dao.insert(image.copy(deleted = true)).toInt()

            val deleted = dao.deleteImages(intArrayOf(first, pinned, text, oldDeleted, Int.MAX_VALUE))
            assertEquals(setOf(first, pinned), deleted.toSet())
            assertEquals(2, dao.itemCount())
            assertEquals(image.sourceUri, dao.getAny(first)?.sourceUri)
            assertEquals(image.imagePath, dao.getAny(first)?.imagePath)
            assertFalse(requireNotNull(dao.get(text)).deleted)
            assertFalse(requireNotNull(dao.get(untouched)).deleted)
            assertTrue(requireNotNull(dao.getAny(pinned)).pinned)

            dao.undoDelete(*deleted)
            assertEquals(4, dao.itemCount())
            assertTrue(requireNotNull(dao.get(pinned)).pinned)
            assertTrue(requireNotNull(dao.getAny(oldDeleted)).deleted)
            assertTrue(dao.deleteImages(intArrayOf()).isEmpty())
        } finally {
            database.close()
        }
    }
}
