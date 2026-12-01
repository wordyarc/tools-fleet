package dev.ashenarx.tools.fleet.ui

import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import com.intellij.testFramework.junit5.TestApplication
import dev.ashenarx.tools.fleet.ToolWindowItem
import dev.ashenarx.tools.fleet.ToolWindowTab
import dev.ashenarx.tools.fleet.ui.ToolWindowGroupKind.Active
import dev.ashenarx.tools.fleet.ui.ToolWindowGroupKind.Matches
import dev.ashenarx.tools.fleet.ui.ToolWindowGroupKind.New
import dev.ashenarx.tools.fleet.ui.ToolWindowGroupKind.Pinned
import dev.ashenarx.tools.fleet.ui.ToolWindowGroupKind.Recent
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

@TestApplication
class ToolWindowsPopupStateTest {

    @Test
    fun `active items precede recent and new items`() {
        val state = ToolWindowsPopupState(
            items = listOf(item("new"), item("recent"), item("active", isVisible = true)),
            recentIds = listOf("recent"),
        )

        val ui = state.uiState

        assertEquals(listOf(Active, Recent, New), ui.groups.map(ToolWindowGroup::kind))
        assertEquals(listOf("active", "recent", "new"), ui.selectableIds())
    }

    @Test
    fun `recent items follow the order of last use and new items the title order`() {
        val state = ToolWindowsPopupState(
            items = listOf(item("Echo"), item("Alpha"), item("Delta"), item("Charlie"), item("Bravo")),
            recentIds = listOf("Delta", "Bravo"),
        )

        assertEquals(listOf("Delta", "Bravo"), state.uiState.ids(Recent))
        assertEquals(listOf("Alpha", "Charlie", "Echo"), state.uiState.ids(New))
    }

    @Test
    fun `active items follow the order of last use`() {
        val state = ToolWindowsPopupState(
            items = listOf(item("Alpha", isVisible = true), item("Bravo", isVisible = true)),
            recentIds = listOf("Bravo", "Alpha"),
        )

        assertEquals(listOf("Bravo", "Alpha"), state.uiState.ids(Active))
    }

    @Test
    fun `the most recently used tool window without focus is selected first`() {
        val state = ToolWindowsPopupState(
            items = listOf(
                item("Project", isVisible = true, isActive = true),
                item("Terminal"),
                item("Git", isVisible = true),
            ),
            recentIds = listOf("Project", "Terminal", "Git"),
        )

        assertEquals(listOf("Project", "Git", "Terminal"), state.uiState.selectableIds())
        assertEquals("Terminal", state.uiState.selectedId())
    }

    @Test
    fun `without history the first tool window without focus is selected`() {
        val state = ToolWindowsPopupState(
            items = listOf(item("Project", isVisible = true, isActive = true), item("Terminal")),
            recentIds = emptyList(),
        )

        assertEquals("Terminal", state.uiState.selectedId())
    }

    @Test
    fun `pinned tool windows come first in the order they were pinned`() {
        val state = ToolWindowsPopupState(
            items = listOf(item("Project", isVisible = true), item("Terminal"), item("Git"), item("Run")),
            recentIds = listOf("Project"),
            pinnedIds = listOf("Terminal", "Missing", "Project"),
        )

        val ui = state.uiState

        assertEquals(listOf(Pinned, New), ui.groups.map(ToolWindowGroup::kind))
        assertEquals(listOf("Terminal", "Project"), ui.ids(Pinned))
        assertEquals(listOf("Git", "Run"), ui.ids(New))
    }

    @Test
    fun `navigation skips unavailable items and wraps in both directions`() {
        val state = ToolWindowsPopupState(
            items = listOf(item("unavailable", isAvailable = false), item("available"), item("active", isVisible = true)),
            recentIds = emptyList(),
        )

        state.moveSelection(-1)
        assertEquals("available", state.uiState.selectedId())

        state.moveSelection(1)
        assertEquals("active", state.uiState.selectedId())

        state.moveSelection(1)
        assertEquals("available", state.uiState.selectedId())
    }

    @Test
    fun `page navigation stops at the ends of the list`() {
        val state = ToolWindowsPopupState((1..9).map { item("tool$it") }, emptyList())

        state.moveSelection(5, wrap = false)
        assertEquals("tool6", state.uiState.selectedId())

        state.moveSelection(5, wrap = false)
        assertEquals("tool9", state.uiState.selectedId())

        state.moveSelection(-20, wrap = false)
        assertEquals("tool1", state.uiState.selectedId())
    }

