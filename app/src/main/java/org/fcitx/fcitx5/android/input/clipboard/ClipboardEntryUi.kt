/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2021-2023 Fcitx5 for Android Contributors
 */
package org.fcitx.fcitx5.android.input.clipboard

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.text.TextUtils
import android.view.View
import android.widget.ImageView
import android.widget.CheckBox
import org.fcitx.fcitx5.android.R
import org.fcitx.fcitx5.android.data.theme.Theme
import org.fcitx.fcitx5.android.input.keyboard.CustomGestureView
import splitties.dimensions.dp
import splitties.resources.drawable
import splitties.views.dsl.constraintlayout.bottomOfParent
import splitties.views.dsl.constraintlayout.centerVertically
import splitties.views.dsl.constraintlayout.constraintLayout
import splitties.views.dsl.constraintlayout.endOfParent
import splitties.views.dsl.constraintlayout.lParams
import splitties.views.dsl.constraintlayout.topOfParent
import splitties.views.dsl.core.Ui
import splitties.views.dsl.core.add
import splitties.views.dsl.core.imageView
import splitties.views.dsl.core.lParams
import splitties.views.dsl.core.matchParent
import splitties.views.dsl.core.textView
import splitties.views.dsl.core.wrapContent
import splitties.views.imageDrawable
import splitties.views.setPaddingDp

class ClipboardEntryUi(override val ctx: Context, private val theme: Theme, radius: Float) : Ui {

    val textView = textView {
        minLines = 1
        maxLines = 4
        textSize = 14f
        setPaddingDp(8, 4, 8, 4)
        ellipsize = TextUtils.TruncateAt.END
        setTextColor(theme.keyTextColor)
    }

    val imageView = imageView {
        scaleType = ImageView.ScaleType.CENTER_CROP
        adjustViewBounds = true
        maxHeight = dp(120)
        visibility = View.GONE
    }

    val pin = imageView {
        imageDrawable = drawable(R.drawable.ic_baseline_push_pin_24)!!.apply {
            setTint(theme.altKeyTextColor)
            setAlpha(0.3f)
        }
    }

    private val selectionCheckBox = CheckBox(ctx).apply {
        isClickable = false
        isFocusable = false
        importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
        visibility = View.GONE
        buttonTintList = ColorStateList(
            arrayOf(intArrayOf(android.R.attr.state_checked), intArrayOf()),
            intArrayOf(theme.genericActiveBackgroundColor, theme.altKeyTextColor)
        )
        background = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(theme.clipboardEntryColor)
        }
    }

    val layout = constraintLayout {
        add(textView, lParams(matchParent, wrapContent) {
            centerVertically()
        })
        add(imageView, lParams(matchParent, wrapContent) {
            centerVertically()
        })
        add(pin, lParams(dp(12), dp(12)) {
            bottomOfParent(dp(2))
            endOfParent(dp(2))
        })
        add(selectionCheckBox, lParams(dp(32), dp(32)) {
            topOfParent(dp(2))
            endOfParent(dp(2))
        })
    }

    override val root = CustomGestureView(ctx).apply {
        isClickable = true
        minimumHeight = dp(30)
        clipToOutline = true
        foreground = RippleDrawable(
            ColorStateList.valueOf(theme.keyPressHighlightColor), null,
            GradientDrawable().apply {
                cornerRadius = radius
                setColor(Color.WHITE)
            }
        )
        background = GradientDrawable().apply {
            cornerRadius = radius
            setColor(theme.clipboardEntryColor)
        }
        add(layout, lParams(matchParent, matchParent))
    }

    fun setEntry(text: String, imagePath: String?, pinned: Boolean) {
        root.contentDescription = if (!imagePath.isNullOrEmpty()) ctx.getString(R.string.clipboard_image_preview) else null
        if (!imagePath.isNullOrEmpty()) {
            textView.visibility = View.GONE
            imageView.visibility = View.VISIBLE
        } else {
            imageView.visibility = View.GONE
            textView.visibility = View.VISIBLE
            textView.text = text
        }
        pin.visibility = if (pinned) View.VISIBLE else View.GONE
    }

    fun setEntry(text: String, pinned: Boolean) = setEntry(text, null, pinned)

    fun setImageSelection(active: Boolean, selected: Boolean, isImage: Boolean) {
        // Reserve the checkbox bounds on image cards, so checking never changes their size.
        selectionCheckBox.visibility = when {
            !isImage -> View.GONE
            active -> View.VISIBLE
            else -> View.INVISIBLE
        }
        selectionCheckBox.isChecked = selected
        root.isSelected = selected
        root.isEnabled = !active || isImage
        root.alpha = if (active && !isImage) 0.45f else 1f
    }
}
