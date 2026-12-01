package dev.ashenarx.tools.fleet

import androidx.compose.ui.awt.ComposePanel
import com.intellij.ide.actions.ActivateToolWindowAction
import com.intellij.openapi.actionSystem.ActionUpdateThread
import com.intellij.openapi.actionSystem.AnActionEvent
import com.intellij.openapi.keymap.KeymapUtil
import com.intellij.openapi.project.DumbAwareAction
import com.intellij.openapi.util.text.StringUtil
import com.intellij.openapi.wm.ToolWindow
import com.intellij.openapi.wm.ToolWindowManager
import com.intellij.ui.content.Content
import com.intellij.util.ui.UIUtil
import dev.ashenarx.tools.fleet.settings.ToolFinderSettings
import javax.swing.JComponent

class ShowToolWindowsAction : DumbAwareAction() {
    override fun getActionUpdateThread(): ActionUpdateThread = ActionUpdateThread.BGT

    override fun update(e: AnActionEvent) {
        e.presentation.isEnabledAndVisible = e.project != null
    }

    override fun actionPerformed(e: AnActionEvent) {
        val project = e.project ?: return
        ToolFinderPopup.toggle(project, e.inputEvent)
    }
}

internal fun JComponent.composeFocusTarget(): JComponent =
    UIUtil.findComponentOfType(this, ComposePanel::class.java) ?: this

internal fun ToolWindowManager.toolWindowItems(settings: ToolFinderSettings): List<ToolWindowItem> {
    val focusedToolWindowId = activeToolWindowId?.takeUnless { isEditorComponentActive }
    return toolWindowIds
        .mapNotNull(::getToolWindow)
        .filter { it.isAvailable || settings.showUnavailableToolWindows }
        .map { toolWindow ->
            val title = toolWindow.stripeTitle.ifBlank { toolWindow.id }
            ToolWindowItem(
                id = toolWindow.id,
                title = title,
                icon = toolWindow.icon,
                isVisible = toolWindow.isVisible,
                isActive = toolWindow.id == focusedToolWindowId,
                isAvailable = toolWindow.isAvailable,
                shortcut = if (settings.showToolWindowShortcuts) toolWindow.activationShortcut() else null,
                tabs = toolWindow.contentManagerIfCreated?.contents.orEmpty().toTabs(title),
            )
        }
}

internal fun Array<out Content>.toTabs(toolWindowTitle: String): List<ToolWindowTab> {
    val tabs = withIndex().mapNotNull { (index, content) ->
        content.tabTitle().takeIf(String::isNotBlank)?.let { ToolWindowTab(index, it, content.icon) }
    }
    return tabs.takeUnless { it.singleOrNull()?.name.equals(toolWindowTitle, ignoreCase = true) }.orEmpty()
}

internal fun Content.tabTitle(): String = StringUtil.removeHtmlTags(displayName.orEmpty()).trim()

private fun ToolWindow.activationShortcut(): String? =
    KeymapUtil.getShortcutTextOrNull(ActivateToolWindowAction.Manager.getActionIdForToolWindow(id))
