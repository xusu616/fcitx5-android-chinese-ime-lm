/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2021-2023 Fcitx5 for Android Contributors
 */
package org.fcitx.fcitx5.android.input.clipboard

import android.app.AlertDialog
import android.view.View
import android.widget.PopupMenu
import androidx.annotation.Keep
import androidx.core.text.bold
import androidx.core.text.buildSpannedString
import androidx.core.text.color
import androidx.lifecycle.lifecycleScope
import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.recyclerview.widget.ItemTouchHelper
import androidx.recyclerview.widget.RecyclerView
import androidx.recyclerview.widget.StaggeredGridLayoutManager
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import org.fcitx.fcitx5.android.R
import org.fcitx.fcitx5.android.data.clipboard.ClipboardManager
import org.fcitx.fcitx5.android.data.clipboard.db.ClipboardEntry
import org.fcitx.fcitx5.android.data.prefs.AppPrefs
import org.fcitx.fcitx5.android.data.prefs.ManagedPreference
import org.fcitx.fcitx5.android.data.theme.ThemeManager
import org.fcitx.fcitx5.android.input.FcitxInputMethodService
import org.fcitx.fcitx5.android.input.bar.KawaiiBarComponent
import org.fcitx.fcitx5.android.input.clipboard.ClipboardStateMachine.BooleanKey.ClipboardDbEmpty
import org.fcitx.fcitx5.android.input.clipboard.ClipboardStateMachine.BooleanKey.ClipboardListeningEnabled
import org.fcitx.fcitx5.android.input.clipboard.ClipboardStateMachine.State.AddMore
import org.fcitx.fcitx5.android.input.clipboard.ClipboardStateMachine.State.EnableListening
import org.fcitx.fcitx5.android.input.clipboard.ClipboardStateMachine.State.Normal
import org.fcitx.fcitx5.android.input.clipboard.ClipboardStateMachine.TransitionEvent.ClipboardDbUpdated
import org.fcitx.fcitx5.android.input.clipboard.ClipboardStateMachine.TransitionEvent.ClipboardListeningUpdated
import org.fcitx.fcitx5.android.input.dependency.inputMethodService
import org.fcitx.fcitx5.android.input.dependency.theme
import org.fcitx.fcitx5.android.input.keyboard.KeyboardWindow
import org.fcitx.fcitx5.android.input.wm.InputWindow
import org.fcitx.fcitx5.android.input.wm.InputWindowManager
import org.fcitx.fcitx5.android.utils.EventStateMachine
import org.fcitx.fcitx5.android.utils.item
import org.fcitx.fcitx5.android.utils.toast
import org.mechdancer.dependency.manager.must
import splitties.dimensions.dp
import splitties.resources.styledColor

class ClipboardWindow : InputWindow.ExtendedInputWindow<ClipboardWindow>() {

    private val service: FcitxInputMethodService by manager.inputMethodService()
    private val windowManager: InputWindowManager by manager.must()
    private val theme by manager.theme()

    private val kawaiiBar: KawaiiBarComponent by manager.must()
    private val entryActions: ClipboardEntryActions get() = kawaiiBar.clipboardEntryActions

    private lateinit var stateMachine: EventStateMachine<ClipboardStateMachine.State, ClipboardStateMachine.TransitionEvent, ClipboardStateMachine.BooleanKey>

    @Keep
    private val clipboardEnabledListener = ManagedPreference.OnChangeListener<Boolean> { _, it ->
        if (!it) adapter.cancelImageSelection()
        stateMachine.push(
            ClipboardListeningUpdated, ClipboardListeningEnabled to it
        )
    }

    private val prefs = AppPrefs.getInstance().clipboard

    private val clipboardEnabledPref = prefs.clipboardListening
    private val clipboardReturnAfterPaste by prefs.clipboardReturnAfterPaste
    private val clipboardMaskSensitive by prefs.clipboardMaskSensitive

    private val clipboardEntryRadius by ThemeManager.prefs.clipboardEntryRadius

    private val clipboardEntriesPager by lazy {
        Pager(PagingConfig(pageSize = 16)) { ClipboardManager.allEntries() }
    }
    private var adapterSubmitJob: Job? = null
    private var imageActionJob: Job? = null
    private val transferDockAvailable by lazy { ClipboardImageShare.canAddToTransferDock(context) }

