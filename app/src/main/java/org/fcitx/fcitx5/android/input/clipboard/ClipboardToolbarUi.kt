/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */
package org.fcitx.fcitx5.android.input.clipboard

import android.content.Context
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import androidx.core.view.doOnNextLayout
import androidx.core.view.isVisible
import org.fcitx.fcitx5.android.R
import org.fcitx.fcitx5.android.data.theme.Theme
import org.fcitx.fcitx5.android.input.bar.ui.ToolButton
import splitties.dimensions.dp
import splitties.views.dsl.core.Ui
import splitties.views.dsl.core.add
import splitties.views.dsl.core.horizontalLayout
import splitties.views.dsl.core.lParams
import splitties.views.dsl.core.matchParent
import splitties.views.dsl.core.textView
import splitties.views.dsl.core.wrapContent

internal class ClipboardToolbarUi(override val ctx: Context, theme: Theme) : Ui {
    val deleteAllButton = ToolButton(ctx, R.drawable.ic_baseline_delete_sweep_24, theme).apply {
        contentDescription = ctx.getString(R.string.delete_all)
    }
    val deleteScreenshotSourcesButton = ToolButton(ctx, R.drawable.ic_baseline_delete_24, theme).apply {
        contentDescription = ctx.getString(R.string.delete_screenshot_sources)
    }
    val shareButton = ToolButton(ctx, R.drawable.ic_baseline_share_24, theme).apply {
        contentDescription = ctx.getString(R.string.share_selected_images)
    }
    val transferDockButton = ToolButton(ctx, R.drawable.ic_baseline_move_to_inbox_24, theme).apply {
        contentDescription = ctx.getString(R.string.add_to_transfer_dock)
    }
    val deleteSelectedButton = ToolButton(ctx, R.drawable.ic_delete_selected_images_24, theme).apply {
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

    private val buttons = horizontalLayout {
        gravity = Gravity.CENTER_VERTICAL
        // Keep the delete controls and selection exit at the leading edge on narrow screens.
        add(deleteAllButton, lParams(dp(40), dp(40)))
        add(deleteScreenshotSourcesButton, lParams(dp(40), dp(40)))
        add(deleteSelectedButton, lParams(dp(40), dp(40)))
        add(cancelButton, lParams(dp(40), dp(40)))
        add(selectedCount, lParams(wrapContent, dp(40)))
        add(shareButton, lParams(dp(40), dp(40)))
        add(transferDockButton, lParams(dp(40), dp(40)))
        add(moreButton, lParams(dp(40), dp(40)))
    }

    override val root = HorizontalScrollView(ctx).apply {
        addView(buttons, FrameLayout.LayoutParams(wrapContent, matchParent))
    }

    init {
        updateSelection(active = false, count = 0, transferDockAvailable = false)
    }

    fun updateSelection(active: Boolean, count: Int, transferDockAvailable: Boolean) {
        val modeChanged = cancelButton.isVisible != active
        val hasSelection = count > 0
        selectedCount.text = count.toString()
        selectedCount.contentDescription = ctx.getString(R.string.selected_images_count, count)
        selectedCount.isVisible = active
        deleteSelectedButton.isVisible = active && hasSelection
        cancelButton.isVisible = active
        shareButton.isVisible = active
        shareButton.isEnabled = hasSelection
        shareButton.alpha = if (hasSelection) 1f else 0.4f
        transferDockButton.isVisible = active && transferDockAvailable
        transferDockButton.isEnabled = hasSelection
        transferDockButton.alpha = shareButton.alpha
        moreButton.isVisible = active && count == 1
        if (modeChanged) {
            root.doOnNextLayout {
                root.scrollTo(if (root.layoutDirection == View.LAYOUT_DIRECTION_RTL) buttons.width else 0, 0)
            }
        }
    }
}
