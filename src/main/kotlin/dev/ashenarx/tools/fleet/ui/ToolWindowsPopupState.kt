package dev.ashenarx.tools.fleet.ui

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import dev.ashenarx.tools.fleet.ToolWindowItem
import dev.ashenarx.tools.fleet.ToolWindowMatch
import dev.ashenarx.tools.fleet.ToolWindowMatcher
import dev.ashenarx.tools.fleet.ToolWindowTab
import javax.swing.Icon

internal enum class ToolWindowGroupKind { Pinned, Active, Recent, New, Matches }

internal data class ToolWindowEntry(
    val item: ToolWindowItem,
    val tab: ToolWindowTab? = null,
    val highlights: List<IntRange> = emptyList(),
) {
    val key: String
        get() = tab?.let { "tab:${it.index}:${item.id}" } ?: "window:${item.id}"

    val title: String
        get() = tab?.name ?: item.title

    val icon: Icon?
        get() = tab?.icon ?: item.icon

    val isSelectable: Boolean
        get() = item.isAvailable

    val isVisibleToolWindow: Boolean
        get() = tab == null && item.isVisible
}

internal data class ToolWindowGroup(val kind: ToolWindowGroupKind, val entries: List<ToolWindowEntry>)

internal class ToolWindowsUiState(val groups: List<ToolWindowGroup>, preferredKey: String?) {
    val selectableEntries: List<ToolWindowEntry> =
        groups.flatMap(ToolWindowGroup::entries).filter(ToolWindowEntry::isSelectable)

    val selectedEntry: ToolWindowEntry? =
        selectableEntries.firstOrNull { it.key == preferredKey } ?: selectableEntries.firstOrNull()

    val selectedKey: String?
        get() = selectedEntry?.key

    val isEmpty: Boolean
        get() = groups.isEmpty()
}

@Stable
internal class ToolWindowsPopupState(
    items: List<ToolWindowItem>,
    recentIds: List<String>,
    private val pinnedIds: List<String> = emptyList(),
) {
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
            val selectedKey = selection?.takeIf { it.query == query }?.key
            return if (query.isBlank()) {
                items.groupByUsage(recentIds, pinnedIds, selectedKey)
            } else {
                items.rankMatches(query, recentIds, pinnedIds, selectedKey)
            }
        }

    fun moveSelection(delta: Int, wrap: Boolean = true) {
        val state = uiState
        val entries = state.selectableEntries
        val current = entries.indexOfFirst { it.key == state.selectedKey }
        if (current < 0) return

        val target = if (wrap) Math.floorMod(current + delta, entries.size) else (current + delta).coerceIn(entries.indices)
        select(entries[target])
    }

    fun selectFirst() {
        uiState.selectableEntries.firstOrNull()?.let(::select)
    }

    fun selectLast() {
        uiState.selectableEntries.lastOrNull()?.let(::select)
    }

    fun clearSearch() {
        search.setTextAndPlaceCursorAtEnd("")
    }

    fun closeSelected(): String? {
        val before = uiState
        val closing = before.selectedEntry?.takeIf(ToolWindowEntry::isVisibleToolWindow)?.item ?: return null
        val index = before.visibleToolWindows().indexOfFirst { it.item.id == closing.id }

        items = items.map { if (it.id == closing.id) it.copy(isVisible = false, isActive = false) else it }
        recentIds = listOf(closing.id) + (recentIds - closing.id)

        val after = uiState
        val visible = after.visibleToolWindows()
        val next = visible.getOrNull(index) ?: visible.lastOrNull() ?: after.selectableEntries.firstOrNull()
        selection = next?.let { Selection(query, it.key) }
        return closing.id
    }

    private fun select(entry: ToolWindowEntry) {
        selection = Selection(query, entry.key)
    }

    private data class Selection(val query: String, val key: String)
}

private fun ToolWindowsUiState.visibleToolWindows(): List<ToolWindowEntry> =
    selectableEntries.filter(ToolWindowEntry::isVisibleToolWindow)

