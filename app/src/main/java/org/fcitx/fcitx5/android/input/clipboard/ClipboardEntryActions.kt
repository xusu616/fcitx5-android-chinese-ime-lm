/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2021-2026 Fcitx5 for Android Contributors
 */
package org.fcitx.fcitx5.android.input.clipboard

import android.annotation.SuppressLint
import android.content.ClipData
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.core.content.FileProvider
import androidx.core.view.updateLayoutParams
import androidx.lifecycle.lifecycleScope
import com.google.android.material.snackbar.BaseTransientBottomBar.BaseCallback
import com.google.android.material.snackbar.Snackbar
import com.google.android.material.snackbar.SnackbarContentLayout
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.withContext
import org.fcitx.fcitx5.android.R
import org.fcitx.fcitx5.android.data.clipboard.ClipboardManager
import org.fcitx.fcitx5.android.data.clipboard.db.ClipboardEntry
import org.fcitx.fcitx5.android.data.theme.Theme
import org.fcitx.fcitx5.android.input.FcitxInputMethodService
import org.fcitx.fcitx5.android.utils.AppUtil
import org.fcitx.fcitx5.android.utils.clipboardManager
import org.fcitx.fcitx5.android.utils.toast
import splitties.dimensions.dp
import splitties.views.dsl.core.withTheme
import timber.log.Timber
import java.io.File

