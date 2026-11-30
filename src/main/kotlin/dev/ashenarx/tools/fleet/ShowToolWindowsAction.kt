@file:Suppress("UnstableApiUsage")

package dev.ashenarx.tools.fleet

import androidx.compose.ui.awt.ComposePanel
import com.intellij.ide.actions.ActivateToolWindowAction
import com.intellij.openapi.actionSystem.ActionUpdateThread
import com.intellij.openapi.actionSystem.AnActionEvent
import com.intellij.openapi.components.service
import com.intellij.openapi.keymap.KeymapUtil
import com.intellij.openapi.project.DumbAwareAction
import com.intellij.openapi.project.Project
import com.intellij.openapi.ui.popup.JBPopup
import com.intellij.openapi.ui.popup.JBPopupFactory
import com.intellij.openapi.ui.popup.JBPopupListener
import com.intellij.openapi.ui.popup.LightweightWindowEvent
import com.intellij.openapi.util.Key
import com.intellij.openapi.util.WindowStateService
import com.intellij.openapi.wm.ToolWindow
import com.intellij.openapi.wm.ToolWindowManager
import com.intellij.openapi.wm.WindowManager
import com.intellij.util.ui.UIUtil
import dev.ashenarx.tools.fleet.settings.ToolFinderSettings
import dev.ashenarx.tools.fleet.ui.DEFAULT_POPUP_SIZE
import dev.ashenarx.tools.fleet.ui.MIN_POPUP_SIZE
import dev.ashenarx.tools.fleet.ui.ToolWindowsPopup
import dev.ashenarx.tools.fleet.ui.ToolWindowsPopupState
import dev.ashenarx.tools.fleet.ui.popupSizeFor
import org.jetbrains.jewel.bridge.compose
import java.awt.Frame
import java.awt.Window
import javax.swing.JComponent

private val POPUP_KEY = Key.create<JBPopup>("ToolFinder.Popup")
private const val SIZE_KEY = "ToolFinder.Popup"

class ShowToolWindowsAction : DumbAwareAction() {
    override fun getActionUpdateThread(): ActionUpdateThread = ActionUpdateThread.BGT

    override fun update(e: AnActionEvent) {
        e.presentation.isEnabledAndVisible = e.project != null
    }

    override fun actionPerformed(e: AnActionEvent) {
        val project = e.project ?: return
        project.getUserData(POPUP_KEY)?.takeIf(JBPopup::isVisible)?.let {
            it.cancel()
            return
        }

        val manager = ToolWindowManager.getInstance(project)
        val state = ToolWindowsPopupState(
            items = manager.toolWindowItems(service<ToolFinderSettings>()),
            recentIds = project.service<ToolWindowHistory>().recentIds,
        )
        val window = project.popupOwnerWindow()
        val sizeStore = WindowStateService.getInstance(project)
        val initialSize = sizeStore.getSize(SIZE_KEY) ?: window?.size?.let(::popupSizeFor) ?: DEFAULT_POPUP_SIZE
        var selected: ToolWindowItem? = null
        var popup: JBPopup? = null

        val panel = compose {
            ToolWindowsPopup(
                state = state,
                onClose = { popup?.cancel() },
                onCloseToolWindow = { id -> manager.getToolWindow(id)?.hide() },
                onSelect = { item ->
                    selected = item
                    popup?.cancel()
                },
            )
        }.apply {
            preferredSize = initialSize
        }

        popup = createPopup(panel).also { created ->
            project.putUserData(POPUP_KEY, created)
            created.addListener(object : JBPopupListener {
                override fun onClosed(event: LightweightWindowEvent) {
                    val size = panel.size
                    if (size != initialSize && size.width > 0 && size.height > 0) sizeStore.putSize(SIZE_KEY, size)
                }
            })
            created.setFinalRunnable {
                if (project.getUserData(POPUP_KEY) === created) project.putUserData(POPUP_KEY, null)
                selected?.let { item ->
                    val toolWindow = manager.getToolWindow(item.id) ?: return@let
                    if (item.isActive) toolWindow.hide() else toolWindow.activate(null)
                }
            }
            if (window != null) created.showInCenterOf(window) else created.showCenteredInCurrentWindow(project)
        }
    }

    private fun createPopup(panel: JComponent): JBPopup =
        JBPopupFactory.getInstance()
            .createComponentPopupBuilder(panel, panel.composeFocusTarget())
            .setRequestFocus(true)
            .setFocusable(true)
            .setCancelKeyEnabled(false)
            .setCancelOnClickOutside(true)
            .setCancelOnOtherWindowOpen(true)
            .setMovable(false)
            .setResizable(true)
            .setMinSize(MIN_POPUP_SIZE)
            .createPopup()
}

internal fun JComponent.composeFocusTarget(): JComponent =
    UIUtil.findComponentOfType(this, ComposePanel::class.java) ?: this

private fun ToolWindowManager.toolWindowItems(settings: ToolFinderSettings): List<ToolWindowItem> {
    val focusedToolWindowId = activeToolWindowId?.takeUnless { isEditorComponentActive }
    return toolWindowIds
        .mapNotNull(::getToolWindow)
        .filter { it.isAvailable || settings.showUnavailableToolWindows }
        .map { toolWindow ->
            ToolWindowItem(
                id = toolWindow.id,
                title = toolWindow.stripeTitle.ifBlank { toolWindow.id },
                icon = toolWindow.icon,
                isVisible = toolWindow.isVisible,
                isActive = toolWindow.id == focusedToolWindowId,
                isAvailable = toolWindow.isAvailable,
                shortcut = if (settings.showToolWindowShortcuts) toolWindow.activationShortcut() else null,
            )
        }
}

private fun Project.popupOwnerWindow(): Window? {
    val windowManager = WindowManager.getInstance()
    return windowManager.suggestParentWindow(this)
        ?.let { focused -> generateSequence(focused, Window::getOwner).firstOrNull { it is Frame } }
        ?: windowManager.getFrame(this)
}

private fun ToolWindow.activationShortcut(): String? =
    KeymapUtil.getShortcutTextOrNull(ActivateToolWindowAction.Manager.getActionIdForToolWindow(id))
