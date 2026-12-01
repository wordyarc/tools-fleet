package dev.ashenarx.tools.fleet

import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.components.BaseState
import com.intellij.openapi.components.Service
import com.intellij.openapi.components.SimplePersistentStateComponent
import com.intellij.openapi.components.State
import com.intellij.openapi.components.Storage
import com.intellij.openapi.components.StoragePathMacros
import com.intellij.openapi.components.service
import com.intellij.openapi.project.Project
import com.intellij.openapi.wm.ToolWindowManager
import com.intellij.openapi.wm.ex.ToolWindowManagerListener
import com.intellij.openapi.wm.ex.ToolWindowManagerListener.ToolWindowManagerEventType

private const val MAX_HISTORY_SIZE = 100

@Service(Service.Level.PROJECT)
@State(name = "ToolFinderHistory", storages = [Storage(StoragePathMacros.WORKSPACE_FILE)])
internal class ToolWindowHistory : SimplePersistentStateComponent<ToolWindowHistory.State>(State()) {
    private var visibleIds: Set<String>? = null
    private var lastActiveId: String? = null

    val recentIds: List<String>
        get() = state.ids.toList()

    fun record(manager: ToolWindowManager) {
        record(
            visibleIds = manager.toolWindowIds.filterTo(LinkedHashSet()) { manager.getToolWindow(it)?.isVisible == true },
            lastActiveId = manager.lastActiveToolWindowId,
        )
    }

    fun record(visibleIds: Set<String>, lastActiveId: String?) {
        val previousIds = this.visibleIds.orEmpty()
        val activatedId = lastActiveId?.takeIf { it != this.lastActiveId }
        this.visibleIds = visibleIds
        this.lastActiveId = lastActiveId

        val changedIds = buildSet {
            activatedId?.let(::add)
            addAll(visibleIds - previousIds)
            addAll(previousIds - visibleIds)
        }
        if (changedIds.isEmpty()) return
        state.ids = (changedIds + state.ids.filterNot(changedIds::contains)).take(MAX_HISTORY_SIZE).toMutableList()
    }

    internal class State : BaseState() {
        var ids by list<String>()
    }
}

internal class ToolWindowHistoryListener(private val project: Project) : ToolWindowManagerListener {
    override fun stateChanged(toolWindowManager: ToolWindowManager, changeType: ToolWindowManagerEventType) {
        if (project.isDisposed || !ApplicationManager.getApplication().isDispatchThread) return
        project.service<ToolWindowHistory>().record(toolWindowManager)
    }
}
