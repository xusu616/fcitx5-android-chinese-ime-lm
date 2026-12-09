/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2021-2023 Fcitx5 for Android Contributors
 */
package org.fcitx.fcitx5.android.input.clipboard

import android.content.Context
import android.view.View
import android.view.Gravity
import android.widget.ViewAnimator
import androidx.transition.Fade
import androidx.transition.TransitionManager
import org.fcitx.fcitx5.android.R
import org.fcitx.fcitx5.android.data.prefs.AppPrefs
import org.fcitx.fcitx5.android.data.theme.Theme
import org.fcitx.fcitx5.android.data.theme.ThemeManager
import org.fcitx.fcitx5.android.input.bar.ui.ToolButton
import splitties.dimensions.dp
import splitties.views.backgroundColor
import splitties.views.dsl.coordinatorlayout.coordinatorLayout
import splitties.views.dsl.coordinatorlayout.defaultLParams
import splitties.views.dsl.core.Ui
import splitties.views.dsl.core.add
import splitties.views.dsl.core.horizontalLayout
import splitties.views.dsl.core.lParams
import splitties.views.dsl.core.matchParent
import splitties.views.dsl.core.view
import splitties.views.dsl.core.textView
import splitties.views.dsl.core.wrapContent
import splitties.views.dsl.recyclerview.recyclerView
import timber.log.Timber

class ClipboardUi(override val ctx: Context, private val theme: Theme) : Ui {

    val recyclerView = recyclerView {
        addItemDecoration(SpacesItemDecoration(dp(4)))
    }

    val enableUi = ClipboardInstructionUi.Enable(ctx, theme)

    val emptyUi = ClipboardInstructionUi.Empty(ctx, theme)

    val viewAnimator =  view(::ViewAnimator) {
        add(recyclerView, lParams(matchParent, matchParent))
        add(emptyUi.root, lParams(matchParent, matchParent))
        add(enableUi.root, lParams(matchParent, matchParent))
    }

    private val keyBorder by ThemeManager.prefs.keyBorder
    private val disableAnimation by AppPrefs.getInstance().advanced.disableAnimation

    override val root = coordinatorLayout {
        if (!keyBorder) {
            backgroundColor = theme.barColor
        }
        add(viewAnimator, defaultLParams(matchParent, matchParent))
    }

    val deleteAllButton = ToolButton(ctx, R.drawable.ic_baseline_delete_sweep_24, theme).apply {
        contentDescription = ctx.getString(R.string.delete_all)
    }

    val deleteScreenshotSourcesButton = ToolButton(ctx, R.drawable.ic_baseline_delete_24, theme).apply {
        contentDescription = ctx.getString(R.string.delete_screenshot_sources)
    }

    val shareImagesButton = ToolButton(ctx, R.drawable.ic_baseline_share_24, theme).apply {
        contentDescription = ctx.getString(R.string.share_selected_images)
    }

    val transferDockButton = ToolButton(ctx, R.drawable.ic_baseline_move_to_inbox_24, theme).apply {
        contentDescription = ctx.getString(R.string.add_to_transfer_dock)
    }

    val moreImageActionsButton = ToolButton(ctx, R.drawable.ic_baseline_more_vert_24, theme).apply {
        contentDescription = ctx.getString(R.string.more_image_actions)
    }

    val cancelImageSelectionButton = ToolButton(ctx, R.drawable.ic_baseline_close_24, theme).apply {
        contentDescription = ctx.getString(R.string.close_image_selection)
    }

    private val selectedCount = textView {
        gravity = Gravity.CENTER
        setTextColor(theme.altKeyTextColor)
        textSize = 12f
        setPadding(dp(4), 0, dp(4), 0)
    }

    private val normalTools = horizontalLayout {
        add(deleteAllButton, lParams(dp(40), dp(40)))
        add(deleteScreenshotSourcesButton, lParams(dp(40), dp(40)))
    }

    private val selectionTools = horizontalLayout {
        visibility = View.GONE
        add(selectedCount, lParams(wrapContent, dp(40)))
        add(shareImagesButton, lParams(dp(40), dp(40)))
        add(transferDockButton, lParams(dp(40), dp(40)))
        add(moreImageActionsButton, lParams(dp(40), dp(40)))
        add(cancelImageSelectionButton, lParams(dp(40), dp(40)))
    }

    val extension = horizontalLayout {
        add(normalTools, lParams(wrapContent, dp(40)))
        add(selectionTools, lParams(wrapContent, dp(40)))
    }

    fun updateImageSelection(active: Boolean, count: Int, transferDockAvailable: Boolean) {
        normalTools.visibility = if (active) View.GONE else View.VISIBLE
        selectionTools.visibility = if (active) View.VISIBLE else View.GONE
        selectedCount.text = count.toString()
        selectedCount.contentDescription = ctx.getString(R.string.selected_images_count, count)
        shareImagesButton.isEnabled = count > 0
        shareImagesButton.alpha = if (count > 0) 1f else 0.4f
        transferDockButton.isEnabled = count > 0
        transferDockButton.alpha = shareImagesButton.alpha
        transferDockButton.visibility = if (transferDockAvailable) View.VISIBLE else View.GONE
        moreImageActionsButton.visibility = if (count == 1) View.VISIBLE else View.GONE
    }

    private fun setDeleteButtonShown(enabled: Boolean) {
        deleteAllButton.visibility = if (enabled) View.VISIBLE else View.INVISIBLE
        deleteScreenshotSourcesButton.visibility = deleteAllButton.visibility
    }

    fun switchUiByState(state: ClipboardStateMachine.State) {
        Timber.d("Switch clipboard to $state")
        if (!disableAnimation)
            TransitionManager.beginDelayedTransition(root, Fade().apply { duration = 100L })
        when (state) {
            ClipboardStateMachine.State.Normal -> {
                viewAnimator.displayedChild = 0
                setDeleteButtonShown(true)
            }
            ClipboardStateMachine.State.AddMore -> {
                viewAnimator.displayedChild = 1
                setDeleteButtonShown(false)
            }
            ClipboardStateMachine.State.EnableListening -> {
                viewAnimator.displayedChild = 2
                setDeleteButtonShown(false)
            }
        }
    }
}