    @Test
    fun `home and end select the first and the last item`() {
        val state = ToolWindowsPopupState(listOf(item("Alpha"), item("Bravo"), item("Charlie")), emptyList())

        state.selectLast()
        assertEquals("Charlie", state.uiState.selectedId())

        state.selectFirst()
        assertEquals("Alpha", state.uiState.selectedId())
    }

    @Test
    fun `search resets the selection to the first result`() {
        val state = ToolWindowsPopupState(listOf(item("alpha", title = "Alpha"), item("terminal", title = "Terminal")), emptyList())
        state.moveSelection(1)
        assertEquals("terminal", state.uiState.selectedId())

        state.search.setTextAndPlaceCursorAtEnd("alpha")

        assertEquals(listOf("alpha"), state.uiState.ids(Matches))
        assertEquals("alpha", state.uiState.selectedId())
    }

    @Test
    fun `a focused tool window that matches best is selected while searching`() {
        val state = ToolWindowsPopupState(
            items = listOf(item("Terminal", isVisible = true, isActive = true), item("Project")),
            recentIds = emptyList(),
        )

        state.search.setTextAndPlaceCursorAtEnd("term")

        assertEquals("Terminal", state.uiState.selectedId())
    }

    @Test
    fun `the selection made for a query is kept while the query stays the same`() {
        val state = ToolWindowsPopupState(listOf(item("Logging"), item("Git")), emptyList())
        state.search.setTextAndPlaceCursorAtEnd("gi")

        state.moveSelection(1)

        assertEquals("Logging", state.uiState.selectedId())
    }

    @Test
    fun `search results form one list ranked by match quality regardless of usage`() {
        val state = ToolWindowsPopupState(
            items = listOf(item("Logging", isVisible = true), item("Git"), item("Terminal")),
            recentIds = listOf("Logging"),
        )

        state.search.setTextAndPlaceCursorAtEnd("gi")

        assertEquals(listOf(Matches), state.uiState.groups.map(ToolWindowGroup::kind))
        assertEquals(listOf("Git", "Logging"), state.uiState.ids(Matches))
        assertEquals("Git", state.uiState.selectedId())
    }

    @Test
    fun `matched title fragments are highlighted`() {
        val state = ToolWindowsPopupState(listOf(item("Terminal"), item("Git")), emptyList())

        state.search.setTextAndPlaceCursorAtEnd("term")

        val matched = state.uiState.selectableEntries.single()
        assertEquals("Terminal", matched.item.id)
        assertEquals(listOf(0..3), matched.highlights)
    }

    @Test
    fun `a tool window can be found by its id without highlighting the title`() {
        val state = ToolWindowsPopupState(listOf(item("Debug", title = "Run"), item("Git")), emptyList())

        state.search.setTextAndPlaceCursorAtEnd("debug")

        val matched = state.uiState.selectableEntries.single()
        assertEquals("Debug", matched.item.id)
        assertEquals(emptyList<IntRange>(), matched.highlights)
    }

    @Test
    fun `a query does not match across the boundary between the title and the id`() {
        val state = ToolWindowsPopupState(listOf(item("Database", title = "Data Sources")), emptyList())

        state.search.setTextAndPlaceCursorAtEnd("sources database")

        assertTrue(state.uiState.isEmpty)
    }

    @Test
    fun `typos are tolerated only when nothing matches exactly`() {
        val state = ToolWindowsPopupState(listOf(item("Terminal"), item("Termnal Logs")), emptyList())

        state.search.setTextAndPlaceCursorAtEnd("termnal")
        assertEquals(listOf("Termnal Logs"), state.uiState.ids(Matches))

        state.search.setTextAndPlaceCursorAtEnd("terminl")
        assertEquals(listOf("Terminal"), state.uiState.ids(Matches))
    }

    @Test
    fun `tabs of tool windows are found by their names`() {
        val state = ToolWindowsPopupState(
            items = listOf(
                item("Terminal", tabs = listOf(ToolWindowTab(0, "Local"), ToolWindowTab(1, "server"))),
                item("Services"),
            ),
            recentIds = emptyList(),
        )

        state.search.setTextAndPlaceCursorAtEnd("serv")

        val entries = state.uiState.selectableEntries
        assertEquals(setOf("server" to "Terminal", "Services" to "Services"), entries.map { it.title to it.item.id }.toSet())
        assertEquals(setOf("tab:1:Terminal", "window:Services"), entries.map(ToolWindowEntry::key).toSet())
    }

