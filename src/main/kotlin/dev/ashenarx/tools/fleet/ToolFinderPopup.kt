@file:Suppress("UnstableApiUsage")

package dev.ashenarx.tools.fleet

import com.intellij.ide.DataManager
import com.intellij.openapi.actionSystem.ActionGroup
import com.intellij.openapi.actionSystem.ActionManager
import com.intellij.openapi.actionSystem.ActionPlaces
import com.intellij.openapi.actionSystem.CommonDataKeys
import com.intellij.openapi.actionSystem.DataContext
import com.intellij.openapi.actionSystem.DefaultActionGroup
import com.intellij.openapi.actionSystem.PlatformDataKeys
import com.intellij.openapi.actionSystem.impl.SimpleDataContext
import com.intellij.openapi.components.service
import com.intellij.openapi.project.DumbAwareAction
import com.intellij.openapi.project.Project
import com.intellij.openapi.ui.popup.JBPopup
import com.intellij.openapi.ui.popup.JBPopupFactory
import com.intellij.openapi.ui.popup.JBPopupListener
import com.intellij.openapi.ui.popup.LightweightWindowEvent
import com.intellij.openapi.util.Disposer
import com.intellij.openapi.util.Key
import com.intellij.openapi.util.WindowStateService
import com.intellij.openapi.wm.ToolWindow
import com.intellij.openapi.wm.ToolWindowManager
import com.intellij.openapi.wm.WindowManager
import com.intellij.ui.content.Content
import dev.ashenarx.tools.fleet.settings.ToolFinderSettings
import dev.ashenarx.tools.fleet.ui.DEFAULT_POPUP_SIZE
import dev.ashenarx.tools.fleet.ui.FooterLink
import dev.ashenarx.tools.fleet.ui.MIN_POPUP_SIZE
import dev.ashenarx.tools.fleet.ui.PopupCommand
import dev.ashenarx.tools.fleet.ui.ToolWindowEntry
import dev.ashenarx.tools.fleet.ui.ToolWindowsPopup
import dev.ashenarx.tools.fleet.ui.ToolWindowsPopupState
import dev.ashenarx.tools.fleet.ui.popupSizeFor
import org.jetbrains.jewel.bridge.compose
import java.awt.AWTEvent
import java.awt.Frame
import java.awt.Toolkit
import java.awt.Window
import java.awt.event.AWTEventListener
import java.awt.event.InputEvent
import java.awt.event.KeyEvent
import javax.swing.JComponent

private val POPUP_KEY = Key.create<ToolFinderPopup>("ToolFinder.Popup")
private const val SIZE_KEY = "ToolFinder.Popup"
private const val HIDE_ALL_ACTION_ID = "HideAllWindows"
private const val RESTORE_LAYOUT_ACTION_ID = "RestoreDefaultLayout"
private const val LAYOUTS_GROUP_ID = "LayoutsGroup"
private val TOOL_WINDOW_ACTION_IDS = listOf("TW.ViewModeGroup", "TW.MoveToGroup")
private val VISIBLE_TOOL_WINDOW_ACTION_IDS = listOf("ResizeToolWindowGroup", "MaximizeToolWindow")
private const val REMOVE_FROM_SIDEBAR_ACTION_ID = "HideToolWindowStripeButton"
private val ACTION_PLACE = ActionPlaces.getPopupPlace("ToolFinder")

