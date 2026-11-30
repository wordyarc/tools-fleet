package dev.ashenarx.tools.fleet.ui

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import dev.ashenarx.tools.fleet.ToolWindowItem
import dev.ashenarx.tools.fleet.ToolWindowMatcher

internal enum class ToolWindowGroupKind { Active, Recent, New, Matches }

internal data class ToolWindowGroup(val kind: ToolWindowGroupKind, val items: List<ToolWindowItem>)

internal class ToolWindowsUiState(val groups: List<ToolWindowGroup>, preferredSelectedId: String?) {
    val selectableItems: List<ToolWindowItem> = groups.flatMap(ToolWindowGroup::items).filter(ToolWindowItem::isAvailable)

    val selectedItem: ToolWindowItem? =
        selectableItems.firstOrNull { it.id == preferredSelectedId } ?: selectableItems.firstOrNull()

    val selectedId: String?
        get() = selectedItem?.id

    val isEmpty: Boolean
        get() = groups.isEmpty()
}

@Stable
internal class ToolWindowsPopupState(items: List<ToolWindowItem>, recentIds: List<String>) {
    val search = TextFieldState()

    private var items by mutableStateOf(items)
    private var recentIds by mutableStateOf(recentIds)
    private var selection by mutableStateOf<Selection?>(null)

    private val query: String
        get() = search.text.toString()

    val isSearchEmpty: Boolean
        get() = search.text.isEmpty()

    val uiState: ToolWindowsUiState
        get() {
            val query = query
            return items.toUiState(recentIds, query, selection?.takeIf { it.query == query }?.id)
        }

    fun moveSelection(delta: Int) {
        val state = uiState
        val id = state.selectableItems.moveSelection(state.selectedId, delta) ?: return
        selection = Selection(query, id)
    }

    fun clearSearch() {
        search.setTextAndPlaceCursorAtEnd("")
    }

    fun closeSelected(): String? {
        val before = uiState
        val closing = before.selectedItem?.takeIf(ToolWindowItem::isVisible) ?: return null
        val index = before.selectableItems.filter(ToolWindowItem::isVisible).indexOf(closing)

        items = items.map { if (it.id == closing.id) it.copy(isVisible = false, isActive = false) else it }
        recentIds = listOf(closing.id) + (recentIds - closing.id)

        val after = uiState
        val visible = after.selectableItems.filter(ToolWindowItem::isVisible)
        val next = visible.getOrNull(index) ?: visible.lastOrNull() ?: after.selectableItems.firstOrNull()
        selection = next?.let { Selection(query, it.id) }
        return closing.id
    }

    private data class Selection(val query: String, val id: String)
}

private fun List<ToolWindowItem>.toUiState(
    recentIds: List<String>,
    query: String,
    selectedId: String?,
): ToolWindowsUiState {
    val groups = if (query.isBlank()) groupByUsage(recentIds) else rankMatches(query, recentIds)
    return ToolWindowsUiState(groups.filter { it.items.isNotEmpty() }, selectedId)
}

private fun List<ToolWindowItem>.groupByUsage(recentIds: List<String>): List<ToolWindowGroup> {
    val recent = recentIds.toSet()
    val grouped = sortedWith(usageOrder(recentIds)).groupBy { item ->
        when {
            item.isVisible -> ToolWindowGroupKind.Active
            item.id in recent -> ToolWindowGroupKind.Recent
            else -> ToolWindowGroupKind.New
        }
    }
    return ToolWindowGroupKind.entries.mapNotNull { kind -> grouped[kind]?.let { ToolWindowGroup(kind, it) } }
}

private fun List<ToolWindowItem>.rankMatches(query: String, recentIds: List<String>): List<ToolWindowGroup> {
    val matcher = ToolWindowMatcher(query)
    val matches = mapNotNull { item ->
        matcher.matchOrNull(item.searchText)?.let { match ->
            item.copy(titleHighlights = match.highlights.clampTo(item.title.length)) to match.degree
        }
    }
        .sortedWith(
            compareByDescending<Pair<ToolWindowItem, Int>> { (_, degree) -> degree }
                .thenBy(usageOrder(recentIds)) { (item, _) -> item },
        )
        .map { (item, _) -> item }
    return listOf(ToolWindowGroup(ToolWindowGroupKind.Matches, matches))
}

private fun usageOrder(recentIds: List<String>): Comparator<ToolWindowItem> {
    val recency = recentIds.withIndex().associate { (index, id) -> id to index }
    return compareBy<ToolWindowItem>({ !it.isVisible }, { recency[it.id] ?: Int.MAX_VALUE })
        .thenBy(String.CASE_INSENSITIVE_ORDER, ToolWindowItem::title)
}

private val ToolWindowItem.searchText: String
    get() = "$title $id"

private fun List<IntRange>.clampTo(length: Int): List<IntRange> =
    filter { it.first < length }.map { it.first..minOf(it.last, length - 1) }

private fun List<ToolWindowItem>.moveSelection(currentId: String?, delta: Int): String? {
    if (isEmpty()) return null
    val current = indexOfFirst { it.id == currentId }
    if (current < 0) return first().id

    return this[Math.floorMod(current + delta, size)].id
}
