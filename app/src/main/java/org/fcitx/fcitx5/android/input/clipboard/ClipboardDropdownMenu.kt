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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import splitties.resources.styledColor

internal class ClipboardDropdownMenu {

    data class Item(val text: String, val icon: Int? = null, val onClick: (() -> Unit)? = null)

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

    fun showConfirmation(anchor: FrameLayout, message: String, confirmText: Int, onConfirm: () -> Unit) {
        show(anchor, listOf(
            Item(message),
            Item(anchor.context.getString(android.R.string.cancel), onClick = {}),
            Item(anchor.context.getString(confirmText), onClick = onConfirm)
        ))
    }

    fun show(anchor: FrameLayout, items: List<Item>) {
        dismiss()
        if (!anchor.isAttachedToWindow || !anchor.isShown) return
        val context = anchor.context
        // The old PopupMenu used the input view's DeviceDefault theme, independent
        // of the keyboard wallpaper and its key-preview popup colors.
        val backgroundColor = Color(context.styledColor(android.R.attr.colorBackgroundFloating))
        val iconColor = Color(context.styledColor(android.R.attr.colorControlNormal))
        val accentColor = Color(context.styledColor(android.R.attr.colorAccent))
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
                        items.forEach { item ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        item.text,
                                        color = if (item.onClick == null) accentColor else Color.Unspecified,
                                        style = TextStyle(
                                            fontSize = with(LocalDensity.current) { nativeText.textSize.toSp() },
                                            fontFamily = FontFamily(nativeText.typeface),
                                            letterSpacing = nativeText.letterSpacing.em,
                                            fontWeight = if (item.onClick == null) FontWeight.Bold else null
                                        )
                                    )
                                },
                                leadingIcon = if (item.icon == null) null else ({
                                    // Native rows place the 24dp icon at x=12dp and text at x=64dp.
                                    Box(Modifier.width(40.dp)) {
                                        Icon(
                                            painterResource(item.icon), contentDescription = null,
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }
                                }),
                                contentPadding = PaddingValues(start = 12.dp, end = 16.dp),
                                colors = MenuDefaults.itemColors(
                                    textColor = textColor, leadingIconColor = iconColor
                                ),
                                enabled = expanded && item.onClick != null,
                                onClick = {
                                    expanded = false
                                    item.onClick?.invoke()
                                }
                            )
                        }
                    }
                }
            }
        }
        // Keep the Compose host within the measured anchor without resizing the anchor.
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
