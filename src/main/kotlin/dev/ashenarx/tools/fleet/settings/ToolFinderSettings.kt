package dev.ashenarx.tools.fleet.settings

import com.intellij.openapi.components.BaseState
import com.intellij.openapi.components.Service
import com.intellij.openapi.components.SettingsCategory
import com.intellij.openapi.components.SimplePersistentStateComponent
import com.intellij.openapi.components.State
import com.intellij.openapi.components.Storage

@Service(Service.Level.APP)
@State(
    name = "ToolFinderSettings",
    storages = [Storage("toolFinder.xml")],
    category = SettingsCategory.TOOLS,
)
internal class ToolFinderSettings : SimplePersistentStateComponent<ToolFinderSettings.State>(State()) {
    var showUnavailableToolWindows: Boolean
        get() = state.showUnavailableToolWindows
        set(value) {
            state.showUnavailableToolWindows = value
        }

    var showToolWindowShortcuts: Boolean
        get() = state.showToolWindowShortcuts
        set(value) {
            state.showToolWindowShortcuts = value
        }

    val pinnedToolWindowIds: List<String>
        get() = state.pinnedToolWindowIds.toList()

    fun isPinned(id: String): Boolean = id in state.pinnedToolWindowIds

    fun togglePinned(id: String) {
        val ids = state.pinnedToolWindowIds
        state.pinnedToolWindowIds = (if (id in ids) ids - id else ids + id).toMutableList()
    }

    internal class State : BaseState() {
        var showUnavailableToolWindows by property(false)
        var showToolWindowShortcuts by property(true)
        var pinnedToolWindowIds by list<String>()
    }
}