    private val adapter: ClipboardAdapter by lazy {
        object : ClipboardAdapter(
            theme,
            context.dp(clipboardEntryRadius.toFloat()),
            clipboardMaskSensitive,
            showImageMenuOnLongPress = { prefs.clipboardImageLongPressMenu.getValue() }
        ) {
            override fun onPin(id: Int) {
                entryActions.pin(id)
            }

            override fun onUnpin(id: Int) {
                entryActions.unpin(id)
            }

            override fun onEdit(id: Int) {
                entryActions.edit(id)
            }

            override fun onCopy(entry: ClipboardEntry) {
                entryActions.copy(entry)
            }

            override fun onShare(entry: ClipboardEntry) {
                if (!entry.imagePath.isNullOrEmpty()) {
                    imageActionJob?.cancel()
                    imageActionJob = entryActions.shareImages(listOf(entry.id), toTransferDock = false)
                } else {
                    entryActions.share(entry)
                }
            }

            override fun onDelete(id: Int) {
                removeSelectedImage(id)
                entryActions.delete(id)
            }

            override fun onArchive(entry: ClipboardEntry) {
                imageActionJob?.cancel()
                imageActionJob = entryActions.shareImages(listOf(entry.id), toTransferDock = true)
            }

            override fun onImageSelectionChanged(active: Boolean, count: Int) {
                imageActionJob?.cancel()
                ui.updateImageSelection(active, count, transferDockAvailable)
            }

            override fun onPaste(entry: ClipboardEntry) {
                if (!entry.imagePath.isNullOrEmpty()) {
                    val success = service.commitImage(entry)
                    if (!success) {
                        context.toast(R.string.cannot_paste_image)
                    }
                } else {
                    service.commitText(entry.text)
                }
                if (clipboardReturnAfterPaste) windowManager.attachWindow(KeyboardWindow)
            }
        }
    }

    private val ui by lazy {
        ClipboardUi(context, theme).apply {
            recyclerView.apply {
                layoutManager = StaggeredGridLayoutManager(2, StaggeredGridLayoutManager.VERTICAL)
                adapter = this@ClipboardWindow.adapter
            }
            ItemTouchHelper(object : ItemTouchHelper.Callback() {
                override fun getMovementFlags(
                    recyclerView: RecyclerView,
                    viewHolder: RecyclerView.ViewHolder
                ): Int {
                    if (adapter.isSelectingImages) return 0
                    return makeMovementFlags(0, ItemTouchHelper.LEFT or ItemTouchHelper.RIGHT)
                }

                override fun onMove(
                    recyclerView: RecyclerView,
                    viewHolder: RecyclerView.ViewHolder,
                    target: RecyclerView.ViewHolder
                ): Boolean {
                    return false
                }

                override fun onSwiped(viewHolder: RecyclerView.ViewHolder, direction: Int) {
                    val entry = adapter.getEntryAt(viewHolder.bindingAdapterPosition) ?: return
                    entryActions.delete(entry.id)
                }
            }).attachToRecyclerView(recyclerView)
            enableUi.enableButton.setOnClickListener {
                clipboardEnabledPref.setValue(true)
            }
            deleteAllButton.setOnClickListener {
                service.lifecycleScope.launch {
                    promptDeleteAll(ClipboardManager.haveUnpinned())
                }
            }
            deleteScreenshotSourcesButton.setOnClickListener {
                promptDeleteScreenshotSources()
            }
            shareImagesButton.setOnClickListener { shareSelectedImages(toTransferDock = false) }
            transferDockButton.setOnClickListener { shareSelectedImages(toTransferDock = true) }
            deleteSelectedImagesButton.setOnClickListener {
                val ids = adapter.selectedImageIds.toIntArray()
                if (ids.isEmpty()) return@setOnClickListener
                adapter.cancelImageSelection()
                entryActions.deleteImages(ids)
            }
            cancelImageSelectionButton.setOnClickListener { adapter.cancelImageSelection() }
            moreImageActionsButton.setOnClickListener {
                // The selection can change while the button's touch gesture is in progress.
                val id = adapter.selectedImageIds.singleOrNull() ?: return@setOnClickListener
                imageActionJob?.cancel()
                imageActionJob = service.lifecycleScope.launch {
                    val entry = ClipboardManager.get(id)
                    if (entry == null) {
                        adapter.removeSelectedImage(id)
                        context.toast(R.string.clipboard_images_unavailable)
                    } else {
                        adapter.showEntryMenu(moreImageActionsButton, entry)
                    }
                }
            }
        }
    }

