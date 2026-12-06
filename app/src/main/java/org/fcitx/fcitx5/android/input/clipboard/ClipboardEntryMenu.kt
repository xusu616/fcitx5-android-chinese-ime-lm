/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2021-2026 Fcitx5 for Android Contributors
 */
package org.fcitx.fcitx5.android.input.clipboard

import android.view.View
import android.widget.FrameLayout
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import org.fcitx.fcitx5.android.R
import org.fcitx.fcitx5.android.data.clipboard.db.ClipboardEntry
import org.fcitx.fcitx5.android.data.theme.Theme

internal class ClipboardEntryMenu {

    enum class Action(val title: Int, val icon: Int) {
        Pin(R.string.pin, R.drawable.ic_baseline_push_pin_24),
        Unpin(R.string.unpin, R.drawable.ic_outline_push_pin_24),
        Copy(R.string.copy, R.drawable.ic_baseline_content_copy_24),
        Edit(R.string.edit, R.drawable.ic_baseline_edit_24),
        Share(R.string.share, R.drawable.ic_baseline_share_24),
        Delete(R.string.delete, R.drawable.ic_baseline_delete_24)
    }

    private var menuHost: ComposeView? = null
    private var popupAnchor: FrameLayout? = null
    private var expanded by mutableStateOf(false)

    private val anchorLayoutListener = View.OnLayoutChangeListener {
        _, left, top, right, bottom, oldLeft, oldTop, oldRight, oldBottom ->
        if (right - left != oldRight - oldLeft || bottom - top != oldBottom - oldTop) {
            menuHost?.layoutParams = FrameLayout.LayoutParams(right - left, bottom - top)
        }
    }

    private val anchorAttachListener = object : View.OnAttachStateChangeListener {
        override fun onViewAttachedToWindow(view: View) {}

        override fun onViewDetachedFromWindow(view: View) {
            if (view === popupAnchor) dismiss()
        }
    }

    fun show(
        anchor: FrameLayout,
        entry: ClipboardEntry,
        theme: Theme,
        onAction: (Action, ClipboardEntry) -> Unit
    ) {
        dismiss()
        val actions = buildList {
            add(if (entry.pinned) Action.Unpin else Action.Pin)
            add(Action.Copy)
            if (entry.imagePath.isNullOrEmpty()) add(Action.Edit)
            add(Action.Share)
            add(Action.Delete)
        }
        val host = ComposeView(anchor.context).apply { id = View.generateViewId() }
        menuHost = host
        popupAnchor = anchor
        anchor.addOnAttachStateChangeListener(anchorAttachListener)
        anchor.addOnLayoutChangeListener(anchorLayoutListener)
        expanded = true
        host.setContent {
            val colors = if (isSystemInDarkTheme()) darkColorScheme() else lightColorScheme()
            MaterialTheme(
                colorScheme = colors.copy(
                    surface = Color(theme.popupBackgroundColor),
                    onSurface = Color(theme.popupTextColor),
                    onSurfaceVariant = Color(theme.popupTextColor)
                )
            ) {
                // Match the real anchor bounds, including when its parent scrolls.
                Box(Modifier.fillMaxSize()) {
                    DropdownMenu(
                        expanded = expanded,
                        onDismissRequest = { expanded = false },
                        shape = RoundedCornerShape(12.dp),
                        containerColor = Color(theme.popupBackgroundColor),
                        tonalElevation = 0.dp
                    ) {
                        DisposableEffect(Unit) {
                            onDispose {
                                // Retain the host until the exit animation finishes.
                                host.post {
                                    if (menuHost === host) dismiss()
                                }
                            }
                        }
                        actions.forEach { action ->
                            DropdownMenuItem(
                                text = { Text(stringResource(action.title)) },
                                leadingIcon = {
                                    Icon(painterResource(action.icon), contentDescription = null)
                                },
                                enabled = expanded,
                                onClick = {
                                    expanded = false
                                    onAction(action, entry)
                                }
                            )
                        }
                    }
                }
            }
        }
        // MATCH_PARENT plus fillMaxSize can enlarge a wrap-content clipboard card
        // during measurement. A long-pressed anchor already has its final bounds.
        anchor.addView(host, FrameLayout.LayoutParams(anchor.width, anchor.height))
    }

    fun dismiss() {
        val host = menuHost
        val anchor = popupAnchor
        menuHost = null
        popupAnchor = null
        expanded = false
        anchor?.removeOnAttachStateChangeListener(anchorAttachListener)
        anchor?.removeOnLayoutChangeListener(anchorLayoutListener)
        if (host != null) {
            host.disposeComposition()
            anchor?.removeView(host)
        }
    }
}