private fun List<ToolWindowItem>.groupByUsage(
    recentIds: List<String>,
    pinnedIds: List<String>,
    selectedKey: String?,
): ToolWindowsUiState {
    val byId = associateBy(ToolWindowItem::id)
    val pinned = pinnedIds.distinct().mapNotNull(byId::get)
    val pinnedSet = pinned.mapTo(HashSet(), ToolWindowItem::id)
    val recent = recentIds.toSet()
    val grouped = filterNot { it.id in pinnedSet }
        .sortedWith(usageOrder(recentIds))
        .groupBy { item ->
            when {
                item.isVisible -> ToolWindowGroupKind.Active
                item.id in recent -> ToolWindowGroupKind.Recent
                else -> ToolWindowGroupKind.New
            }
        }
    val groups = buildList {
        add(ToolWindowGroup(ToolWindowGroupKind.Pinned, pinned.map(::ToolWindowEntry)))
        listOf(ToolWindowGroupKind.Active, ToolWindowGroupKind.Recent, ToolWindowGroupKind.New).forEach { kind ->
            add(ToolWindowGroup(kind, grouped[kind].orEmpty().map(::ToolWindowEntry)))
        }
    }.filter { it.entries.isNotEmpty() }

    val previous = recentIds.firstNotNullOfOrNull { id -> byId[id]?.takeIf(ToolWindowItem::isPreviousCandidate) }
        ?.let(::ToolWindowEntry)
        ?: groups.flatMap(ToolWindowGroup::entries).firstOrNull { it.item.isPreviousCandidate }
    return ToolWindowsUiState(groups, selectedKey ?: previous?.key)
}

private val ToolWindowItem.isPreviousCandidate: Boolean
    get() = isAvailable && !isActive

private fun List<ToolWindowItem>.rankMatches(
    query: String,
    recentIds: List<String>,
    pinnedIds: List<String>,
    selectedKey: String?,
): ToolWindowsUiState {
    val candidates = flatMap { item ->
        listOf(ToolWindowEntry(item)) + if (item.isAvailable) item.tabs.map { ToolWindowEntry(item, it) } else emptyList()
    }
    val matches = candidates.matchAll(ToolWindowMatcher(query))
        .ifEmpty { candidates.matchAll(ToolWindowMatcher(query, typoTolerant = true)) }
    val entries = matches
        .sortedWith(
            compareByDescending<RankedEntry> { it.degree }
                .thenBy(usageOrder(recentIds, pinnedIds)) { it.entry.item }
                .thenBy { it.entry.tab?.index ?: -1 },
        )
        .map(RankedEntry::entry)
    val groups = listOf(ToolWindowGroup(ToolWindowGroupKind.Matches, entries)).filter { it.entries.isNotEmpty() }
    return ToolWindowsUiState(groups, selectedKey)
}

private class RankedEntry(val entry: ToolWindowEntry, val degree: Int)

private fun List<ToolWindowEntry>.matchAll(matcher: ToolWindowMatcher): List<RankedEntry> = mapNotNull { entry ->
    val titleMatch = matcher.matchOrNull(entry.title)
    val idMatch = entry.alternativeTitle?.let(matcher::matchOrNull)
    val degree = listOfNotNull(titleMatch, idMatch).maxOfOrNull(ToolWindowMatch::degree) ?: return@mapNotNull null
    RankedEntry(entry.copy(highlights = titleMatch?.highlights.orEmpty()), degree)
}

private val ToolWindowEntry.alternativeTitle: String?
    get() = item.id.takeIf { tab == null && !it.equals(item.title, ignoreCase = true) }

private fun usageOrder(recentIds: List<String>, pinnedIds: List<String> = emptyList()): Comparator<ToolWindowItem> {
    val recency = recentIds.withIndex().associate { (index, id) -> id to index }
    val pinned = pinnedIds.toSet()
    return compareBy<ToolWindowItem>({ it.id !in pinned }, { !it.isVisible }, { recency[it.id] ?: Int.MAX_VALUE })
        .thenBy(String.CASE_INSENSITIVE_ORDER, ToolWindowItem::title)
}
