/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */
package org.fcitx.fcitx5.android.input.clipboard

import android.content.Context
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import org.fcitx.fcitx5.android.R
import org.fcitx.fcitx5.android.data.theme.Theme
import org.fcitx.fcitx5.android.input.bar.ui.ToolButton
import splitties.dimensions.dp
import splitties.views.backgroundColor
import splitties.views.dsl.core.Ui
import splitties.views.dsl.core.add
import splitties.views.dsl.core.horizontalLayout
import splitties.views.dsl.core.lParams
import splitties.views.dsl.core.textView

class ClipboardImageSelectionUi(override val ctx: Context, theme: Theme) : Ui {
    val shareButton = ToolButton(ctx, R.drawable.ic_baseline_share_24, theme).apply {
        contentDescription = ctx.getString(R.string.share_selected_images)
    }
    val transferDockButton = ToolButton(ctx, R.drawable.ic_baseline_move_to_inbox_24, theme).apply {
        contentDescription = ctx.getString(R.string.add_to_transfer_dock)
    }
    val deleteButton = ToolButton(ctx, R.drawable.ic_delete_selected_images_24, theme).apply {
        contentDescription = ctx.getString(R.string.delete_selected_images)
    }
    val moreButton = ToolButton(ctx, R.drawable.ic_baseline_more_vert_24, theme).apply {
        contentDescription = ctx.getString(R.string.more_image_actions)
    }
    val cancelButton = ToolButton(ctx, R.drawable.ic_baseline_close_24, theme).apply {
        contentDescription = ctx.getString(R.string.close_image_selection)
    }
    private val selectedCount = textView {
        gravity = Gravity.CENTER
        setTextColor(theme.altKeyTextColor)
        textSize = 12f
        isSingleLine = true
        setPadding(dp(4), 0, dp(4), 0)
    }

    override val root = horizontalLayout {
        visibility = View.INVISIBLE
        gravity = Gravity.CENTER_VERTICAL
        backgroundColor = theme.barColor
        addView(selectedCount, LinearLayout.LayoutParams(0, dp(40), 1f))
        add(shareButton, lParams(dp(40), dp(40)))
        add(transferDockButton, lParams(dp(40), dp(40)))
        add(deleteButton, lParams(dp(40), dp(40)))
        add(moreButton, lParams(dp(40), dp(40)))
        add(cancelButton, lParams(dp(40), dp(40)))
    }

    fun update(active: Boolean, count: Int, transferDockAvailable: Boolean) {
        root.visibility = if (active) View.VISIBLE else View.INVISIBLE
        selectedCount.text = count.toString()
        selectedCount.contentDescription = ctx.getString(R.string.selected_images_count, count)
        for (button in listOf(shareButton, transferDockButton, deleteButton)) {
            button.isEnabled = count > 0
            button.alpha = if (count > 0) 1f else 0.4f
        }
        transferDockButton.visibility = if (transferDockAvailable) View.VISIBLE else View.GONE
        moreButton.visibility = if (count == 1) View.VISIBLE else View.GONE
    }
}
