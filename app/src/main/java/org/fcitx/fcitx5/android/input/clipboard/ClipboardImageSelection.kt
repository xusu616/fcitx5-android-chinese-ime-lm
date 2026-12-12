/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */
package org.fcitx.fcitx5.android.input.clipboard

internal class ClipboardImageSelection {
    private val selectedIds = linkedSetOf<Int>()

    var isActive = false
        private set

    val ids: List<Int> get() = selectedIds.toList()
    val count: Int get() = selectedIds.size

    fun contains(id: Int): Boolean = id in selectedIds

    fun start(id: Int) {
        selectedIds.clear()
        selectedIds.add(id)
        isActive = true
    }

    fun toggle(id: Int) {
        check(isActive)
        if (!selectedIds.remove(id)) selectedIds.add(id)
    }

    fun longPress(id: Int, showMenu: Boolean = false) {
        if (!isActive) {
            start(id)
        } else if (showMenu) {
            selectedIds.add(id)
        } else {
            toggle(id)
        }
    }

    fun remove(id: Int) {
        selectedIds.remove(id)
    }

    fun clear() {
        selectedIds.clear()
        isActive = false
    }
}
