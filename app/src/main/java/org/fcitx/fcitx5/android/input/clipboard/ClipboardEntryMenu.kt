/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2021-2026 Fcitx5 for Android Contributors
 */
package org.fcitx.fcitx5.android.input.clipboard

import android.view.View
import android.widget.FrameLayout
import android.widget.TextView
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import org.fcitx.fcitx5.android.R
import org.fcitx.fcitx5.android.data.clipboard.db.ClipboardEntry
import splitties.resources.styledColor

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
        onAction: (Action, ClipboardEntry) -> Unit
    ) {
        dismiss()
        val actions = buildList {
            add(if (entry.pinned) Action.Unpin else Action.Pin)
            add(Action.Copy)
            if (entry.imagePath.isNullOrEmpty()) add(Action.Edit)
            add(Action.Share)
            if (!entry.imagePath.isNullOrEmpty() && ClipboardImageShare.canAddToTransferDock(anchor.context)) {
                add(Action.Archive)
            }
            add(Action.Delete)
        }
        val context = anchor.context
        // The old PopupMenu used the input view's DeviceDefault theme, independent
        // of the keyboard wallpaper and its key-preview popup colors.
        val backgroundColor = Color(context.styledColor(android.R.attr.colorBackgroundFloating))
        val iconColor = Color(context.styledColor(android.R.attr.colorControlNormal))
        val appearance = context.obtainStyledAttributes(intArrayOf(android.R.attr.textAppearanceLargePopupMenu))
        val nativeText = TextView(context).apply {
            setTextAppearance(appearance.getResourceId(0, 0))
        }
        appearance.recycle()
        val textColor = Color(nativeText.currentTextColor)
        val host = ComposeView(context).apply { id = View.generateViewId() }
        menuHost = host
        popupAnchor = anchor
        anchor.addOnAttachStateChangeListener(anchorAttachListener)
        anchor.addOnLayoutChangeListener(anchorLayoutListener)
        expanded = true
        host.setContent {
            val colors = if (isSystemInDarkTheme()) darkColorScheme() else lightColorScheme()
            MaterialTheme(
                colorScheme = colors.copy(
                    surface = backgroundColor,
                    onSurface = textColor,
                    onSurfaceVariant = iconColor
                )
            ) {
                // Match the real anchor bounds, including when its parent scrolls.
                Box(Modifier.fillMaxSize()) {
                    DropdownMenu(
                        expanded = expanded,
                        onDismissRequest = { expanded = false },
                        // Matches the native popup_menu_item_layout minimum width.
                        modifier = Modifier.widthIn(min = 196.dp),
                        shape = RoundedCornerShape(12.dp),
                        containerColor = backgroundColor,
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
                                text = {
                                    Text(
                                        stringResource(action.title),
                                        style = TextStyle(
                                            fontSize = with(LocalDensity.current) { nativeText.textSize.toSp() },
                                            fontFamily = FontFamily(nativeText.typeface),
                                            letterSpacing = nativeText.letterSpacing.em
                                        )
                                    )
                                },
                                leadingIcon = {
                                    // Native rows place the 24dp icon at x=12dp and text at x=64dp.
                                    Box(Modifier.width(40.dp)) {
                                        Icon(
                                            painterResource(action.icon), contentDescription = null,
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }
                                },
                                contentPadding = PaddingValues(start = 12.dp, end = 16.dp),
                                colors = MenuDefaults.itemColors(
                                    textColor = textColor, leadingIconColor = iconColor
                                ),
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
