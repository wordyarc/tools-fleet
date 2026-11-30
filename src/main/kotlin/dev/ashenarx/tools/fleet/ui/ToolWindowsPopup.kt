package dev.ashenarx.tools.fleet.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.intellij.ui.Gray
import com.intellij.ui.JBColor
import com.intellij.util.ui.JBUI
import com.intellij.util.ui.UIUtil
import dev.ashenarx.tools.fleet.ToolWindowItem
import dev.ashenarx.tools.fleet.ToolsFleetBundle
import org.jetbrains.jewel.bridge.toComposeColor
import org.jetbrains.jewel.foundation.theme.JewelTheme
import org.jetbrains.jewel.ui.component.Text
import org.jetbrains.jewel.ui.component.TextField
import org.jetbrains.jewel.ui.theme.simpleListItemStyle
import java.awt.RenderingHints
import java.awt.image.BufferedImage
import kotlin.math.max
import javax.swing.Icon as SwingIcon

private val ICON_SIZE = 16.dp

@Composable
internal fun ToolWindowsPopup(
    state: ToolWindowsPopupState,
    onClose: () -> Unit,
    onCloseToolWindow: (String) -> Unit,
    onSelect: (ToolWindowItem) -> Unit,
) {
    val uiState = state.uiState
    val rows = remember(uiState.groups) { uiState.toRows() }
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) { focusRequester.requestFocus() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .onPreviewKeyEvent { event ->
                event.type == KeyEventType.KeyDown &&
                    state.handleKey(event.key, onClose, onCloseToolWindow, onSelect)
            }
            .pointerInput(focusRequester) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    focusRequester.requestFocus()
                }
            }
            .background(JewelTheme.globalColors.panelBackground)
            .padding(horizontal = 10.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(ToolsFleetBundle.message("popup.title"), modifier = Modifier.padding(horizontal = 4.dp))

        TextField(
            state = state.search,
            placeholder = { Text(ToolsFleetBundle.message("popup.search.placeholder")) },
            modifier = Modifier
                .fillMaxWidth()
                .focusRequester(focusRequester),
        )

        if (uiState.isEmpty) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    text = ToolsFleetBundle.message("popup.empty"),
                    color = JewelTheme.globalColors.text.disabled,
                )
            }
        } else {
            ToolWindowRows(
                rows = rows,
                selectedId = uiState.selectedId,
                onSelect = onSelect,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

private fun ToolWindowsPopupState.handleKey(
    key: Key,
    onClose: () -> Unit,
    onCloseToolWindow: (String) -> Unit,
    onSelect: (ToolWindowItem) -> Unit,
): Boolean = when (key) {
    Key.DirectionDown -> {
        moveSelection(1)
        true
    }

    Key.DirectionUp -> {
        moveSelection(-1)
        true
    }

    Key.Enter -> {
        uiState.selectedItem?.let(onSelect)
        true
    }

    Key.Delete, Key.Backspace -> {
        if (isSearchEmpty) {
            closeSelected()?.let(onCloseToolWindow)
            true
        } else {
            false
        }
    }

    Key.Escape -> {
        if (isSearchEmpty) onClose() else clearSearch()
        true
    }

    Key.Tab -> true

    else -> false
}

@Composable
private fun ToolWindowRows(
    rows: List<PopupRow>,
    selectedId: String?,
    onSelect: (ToolWindowItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = remember(JewelTheme.isDark) { RowColors.fromTheme() }
    val listState = rememberLazyListState()
    LaunchedEffect(rows, selectedId) {
        val index = rows.indexOfFirst { it is PopupRow.Item && it.value.id == selectedId }
        val visibleItems = listState.layoutInfo.visibleItemsInfo
        if (index >= 0 && visibleItems.isNotEmpty() && visibleItems.none { it.index == index }) {
            listState.scrollToItem(index)
        }
    }

    LazyColumn(state = listState, modifier = modifier) {
        items(rows, key = PopupRow::key) { row ->
            when (row) {
                is PopupRow.Section -> SectionTitle(row.title)
                is PopupRow.Item -> ToolWindowRow(
                    item = row.value,
                    selected = row.value.id == selectedId,
                    colors = colors,
                    onClick = { if (row.value.isAvailable) onSelect(row.value) },
                )
            }
        }
    }
}

@Composable
private fun SectionTitle(title: String) {
    Text(
        text = title,
        color = JewelTheme.globalColors.text.disabled,
        modifier = Modifier.padding(start = 6.dp, top = 8.dp, bottom = 4.dp),
    )
}

@Composable
private fun ToolWindowRow(item: ToolWindowItem, selected: Boolean, colors: RowColors, onClick: () -> Unit) {
    val style = JewelTheme.simpleListItemStyle
    val interactionSource = remember { MutableInteractionSource() }
    val hovered by interactionSource.collectIsHoveredAsState()
    val background = when {
        selected -> colors.selectedBackground
        hovered && item.isAvailable -> colors.hoverBackground
        else -> Color.Transparent
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(JewelTheme.globalMetrics.rowHeight)
            .alpha(if (item.isAvailable) 1f else 0.5f)
            .padding(horizontal = 2.dp)
            .background(background, RoundedCornerShape(style.metrics.selectionBackgroundCornerSize))
            .hoverable(interactionSource, enabled = item.isAvailable)
            .focusProperties { canFocus = false }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = item.isAvailable,
                onClick = onClick,
            )
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ToolWindowIcon(item.icon)
        Spacer(Modifier.width(8.dp))

        val title = remember(item, colors) { item.highlightedTitle(colors) }
        Text(
            text = title,
            color = if (selected) colors.selectedContent else Color.Unspecified,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )

        item.shortcut?.let { shortcut ->
            Spacer(Modifier.width(8.dp))
            Text(
                text = shortcut,
                color = if (selected) colors.selectedContent else JewelTheme.globalColors.text.info,
                maxLines = 1,
            )
        }
    }
}

@Immutable
private class RowColors(
    val selectedBackground: Color,
    val selectedContent: Color,
    val hoverBackground: Color,
    val matchBackground: Color,
    val matchContent: Color,
) {
    companion object {
        fun fromTheme(): RowColors = RowColors(
            selectedBackground = JBUI.CurrentTheme.List.Selection.background(true).toComposeColor(),
            selectedContent = JBUI.CurrentTheme.List.Selection.foreground(true).toComposeColor(),
            hoverBackground = JBUI.CurrentTheme.List.Hover.background(true).toComposeColor(),
            matchBackground = UIUtil.getSearchMatchGradientStartColor().toComposeColor(),
            matchContent = JBColor(Gray._50, Gray._0).toComposeColor(),
        )
    }
}

private fun ToolWindowItem.highlightedTitle(colors: RowColors): AnnotatedString {
    if (titleHighlights.isEmpty()) return AnnotatedString(title)

    val style = SpanStyle(
        color = colors.matchContent,
        background = colors.matchBackground,
        fontWeight = FontWeight.Bold,
    )
    return buildAnnotatedString {
        append(title)
        titleHighlights.forEach { addStyle(style, it.first, it.last + 1) }
    }
}

@Composable
private fun ToolWindowIcon(icon: SwingIcon?) {
    val sizePx = with(LocalDensity.current) { ICON_SIZE.roundToPx() }
    val bitmap = remember(icon, sizePx) { icon?.rasterize(sizePx)?.toComposeImageBitmap() }
    if (bitmap == null) {
        Spacer(Modifier.size(ICON_SIZE))
    } else {
        Image(bitmap = bitmap, contentDescription = null, modifier = Modifier.size(ICON_SIZE))
    }
}

internal fun SwingIcon.rasterize(sizePx: Int): BufferedImage? {
    val iconSize = max(iconWidth, iconHeight)
    if (iconSize <= 0 || sizePx <= 0) return null

    return runCatching {
        val image = BufferedImage(sizePx, sizePx, BufferedImage.TYPE_INT_ARGB)
        val graphics = image.createGraphics()
        try {
            graphics.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY)
            graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
            val scale = sizePx.toDouble() / iconSize
            graphics.scale(scale, scale)
            paintIcon(null, graphics, (iconSize - iconWidth) / 2, (iconSize - iconHeight) / 2)
        } finally {
            graphics.dispose()
        }
        image
    }.getOrNull()
}

private sealed interface PopupRow {
    val key: String

    data class Section(val title: String) : PopupRow {
        override val key: String = "section:$title"
    }

    data class Item(val value: ToolWindowItem) : PopupRow {
        override val key: String = "item:${value.id}"
    }
}

private fun ToolWindowsUiState.toRows(): List<PopupRow> = buildList {
    groups.forEach { group ->
        group.kind.title()?.let { add(PopupRow.Section(it)) }
        group.items.mapTo(this, PopupRow::Item)
    }
}

private fun ToolWindowGroupKind.title(): String? = when (this) {
    ToolWindowGroupKind.Active -> ToolsFleetBundle.message("popup.section.active")
    ToolWindowGroupKind.Recent -> ToolsFleetBundle.message("popup.section.recent")
    ToolWindowGroupKind.New -> ToolsFleetBundle.message("popup.section.new")
    ToolWindowGroupKind.Matches -> null
}
