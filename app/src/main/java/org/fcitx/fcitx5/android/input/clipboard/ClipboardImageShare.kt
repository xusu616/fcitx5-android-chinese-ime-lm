/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */
package org.fcitx.fcitx5.android.input.clipboard

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri

internal object ClipboardImageShare {
    const val TRANSFER_DOCK_PACKAGE = "com.coloros.smartsidebar"

    data class Image(val uri: Uri, val mimeType: String)

    fun createIntent(images: List<Image>): Intent {
        require(images.isNotEmpty())
        require(images.all { it.mimeType.startsWith("image/") && it.uri.scheme == "content" })
        val mimeTypes = images.map { it.mimeType }.distinct()
        val imageClip = ClipData("Images", mimeTypes.toTypedArray(), ClipData.Item(images.first().uri))
        images.drop(1).forEach { imageClip.addItem(ClipData.Item(it.uri)) }
        return Intent(if (images.size == 1) Intent.ACTION_SEND else Intent.ACTION_SEND_MULTIPLE).apply {
            type = mimeTypes.singleOrNull() ?: "image/*"
            if (images.size == 1) {
                putExtra(Intent.EXTRA_STREAM, images.first().uri)
            } else {
                putParcelableArrayListExtra(Intent.EXTRA_STREAM, ArrayList(images.map { it.uri }))
            }
            clipData = imageClip
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    fun canAddToTransferDock(context: Context): Boolean {
        val intent = Intent(Intent.ACTION_SEND_MULTIPLE).apply {
            type = "image/*"
            setPackage(TRANSFER_DOCK_PACKAGE)
        }
        val activity = context.packageManager.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)
            ?.activityInfo ?: return false
        return activity.exported && (activity.permission == null ||
            context.checkSelfPermission(activity.permission) == PackageManager.PERMISSION_GRANTED)
    }
}
