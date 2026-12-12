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
import splitties.views.dsl.recyclerview.recyclerView
import timber.log.Timber

class ClipboardUi(override val ctx: Context, private val theme: Theme) : Ui {

    val recyclerView = recyclerView {
        addItemDecoration(SpacesItemDecoration(dp(4)))
        // Keep the viewport and scroll geometry fixed when the floating selection bar appears.
        setPadding(0, 0, 0, dp(40))
        clipToPadding = false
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

    val deleteAllButton = ToolButton(ctx, R.drawable.ic_baseline_delete_sweep_24, theme).apply {
        contentDescription = ctx.getString(R.string.delete_all)
    }

    val deleteScreenshotSourcesButton = ToolButton(ctx, R.drawable.ic_baseline_delete_24, theme).apply {
        contentDescription = ctx.getString(R.string.delete_screenshot_sources)
    }

    val imageSelectionUi = ClipboardImageSelectionUi(ctx, theme)
    val shareImagesButton get() = imageSelectionUi.shareButton
    val transferDockButton get() = imageSelectionUi.transferDockButton
    val deleteSelectedImagesButton get() = imageSelectionUi.deleteButton
    val moreImageActionsButton get() = imageSelectionUi.moreButton
    val cancelImageSelectionButton get() = imageSelectionUi.cancelButton

    val extension = horizontalLayout {
        add(deleteAllButton, lParams(dp(40), dp(40)))
        add(deleteScreenshotSourcesButton, lParams(dp(40), dp(40)))
    }

    override val root = coordinatorLayout {
        if (!keyBorder) backgroundColor = theme.barColor
        add(viewAnimator, defaultLParams(matchParent, matchParent))
        add(imageSelectionUi.root, defaultLParams(matchParent, dp(40)).apply {
            gravity = Gravity.BOTTOM
        })
    }

    fun updateImageSelection(active: Boolean, count: Int, transferDockAvailable: Boolean) {
        imageSelectionUi.update(active, count, transferDockAvailable)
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