internal class ClipboardEntryActions(
    private val context: Context,
    private val service: FcitxInputMethodService,
    private val theme: Theme,
    private val root: View,
    private val onDeleted: (Int) -> Unit = {}
) {
    private val snackbarContext by lazy {
        context.withTheme(R.style.InputViewSnackbarTheme)
    }
    private var snackbarInstance: Snackbar? = null
    private val pendingDeleteIds = arrayListOf<Int>()
    private var pendingImageShare: Job? = null

    fun perform(action: ClipboardEntryMenu.Action, entry: ClipboardEntry) {
        when (action) {
            ClipboardEntryMenu.Action.Pin -> pin(entry.id)
            ClipboardEntryMenu.Action.Unpin -> unpin(entry.id)
            ClipboardEntryMenu.Action.Copy -> copy(entry)
            ClipboardEntryMenu.Action.Edit -> edit(entry.id)
            ClipboardEntryMenu.Action.Share -> share(entry)
            ClipboardEntryMenu.Action.Archive -> shareImages(listOf(entry.id), toTransferDock = true)
            ClipboardEntryMenu.Action.Delete -> delete(entry.id)
        }
    }

    fun pin(id: Int) {
        service.lifecycleScope.launch { ClipboardManager.pin(id) }
    }

    fun unpin(id: Int) {
        service.lifecycleScope.launch { ClipboardManager.unpin(id) }
    }

    fun edit(id: Int) {
        AppUtil.launchClipboardEdit(context, id)
    }

    fun copy(entry: ClipboardEntry) {
        if (!entry.imagePath.isNullOrEmpty()) {
            try {
                val file = File(entry.imagePath)
                val uri = FileProvider.getUriForFile(
                    context, "${context.packageName}.clipboard.fileprovider", file
                )
                val clipData = ClipData.newUri(context.contentResolver, "Image", uri)
                context.clipboardManager.setPrimaryClip(clipData)
                context.toast(R.string.copied_to_clipboard)
            } catch (e: Exception) {
                Timber.w(e, "Failed to copy image to clipboard")
            }
        } else {
            val clipData = ClipData.newPlainText(null, entry.text)
            context.clipboardManager.setPrimaryClip(clipData)
            context.toast(R.string.copied_to_clipboard)
        }
    }

    fun share(entry: ClipboardEntry) {
        val target = if (!entry.imagePath.isNullOrEmpty()) {
            prepareImageShare(listOf(entry)) ?: run {
                context.toast(R.string.clipboard_images_unavailable)
                return
            }
        } else {
            Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, entry.text)
            }
        }
        launchShare(target, toTransferDock = false)
    }

    fun shareImages(ids: List<Int>, toTransferDock: Boolean): Job {
        pendingImageShare?.cancel()
        return service.lifecycleScope.launch {
            val target = withContext(Dispatchers.IO) {
                val entries = ArrayList<ClipboardEntry>(ids.size)
                for (id in ids) {
                    entries.add(ClipboardManager.get(id) ?: return@withContext null)
                }
                prepareImageShare(entries)
            }
            if (target == null) {
                context.toast(R.string.clipboard_images_unavailable)
                return@launch
            }
            launchShare(target, toTransferDock)
        }.also { pendingImageShare = it }
    }

    private fun prepareImageShare(entries: List<ClipboardEntry>): Intent? {
        val images = ArrayList<ClipboardImageShare.Image>(entries.size)
        for (entry in entries) {
            val path = entry.imagePath ?: return null
            val file = File(path)
            if (!file.isFile || file.length() == 0L) return null
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.clipboard.fileprovider", file)
            val mimeType = entry.type.takeIf { it.startsWith("image/") }
                ?: context.contentResolver.getType(uri)?.takeIf { it.startsWith("image/") }
                ?: return null
            images.add(ClipboardImageShare.Image(uri, mimeType))
        }
        return ClipboardImageShare.createIntent(images)
    }

    private fun launchShare(target: Intent, toTransferDock: Boolean) {
        val outgoing = if (toTransferDock) {
            Intent(target).setPackage(ClipboardImageShare.TRANSFER_DOCK_PACKAGE)
        } else {
            Intent.createChooser(target, null)
        }.apply {
            clipData = target.clipData
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or (target.flags and Intent.FLAG_GRANT_READ_URI_PERMISSION))
        }
        try {
            service.startActivity(outgoing)
        } catch (e: ActivityNotFoundException) {
            context.toast(if (toTransferDock) R.string.transfer_dock_unavailable else R.string.clipboard_image_share_failed)
        } catch (e: SecurityException) {
            Timber.w(e, "Image share target denied access")
            context.toast(R.string.clipboard_image_share_failed)
        }
    }

    fun delete(id: Int) {
        service.lifecycleScope.launch {
            ClipboardManager.delete(id)
            onDeleted(id)
            showUndoSnackbar(id)
        }
    }

    fun deleteImages(ids: IntArray) {
        service.lifecycleScope.launch {
            val deletedIds = ClipboardManager.deleteImages(ids)
            if (deletedIds.isEmpty()) {
                context.toast(R.string.clipboard_images_unavailable)
            } else {
                deletedIds.forEach(onDeleted)
                showUndoSnackbar(*deletedIds)
            }
        }
    }

    @SuppressLint("RestrictedApi")
    fun showUndoSnackbar(vararg ids: Int) {
        ids.forEach { pendingDeleteIds.add(it) }
        val text = context.resources.getString(R.string.num_items_deleted, pendingDeleteIds.size)
        snackbarInstance = Snackbar.make(snackbarContext, root, text, Snackbar.LENGTH_LONG)
            .setBackgroundTint(theme.popupBackgroundColor)
            .setTextColor(theme.popupTextColor)
            .setActionTextColor(theme.genericActiveBackgroundColor)
            .setAction(R.string.undo) {
                service.lifecycleScope.launch {
                    ClipboardManager.undoDelete(*pendingDeleteIds.toIntArray())
                    pendingDeleteIds.clear()
                }
            }
            .addCallback(object : Snackbar.Callback() {
                override fun onDismissed(transientBottomBar: Snackbar, event: Int) {
                    if (snackbarInstance === transientBottomBar) {
                        snackbarInstance = null
                    }
                    when (event) {
                        BaseCallback.DISMISS_EVENT_SWIPE,
                        BaseCallback.DISMISS_EVENT_MANUAL,
                        BaseCallback.DISMISS_EVENT_TIMEOUT -> {
                            service.lifecycleScope.launch {
                                ClipboardManager.realDelete()
                                pendingDeleteIds.clear()
                            }
                        }
                        BaseCallback.DISMISS_EVENT_ACTION,
                        BaseCallback.DISMISS_EVENT_CONSECUTIVE -> {}
                    }
                }
            }).apply {
                val horizontalMargin = snackbarContext.dp(24)
                val verticalMargin = snackbarContext.dp(16)
                view.updateLayoutParams<ViewGroup.MarginLayoutParams> {
                    leftMargin = horizontalMargin
                    rightMargin = horizontalMargin
                    bottomMargin = verticalMargin
                }
                ((view as FrameLayout).getChildAt(0) as SnackbarContentLayout).apply {
                    messageView.letterSpacing = 0f
                    actionView.letterSpacing = 0f
                }
                show()
            }
    }

    fun dismiss() {
        pendingImageShare?.cancel()
        pendingImageShare = null
        snackbarInstance?.dismiss()
    }
}
