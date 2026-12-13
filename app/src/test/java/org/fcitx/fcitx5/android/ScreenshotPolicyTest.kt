/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */
package org.fcitx.fcitx5.android

import org.fcitx.fcitx5.android.data.clipboard.ScreenshotPolicy
import org.fcitx.fcitx5.android.data.clipboard.db.ClipboardEntry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ScreenshotPolicyTest {
    @Test
    fun modernScreenshotDeletionIsBatchedIndependentlyOfMediaManagementGrants() {
        val entries = List(2001) { ClipboardEntry(id = it + 1, text = "") }
        assertEquals(emptyList<List<ClipboardEntry>>(), ScreenshotPolicy.deletionBatches(emptyList(), 36))
        assertEquals(listOf(1), ScreenshotPolicy.deletionBatches(entries.take(1), 36).map { it.size })
        assertEquals(listOf(2000), ScreenshotPolicy.deletionBatches(entries.take(2000), 36).map { it.size })
        val batches = ScreenshotPolicy.deletionBatches(entries, 36)
        assertEquals(listOf(2000, 1), batches.map { it.size })
        assertEquals(entries, batches.flatten())
        assertEquals(listOf(3), ScreenshotPolicy.deletionBatches(entries.take(3), 30).map { it.size })
    }

    @Test
    fun legacyScreenshotDeletionKeepsIndividualRecoveryRequests() {
        val entries = List(3) { ClipboardEntry(id = it + 1, text = "") }
        assertEquals(entries.map { listOf(it) }, ScreenshotPolicy.deletionBatches(entries, 29))
    }


    @Test
    fun confirmedSourceDoesNotBroadenToNewlyCapturedOrReplacedImages() {
        val confirmed = ClipboardEntry(
            id = 7, text = "", imagePath = "/clipboard/copy.png",
            sourceUri = "content://media/external/images/media/123"
        )
        assertTrue(ScreenshotPolicy.isConfirmedSource(confirmed, confirmed))
        assertTrue(ScreenshotPolicy.isConfirmedSource(confirmed, confirmed.copy(pinned = true)))
        assertFalse(ScreenshotPolicy.isConfirmedSource(confirmed, confirmed.copy(id = 8)))
        assertFalse(ScreenshotPolicy.isConfirmedSource(confirmed, confirmed.copy(sourceUri = "content://media/external/images/media/456")))
        assertFalse(ScreenshotPolicy.isConfirmedSource(confirmed, confirmed.copy(imagePath = "/clipboard/replacement.png")))
    }

    @Test
    fun deletedEntriesAndCopiesWithoutAnOriginalAreExcluded() {
        val confirmed = ClipboardEntry(
            id = 7, text = "", imagePath = "/clipboard/copy.png",
            sourceUri = "content://media/external/images/media/123"
        )
        assertFalse(ScreenshotPolicy.isConfirmedSource(confirmed, confirmed.copy(deleted = true)))
        assertFalse(ScreenshotPolicy.isConfirmedSource(confirmed, confirmed.copy(sourceUri = null)))
        assertFalse(ScreenshotPolicy.isConfirmedSource(confirmed, confirmed.copy(imagePath = null)))
        assertFalse(ScreenshotPolicy.isConfirmedSource(confirmed.copy(sourceUri = null), confirmed.copy(sourceUri = null)))
    }

    @Test
    fun strictDeleteTriggersRegardlessOfCommitResultOrAutoDelete() {
        assertTrue(ScreenshotPolicy.shouldDeleteMediaOnPaste(autoDelete = false, strictDelete = true, committed = false))
        assertTrue(ScreenshotPolicy.shouldDeleteMediaOnPaste(autoDelete = false, strictDelete = true, committed = true))
        assertTrue(ScreenshotPolicy.shouldDeleteMediaOnPaste(autoDelete = true, strictDelete = true, committed = false))
        assertTrue(ScreenshotPolicy.shouldDeleteMediaOnPaste(autoDelete = true, strictDelete = true, committed = true))
    }

    @Test
    fun nonStrictFollowsAutoDeleteAndCommitResult() {
        assertFalse(ScreenshotPolicy.shouldDeleteMediaOnPaste(autoDelete = false, strictDelete = false, committed = false))
        assertFalse(ScreenshotPolicy.shouldDeleteMediaOnPaste(autoDelete = false, strictDelete = false, committed = true))
        assertFalse(ScreenshotPolicy.shouldDeleteMediaOnPaste(autoDelete = true, strictDelete = false, committed = false))
        assertTrue(ScreenshotPolicy.shouldDeleteMediaOnPaste(autoDelete = true, strictDelete = false, committed = true))
    }

    @Test
    fun screenshotNameAndPathMatching() {
        assertTrue(ScreenshotPolicy.isScreenshotNameOrPath("Screenshot_20261116.png", "Pictures/"))
        assertTrue(ScreenshotPolicy.isScreenshotNameOrPath("IMG_001.png", "Pictures/Screenshots/"))
        assertTrue(ScreenshotPolicy.isScreenshotNameOrPath("截屏_2026.png", "DCIM/"))
        assertTrue(ScreenshotPolicy.isScreenshotNameOrPath("IMG_002.jpg", "DCIM/截屏/"))
        assertTrue(ScreenshotPolicy.isScreenshotNameOrPath("screencapture_01.png", "Pictures/"))
        assertFalse(ScreenshotPolicy.isScreenshotNameOrPath("IMG_20261116.jpg", "DCIM/Camera/"))
    }

    @Test
    fun cameraDirectoryIsExcludedEvenWhenTheFilenameLooksLikeAScreenshot() {
        assertFalse(ScreenshotPolicy.isScreenshotNameOrPath("Screenshot_20261213.png", "DCIM/Camera/"))
        assertFalse(ScreenshotPolicy.isScreenshotNameOrPath("screencapture_01.jpg", "/storage/emulated/0/DCIM/camera/"))
        assertFalse(ScreenshotPolicy.isScreenshotNameOrPath("截图_01.jpg", "DCIM\\Camera\\"))
        assertTrue(ScreenshotPolicy.isScreenshotNameOrPath("Screenshot_20261213.png", "DCIM/Screenshots/"))
    }

    @Test
    fun mediaStoreAuthorityAndDocumentIdParsing() {
        assertTrue(ScreenshotPolicy.isMediaStoreAuthority("media"))
        assertTrue(ScreenshotPolicy.isMediaStoreAuthority("0@media"))
        assertTrue(ScreenshotPolicy.isMediaStoreAuthority("10@media"))
        assertFalse(ScreenshotPolicy.isMediaStoreAuthority("@media"))
        assertFalse(ScreenshotPolicy.isMediaStoreAuthority("abc@media"))
        assertFalse(ScreenshotPolicy.isMediaStoreAuthority("com.android.systemui.fileprovider"))
        assertFalse(ScreenshotPolicy.isMediaStoreAuthority(null))

        assertEquals(99070L, ScreenshotPolicy.parseMediaDocumentImageId("image:99070"))
        assertNull(ScreenshotPolicy.parseMediaDocumentImageId("video:99070"))
        assertNull(ScreenshotPolicy.parseMediaDocumentImageId("image:abc"))
        assertNull(ScreenshotPolicy.parseMediaDocumentImageId("image:-1"))
        assertNull(ScreenshotPolicy.parseMediaDocumentImageId(null))
    }
}
