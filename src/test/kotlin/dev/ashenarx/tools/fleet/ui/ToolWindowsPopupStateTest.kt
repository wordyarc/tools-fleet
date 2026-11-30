package dev.ashenarx.tools.fleet.ui

import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import com.intellij.testFramework.junit5.TestApplication
import dev.ashenarx.tools.fleet.ToolWindowItem
import dev.ashenarx.tools.fleet.ui.ToolWindowGroupKind.Active
import dev.ashenarx.tools.fleet.ui.ToolWindowGroupKind.Matches
import dev.ashenarx.tools.fleet.ui.ToolWindowGroupKind.New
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
        assertEquals(listOf("active", "recent", "new"), ui.selectableItems.map(ToolWindowItem::id))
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
    fun `navigation skips unavailable items and wraps in both directions`() {
        val state = ToolWindowsPopupState(
            items = listOf(item("unavailable", isAvailable = false), item("available"), item("active", isVisible = true)),
            recentIds = emptyList(),
        )

        state.moveSelection(-1)
        assertEquals("available", state.uiState.selectedId)

        state.moveSelection(1)
        assertEquals("active", state.uiState.selectedId)

        state.moveSelection(1)
        assertEquals("available", state.uiState.selectedId)
    }

    @Test
    fun `search resets the selection to the first result`() {
        val state = ToolWindowsPopupState(listOf(item("alpha", title = "Alpha"), item("terminal", title = "Terminal")), emptyList())
        state.moveSelection(1)
        assertEquals("terminal", state.uiState.selectedId)

        state.search.setTextAndPlaceCursorAtEnd("alpha")

        assertEquals(listOf("alpha"), state.uiState.ids(Matches))
        assertEquals("alpha", state.uiState.selectedId)
    }

    @Test
    fun `the selection made for a query is kept while the query stays the same`() {
        val state = ToolWindowsPopupState(listOf(item("Logging"), item("Git")), emptyList())
        state.search.setTextAndPlaceCursorAtEnd("gi")

        state.moveSelection(1)

        assertEquals("Logging", state.uiState.selectedId)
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
        assertEquals("Git", state.uiState.selectedId)
    }

    @Test
    fun `matched title fragments are highlighted`() {
        val state = ToolWindowsPopupState(listOf(item("Terminal"), item("Git")), emptyList())

        state.search.setTextAndPlaceCursorAtEnd("term")

        val matched = state.uiState.selectableItems.single()
        assertEquals("Terminal", matched.id)
        assertEquals(listOf(0..3), matched.titleHighlights)
    }

    @Test
    fun `fragments matched in the id are not highlighted in the title`() {
        val state = ToolWindowsPopupState(listOf(item("Debug", title = "Run"), item("Git")), emptyList())

        state.search.setTextAndPlaceCursorAtEnd("debug")

        val matched = state.uiState.selectableItems.single()
        assertEquals("Debug", matched.id)
        assertEquals(emptyList<IntRange>(), matched.titleHighlights)
    }

    @Test
    fun `closing a visible item moves it to the top of recent and selects the next active item`() {
        val state = ToolWindowsPopupState(
            items = listOf(item("first", isVisible = true), item("second", isVisible = true), item("old"), item("inactive")),
            recentIds = listOf("old"),
        )

        assertEquals("first", state.closeSelected())

        val ui = state.uiState
        assertEquals(listOf("second"), ui.ids(Active))
        assertEquals(listOf("first", "old"), ui.ids(Recent))
        assertEquals(listOf("inactive"), ui.ids(New))
        assertFalse(ui.selectableItems.first { it.id == "first" }.isVisible)
        assertEquals("second", ui.selectedId)
    }

    @Test
    fun `hiding the focused item clears its active flag`() {
        val state = ToolWindowsPopupState(listOf(item("focused", isVisible = true, isActive = true)), emptyList())
        assertTrue(state.uiState.selectedItem!!.isActive)

        assertEquals("focused", state.closeSelected())

        val ui = state.uiState
        assertEquals(emptyList<String>(), ui.ids(Active))
        assertEquals("focused", ui.selectedId)
        assertFalse(ui.selectedItem!!.isActive)
    }

    @Test
    fun `closing is ignored for a selected new item`() {
        val state = ToolWindowsPopupState(listOf(item("active", isVisible = true), item("inactive")), emptyList())
        state.moveSelection(1)
        assertEquals("inactive", state.uiState.selectedId)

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
        groups.firstOrNull { it.kind == kind }?.items.orEmpty().map(ToolWindowItem::id)

    private fun item(
        id: String,
        title: String = id,
        isVisible: Boolean = false,
        isActive: Boolean = false,
        isAvailable: Boolean = true,
    ) = ToolWindowItem(
        id = id,
        title = title,
        icon = null,
        isVisible = isVisible,
        isActive = isActive,
        isAvailable = isAvailable,
    )
}
