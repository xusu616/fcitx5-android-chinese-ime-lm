/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */
package org.fcitx.fcitx5.android

import android.content.Intent
import android.net.Uri
import androidx.core.content.IntentCompat
import org.fcitx.fcitx5.android.input.clipboard.ClipboardImageShare
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ClipboardImageShareTest {
    private val first = Uri.parse("content://clipboard.test/first.png")
    private val second = Uri.parse("content://clipboard.test/second.png")

    @Test
    fun everyImageIsIncludedInBothStreamsAndGrantedClipDataInSelectionOrder() {
        val intent = ClipboardImageShare.createIntent(listOf(
            ClipboardImageShare.Image(second, "image/png"),
            ClipboardImageShare.Image(first, "image/png")
        ))
        assertEquals(Intent.ACTION_SEND_MULTIPLE, intent.action)
        assertEquals("image/png", intent.type)
        assertEquals(arrayListOf(second, first), IntentCompat.getParcelableArrayListExtra(intent, Intent.EXTRA_STREAM, Uri::class.java))
        assertEquals(2, intent.clipData!!.itemCount)
        assertEquals(second, intent.clipData!!.getItemAt(0).uri)
        assertEquals(first, intent.clipData!!.getItemAt(1).uri)
        assertTrue(intent.flags and Intent.FLAG_GRANT_READ_URI_PERMISSION != 0)
        assertFalse(intent.hasExtra(Intent.EXTRA_TEXT))
    }

    @Test
    fun mixedImageFormatsAdvertiseTheirTypesAndUseTheImageCategory() {
        val intent = ClipboardImageShare.createIntent(listOf(
            ClipboardImageShare.Image(first, "image/png"),
            ClipboardImageShare.Image(Uri.parse("content://clipboard.test/animation.gif"), "image/gif")
        ))
        assertEquals("image/*", intent.type)
        assertTrue(intent.clipData!!.description.hasMimeType("image/png"))
        assertTrue(intent.clipData!!.description.hasMimeType("image/gif"))
    }

    @Test
    fun aSingleImageKeepsTheSingleShareProtocolAndItsReadGrant() {
        val intent = ClipboardImageShare.createIntent(listOf(ClipboardImageShare.Image(first, "image/png")))
        assertEquals(Intent.ACTION_SEND, intent.action)
        assertEquals(first, IntentCompat.getParcelableExtra(intent, Intent.EXTRA_STREAM, Uri::class.java))
        assertEquals(first, intent.clipData!!.getItemAt(0).uri)
        assertTrue(intent.flags and Intent.FLAG_GRANT_READ_URI_PERMISSION != 0)
    }
}