    @Test
    fun `tabs are hidden while the search is empty and for unavailable tool windows`() {
        val state = ToolWindowsPopupState(
            items = listOf(
                item("Terminal", tabs = listOf(ToolWindowTab(0, "server"))),
                item("Run", isAvailable = false, tabs = listOf(ToolWindowTab(0, "server"))),
            ),
            recentIds = emptyList(),
        )

        assertTrue(state.uiState.groups.flatMap(ToolWindowGroup::entries).all { it.tab == null })

        state.search.setTextAndPlaceCursorAtEnd("server")

        assertEquals(listOf("tab:0:Terminal"), state.uiState.groups.flatMap(ToolWindowGroup::entries).map(ToolWindowEntry::key))
    }

    @Test
    fun `closing a visible item moves it to the top of recent and selects the next active item`() {
        val state = ToolWindowsPopupState(
            items = listOf(item("first", isVisible = true), item("second", isVisible = true), item("old"), item("inactive")),
            recentIds = listOf("first", "second", "old"),
        )
        assertEquals("first", state.uiState.selectedId())

        assertEquals("first", state.closeSelected())

        val ui = state.uiState
        assertEquals(listOf("second"), ui.ids(Active))
        assertEquals(listOf("first", "old"), ui.ids(Recent))
        assertEquals(listOf("inactive"), ui.ids(New))
        assertFalse(ui.selectableEntries.first { it.item.id == "first" }.item.isVisible)
        assertEquals("second", ui.selectedId())
    }

    @Test
    fun `hiding the focused item clears its active flag`() {
        val state = ToolWindowsPopupState(listOf(item("focused", isVisible = true, isActive = true)), emptyList())
        assertTrue(state.uiState.selectedEntry!!.item.isActive)

        assertEquals("focused", state.closeSelected())

        val ui = state.uiState
        assertEquals(emptyList<String>(), ui.ids(Active))
        assertEquals("focused", ui.selectedId())
        assertFalse(ui.selectedEntry!!.item.isActive)
    }

    @Test
    fun `a closed pinned item stays pinned`() {
        val state = ToolWindowsPopupState(
            items = listOf(item("Terminal", isVisible = true), item("Project", isVisible = true)),
            recentIds = listOf("Terminal"),
            pinnedIds = listOf("Terminal"),
        )

        assertEquals("Terminal", state.closeSelected())

        assertEquals(listOf("Terminal"), state.uiState.ids(Pinned))
        assertEquals("Project", state.uiState.selectedId())
    }

    @Test
    fun `closing is ignored for a selected new item`() {
        val state = ToolWindowsPopupState(listOf(item("active", isVisible = true), item("inactive")), emptyList())
        state.moveSelection(1)
        assertEquals("inactive", state.uiState.selectedId())

        assertNull(state.closeSelected())
        assertEquals(listOf("active"), state.uiState.ids(Active))
    }

    @Test
    fun `clearing the search restores the groups`() {
        val state = ToolWindowsPopupState(listOf(item("Git", isVisible = true), item("Terminal")), emptyList())
        state.search.setTextAndPlaceCursorAtEnd("term")
        assertFalse(state.isSearchEmpty)

        state.clearSearch()

        assertTrue(state.isSearchEmpty)
        assertEquals(listOf(Active, New), state.uiState.groups.map(ToolWindowGroup::kind))
    }

    private fun ToolWindowsUiState.ids(kind: ToolWindowGroupKind): List<String> =
        groups.firstOrNull { it.kind == kind }?.entries.orEmpty().map { it.item.id }

    private fun ToolWindowsUiState.selectableIds(): List<String> = selectableEntries.map { it.item.id }

    private fun ToolWindowsUiState.selectedId(): String? = selectedEntry?.item?.id

    private fun item(
        id: String,
        title: String = id,
        isVisible: Boolean = false,
        isActive: Boolean = false,
        isAvailable: Boolean = true,
        tabs: List<ToolWindowTab> = emptyList(),
    ) = ToolWindowItem(
        id = id,
        title = title,
        icon = null,
        isVisible = isVisible,
        isActive = isActive,
        isAvailable = isAvailable,
        tabs = tabs,
    )
}