    private fun shareSelectedImages(toTransferDock: Boolean) {
        val ids = adapter.selectedImageIds
        if (ids.isEmpty()) return
        imageActionJob?.cancel()
        imageActionJob = entryActions.shareImages(ids, toTransferDock)
    }

    override fun onCreateView(): View = ui.root

    private var promptMenu: PopupMenu? = null
    private var screenshotSourcesJob: Job? = null
    private var screenshotSourcesDialog: AlertDialog? = null

    private fun promptDeleteScreenshotSources() {
        if (!ClipboardManager.hasMediaReadPermission(context)) {
            context.toast(R.string.screenshot_sources_permission_required)
            return
        }
        screenshotSourcesJob?.cancel()
        screenshotSourcesDialog?.dismiss()
        screenshotSourcesJob = service.lifecycleScope.launch {
            val entries = ClipboardManager.screenshotSources()
            if (entries.isEmpty()) {
                context.toast(R.string.no_screenshot_sources)
                return@launch
            }
            val dialog = AlertDialog.Builder(context)
                .setTitle(R.string.delete_screenshot_sources)
                .setMessage(context.getString(R.string.delete_screenshot_sources_confirmation, entries.size))
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton(R.string.delete) { _, _ ->
                    ClipboardManager.deleteScreenshotSources(service, entries)
                }
                .create()
            screenshotSourcesDialog = dialog
            service.showDialog(dialog)
        }
    }

    private fun promptDeleteAll(skipPinned: Boolean) {
        promptMenu?.dismiss()
        promptMenu = PopupMenu(context, ui.deleteAllButton).apply {
            menu.add(buildSpannedString {
                bold {
                    color(context.styledColor(android.R.attr.colorAccent)) {
                        append(context.getString(if (skipPinned) R.string.delete_all_except_pinned else R.string.delete_all_pinned_items))
                    }
                }
            }).isEnabled = false
            menu.add(android.R.string.cancel)
            menu.item(android.R.string.ok) {
                adapter.cancelImageSelection()
                service.lifecycleScope.launch {
                    val ids = ClipboardManager.deleteAll(skipPinned)
                    entryActions.showUndoSnackbar(*ids)
                }
            }
            setOnDismissListener {
                if (it === promptMenu) promptMenu = null
            }
            show()
        }
    }

    override fun onAttached() {
        val isEmpty = ClipboardManager.itemCount == 0
        val isListening = clipboardEnabledPref.getValue()
        val initialState = when {
            !isListening -> EnableListening
            isEmpty -> AddMore
            else -> Normal
        }
        stateMachine = ClipboardStateMachine.new(initialState, isEmpty, isListening) {
            ui.switchUiByState(it)
        }
        // manually switch to initial ui
        ui.switchUiByState(initialState)
        adapter.addLoadStateListener {
            val empty = it.append.endOfPaginationReached && adapter.itemCount < 1
            if (empty) adapter.cancelImageSelection()
            stateMachine.push(ClipboardDbUpdated, ClipboardDbEmpty to empty)
        }
        adapterSubmitJob = service.lifecycleScope.launch {
            clipboardEntriesPager.flow.collect {
                adapter.submitData(it)
            }
        }
        clipboardEnabledPref.registerOnChangeListener(clipboardEnabledListener)
    }

    override fun onDetached() {
        clipboardEnabledPref.unregisterOnChangeListener(clipboardEnabledListener)
        onInputViewHidden()
        adapterSubmitJob?.cancel()
        promptMenu?.dismiss()
        screenshotSourcesJob?.cancel()
        screenshotSourcesDialog?.dismiss()
        entryActions.dismiss()
    }

    override fun onInputViewHidden() {
        imageActionJob?.cancel()
        imageActionJob = null
        adapter.onDetached()
    }

    override val title: String by lazy {
        context.getString(R.string.clipboard)
    }

    override fun onCreateBarExtension(): View = ui.extension
}