internal class ToolFinderPopup private constructor(
    private val project: Project,
    private val state: ToolWindowsPopupState,
    private val quickSwitch: QuickSwitch,
    private val window: Window?,
) {
    private val manager: ToolWindowManager
        get() = ToolWindowManager.getInstance(project)

    private var popup: JBPopup? = null
    private var pendingCommand: PopupCommand? = null

    private fun onShortcut() {
        if (quickSwitch.onShortcut()) state.moveSelection(1) else popup?.cancel()
    }

    private fun run(command: PopupCommand) {
        pendingCommand = command
        popup?.cancel()
    }

    private fun show(items: List<ToolWindowItem>) {
        val sizeStore = WindowStateService.getInstance(project)
        val initialSize = sizeStore.getSize(SIZE_KEY) ?: window?.size?.let(::popupSizeFor) ?: DEFAULT_POPUP_SIZE
        val footerLinks = footerLinks(items)
        val panel = compose {
            ToolWindowsPopup(
                state = state,
                footerLinks = footerLinks,
                onCommand = ::run,
                onClose = { popup?.cancel() },
                onCloseToolWindow = { id -> manager.getToolWindow(id)?.hide() },
            )
        }.apply {
            preferredSize = initialSize
        }

        val created = createPopup(panel)
        popup = created
        project.putUserData(POPUP_KEY, this)
        created.addListener(object : JBPopupListener {
            override fun onClosed(event: LightweightWindowEvent) {
                val size = panel.size
                if (size != initialSize && size.width > 0 && size.height > 0) sizeStore.putSize(SIZE_KEY, size)
            }
        })
        created.setFinalRunnable {
            if (project.getUserData(POPUP_KEY) === this) project.putUserData(POPUP_KEY, null)
            pendingCommand?.takeUnless { project.isDisposed }?.let(::execute)
        }
        if (quickSwitch.isEnabled) listenForQuickSwitch(created)
        if (window != null) created.showInCenterOf(window) else created.showCenteredInCurrentWindow(project)
    }

    private fun listenForQuickSwitch(popup: JBPopup) {
        val listener = AWTEventListener { event ->
            if (event !is KeyEvent) return@AWTEventListener
            when (event.id) {
                KeyEvent.KEY_PRESSED -> if (quickSwitch.onKeyPressed(event.keyCode, event.modifiersEx)) state.moveSelection(-1)
                KeyEvent.KEY_RELEASED -> if (quickSwitch.onKeyReleased(event.keyCode)) {
                    state.uiState.selectedEntry?.let { run(PopupCommand.Open(it, focus = true)) }
                }
            }
        }
        val toolkit = Toolkit.getDefaultToolkit()
        toolkit.addAWTEventListener(listener, AWTEvent.KEY_EVENT_MASK)
        Disposer.register(popup) { toolkit.removeAWTEventListener(listener) }
    }

    private fun execute(command: PopupCommand) {
        when (command) {
            is PopupCommand.Open -> open(command.entry, command.focus)
            is PopupCommand.ShowActions -> showToolWindowActions(command.entry.item)
            is PopupCommand.RunAction -> runAction(command.actionId)
        }
    }

    private fun open(entry: ToolWindowEntry, focus: Boolean) {
        val toolWindow = manager.getToolWindow(entry.item.id) ?: return
        val content = entry.tab?.let(toolWindow::findContent)
        when {
            !focus -> toolWindow.show { content?.select(requestFocus = false) }
            entry.tab == null && entry.item.isActive -> toolWindow.hide()
            else -> toolWindow.activate { content?.select(requestFocus = true) }
        }
    }

    private fun showToolWindowActions(item: ToolWindowItem) {
        val toolWindow = manager.getToolWindow(item.id) ?: return
        val context = SimpleDataContext.builder()
            .add(CommonDataKeys.PROJECT, project)
            .add(PlatformDataKeys.TOOL_WINDOW, toolWindow)
            .build()
        showActionPopup(item.title, toolWindow.actionGroup(), context)
    }

    private fun runAction(actionId: String) {
        val actionManager = ActionManager.getInstance()
        val action = actionManager.getAction(actionId) ?: return
        val component = WindowManager.getInstance().getIdeFrame(project)?.component
        if (action is ActionGroup) {
            showActionPopup(action.templateText, action, DataManager.getInstance().getDataContext(component))
        } else {
            actionManager.tryToExecute(action, null, component, ACTION_PLACE, true)
        }
    }

    private fun showActionPopup(title: String?, group: ActionGroup, context: DataContext) {
        val actionPopup = JBPopupFactory.getInstance().createActionGroupPopup(
            title,
            group,
            context,
            JBPopupFactory.ActionSelectionAid.SPEEDSEARCH,
            false,
            ACTION_PLACE,
        )
        if (window?.isShowing == true) actionPopup.showInCenterOf(window) else actionPopup.showCenteredInCurrentWindow(project)
    }

    companion object {
        fun toggle(project: Project, inputEvent: InputEvent?) {
            project.getUserData(POPUP_KEY)?.takeIf { it.popup?.isVisible == true }?.let {
                it.onShortcut()
                return
            }

            val manager = ToolWindowManager.getInstance(project)
            val settings = service<ToolFinderSettings>()
            val history = project.service<ToolWindowHistory>().apply { record(manager) }
            val items = manager.toolWindowItems(settings)
            val state = ToolWindowsPopupState(items, history.recentIds, settings.pinnedToolWindowIds)
            ToolFinderPopup(project, state, QuickSwitch.from(inputEvent), project.popupOwnerWindow()).show(items)
        }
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

private fun footerLinks(items: List<ToolWindowItem>): List<FooterLink> = listOf(
    FooterLink(
        ToolsFleetBundle.message("popup.footer.hide.all"),
        HIDE_ALL_ACTION_ID,
        isEnabled = items.any(ToolWindowItem::isVisible),
    ),
    FooterLink(ToolsFleetBundle.message("popup.footer.restore.layout"), RESTORE_LAYOUT_ACTION_ID),
    FooterLink(ToolsFleetBundle.message("popup.footer.layouts"), LAYOUTS_GROUP_ID),
)

private fun ToolWindow.actionGroup(): ActionGroup {
    val toolWindow = this
    val settings = service<ToolFinderSettings>()
    val actionManager = ActionManager.getInstance()
    val platformActionIds = TOOL_WINDOW_ACTION_IDS + if (toolWindow.isVisible) VISIBLE_TOOL_WINDOW_ACTION_IDS else emptyList()
    val visibilityAction = if (toolWindow.isVisible) {
        DumbAwareAction.create(ToolsFleetBundle.message("action.hide")) { toolWindow.hide() }
    } else {
        DumbAwareAction.create(ToolsFleetBundle.message("action.show.without.focus")) { toolWindow.show() }
    }
    val pinText = ToolsFleetBundle.message(if (settings.isPinned(toolWindow.id)) "action.unpin" else "action.pin")
    val pinAction = DumbAwareAction.create(pinText) { settings.togglePinned(toolWindow.id) }

    return DefaultActionGroup().apply {
        add(visibilityAction)
        add(pinAction)
        addSeparator()
        platformActionIds.mapNotNull(actionManager::getAction).forEach(::add)
        addSeparator()
        actionManager.getAction(REMOVE_FROM_SIDEBAR_ACTION_ID)?.let(::add)
    }
}

private fun ToolWindow.findContent(tab: ToolWindowTab): Content? {
    val contents = contentManagerIfCreated?.contents ?: return null
    return contents.getOrNull(tab.index)?.takeIf { it.tabTitle() == tab.name }
        ?: contents.firstOrNull { it.tabTitle() == tab.name }
}

private fun Content.select(requestFocus: Boolean) {
    manager?.setSelectedContent(this, requestFocus)
}

private fun Project.popupOwnerWindow(): Window? {
    val windowManager = WindowManager.getInstance()
    return windowManager.suggestParentWindow(this)
        ?.let { focused -> generateSequence(focused, Window::getOwner).firstOrNull { it is Frame } }
        ?: windowManager.getFrame(this)
}
