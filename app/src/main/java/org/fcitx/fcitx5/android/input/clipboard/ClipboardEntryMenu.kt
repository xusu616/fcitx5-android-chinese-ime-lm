/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2021-2026 Fcitx5 for Android Contributors
 */
package org.fcitx.fcitx5.android.input.clipboard

import android.widget.FrameLayout
import org.fcitx.fcitx5.android.R
import org.fcitx.fcitx5.android.data.clipboard.db.ClipboardEntry

internal class ClipboardEntryMenu {
    enum class Action(val title: Int, val icon: Int) {
        Pin(R.string.pin, R.drawable.ic_baseline_push_pin_24),
        Unpin(R.string.unpin, R.drawable.ic_outline_push_pin_24),
        Copy(R.string.copy, R.drawable.ic_baseline_content_copy_24),
        Edit(R.string.edit, R.drawable.ic_baseline_edit_24),
        Share(R.string.share, R.drawable.ic_baseline_share_24),
        Archive(R.string.archive_to_transfer_dock, R.drawable.ic_baseline_move_to_inbox_24),
        Delete(R.string.delete, R.drawable.ic_baseline_delete_24)
    }

    private val dropdown = ClipboardDropdownMenu()

    fun show(anchor: FrameLayout, entry: ClipboardEntry, onAction: (Action, ClipboardEntry) -> Unit) {
        val context = anchor.context
        val isImage = !entry.imagePath.isNullOrEmpty()
        val actions = buildList {
            add(if (entry.pinned) Action.Unpin else Action.Pin)
            add(Action.Copy)
            if (!isImage) add(Action.Edit)
            add(Action.Share)
            if (isImage && ClipboardImageShare.canAddToTransferDock(context)) add(Action.Archive)
            add(Action.Delete)
        }
        dropdown.show(anchor, actions.map { action ->
            ClipboardDropdownMenu.Item(context.getString(action.title), action.icon) {
                onAction(action, entry)
            }
        })
    }

    fun dismiss() = dropdown.dismiss()
}
