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
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.isSecondaryPressed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.intellij.openapi.keymap.KeymapUtil
import com.intellij.ui.Gray
import com.intellij.ui.JBColor
import com.intellij.util.ui.JBUI
import com.intellij.util.ui.UIUtil
import dev.ashenarx.tools.fleet.ToolsFleetBundle
import org.jetbrains.jewel.bridge.toComposeColor
import org.jetbrains.jewel.foundation.theme.JewelTheme
import org.jetbrains.jewel.ui.component.Link
import org.jetbrains.jewel.ui.component.Text
import org.jetbrains.jewel.ui.component.TextField
import org.jetbrains.jewel.ui.theme.simpleListItemStyle
import java.awt.RenderingHints
import java.awt.event.InputEvent
import java.awt.image.BufferedImage
import javax.swing.KeyStroke
import kotlin.math.max
import java.awt.event.KeyEvent as AwtKeyEvent
import javax.swing.Icon as SwingIcon

private val ICON_SIZE = 16.dp

@Composable
internal fun ToolWindowsPopup(
    state: ToolWindowsPopupState,
    footerLinks: List<FooterLink>,
    onCommand: (PopupCommand) -> Unit,
    onClose: () -> Unit,
    onCloseToolWindow: (String) -> Unit,
) {
    val uiState = state.uiState
    val rows = remember(uiState.groups) { uiState.toRows() }
    val focusRequester = remember { FocusRequester() }
    val listState = rememberLazyListState()
    LaunchedEffect(Unit) { focusRequester.requestFocus() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .onPreviewKeyEvent { event ->
                event.type == KeyEventType.KeyDown &&
                    state.handleKey(event, listState.pageSize(), onCommand, onClose, onCloseToolWindow)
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

        Box(Modifier.fillMaxWidth().weight(1f)) {
            if (uiState.isEmpty) {
                Text(
                    text = ToolsFleetBundle.message("popup.empty"),
                    color = JewelTheme.globalColors.text.disabled,
                    modifier = Modifier.align(Alignment.Center),
                )
            } else {
                ToolWindowRows(
                    rows = rows,
                    selectedKey = uiState.selectedKey,
                    listState = listState,
                    onCommand = onCommand,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }

        Footer(links = footerLinks, onCommand = onCommand)
    }
}

private fun ToolWindowsPopupState.handleKey(
    event: KeyEvent,
    pageSize: Int,
    onCommand: (PopupCommand) -> Unit,
    onClose: () -> Unit,
    onCloseToolWindow: (String) -> Unit,
): Boolean {
    when (event.key) {
        Key.DirectionDown -> moveSelection(1)
        Key.DirectionUp -> moveSelection(-1)
        Key.PageDown -> moveSelection(pageSize, wrap = false)
        Key.PageUp -> moveSelection(-pageSize, wrap = false)
        Key.MoveHome -> selectFirst()
        Key.MoveEnd -> selectLast()
        Key.Enter, Key.NumPadEnter -> uiState.selectedEntry?.let { onCommand(it.commandFor(event)) }
        Key.Delete, Key.Backspace -> {
            if (!isSearchEmpty) return false
            closeSelected()?.let(onCloseToolWindow)
        }

        Key.Escape -> if (isSearchEmpty) onClose() else clearSearch()
        Key.Tab -> Unit
        else -> return false
    }
    return true
}

private fun ToolWindowEntry.commandFor(event: KeyEvent): PopupCommand = when {
    event.isAltPressed -> PopupCommand.ShowActions(this)
    event.isShiftPressed -> PopupCommand.Open(this, focus = false)
    else -> PopupCommand.Open(this, focus = true)
}

private fun LazyListState.pageSize(): Int = (layoutInfo.visibleItemsInfo.size - 1).coerceAtLeast(1)

@Composable
private fun ToolWindowRows(
    rows: List<PopupRow>,
    selectedKey: String?,
    listState: LazyListState,
    onCommand: (PopupCommand) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = remember(JewelTheme.isDark) { RowColors.fromTheme() }
    LaunchedEffect(rows, selectedKey) {
        val index = rows.indexOfFirst { it is PopupRow.Entry && it.entry.key == selectedKey }
        val visibleItems = listState.layoutInfo.visibleItemsInfo
        if (index >= 0 && visibleItems.isNotEmpty() && visibleItems.none { it.index == index }) {
            listState.scrollToItem(index)
        }
    }

    LazyColumn(state = listState, modifier = modifier) {
        items(rows, key = PopupRow::key) { row ->
            when (row) {
                is PopupRow.Section -> SectionTitle(row.title)
                is PopupRow.Entry -> ToolWindowRow(
                    row = row,
                    selected = row.entry.key == selectedKey,
                    colors = colors,
                    onCommand = onCommand,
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
private fun ToolWindowRow(row: PopupRow.Entry, selected: Boolean, colors: RowColors, onCommand: (PopupCommand) -> Unit) {
    val entry = row.entry
    val style = JewelTheme.simpleListItemStyle
    val interactionSource = remember { MutableInteractionSource() }
    val hovered by interactionSource.collectIsHoveredAsState()
    val currentEntry by rememberUpdatedState(entry)
    val background = when {
        selected -> colors.selectedBackground
        hovered && entry.isSelectable -> colors.hoverBackground
        else -> Color.Transparent
    }
    val showsVisibility = row.showsVisibility && entry.isVisibleToolWindow
    val visibleDescription = ToolsFleetBundle.message("popup.state.visible")

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(JewelTheme.globalMetrics.rowHeight)
            .alpha(if (entry.isSelectable) 1f else 0.5f)
            .padding(horizontal = 2.dp)
            .background(background, RoundedCornerShape(style.metrics.selectionBackgroundCornerSize))
            .semantics(mergeDescendants = true) {
                this.selected = selected
                if (entry.item.isVisible) stateDescription = visibleDescription
            }
            .hoverable(interactionSource, enabled = entry.isSelectable)
            .pointerInput(entry.isSelectable) {
                if (!entry.isSelectable) return@pointerInput
                awaitEachGesture {
                    val event = awaitPointerEvent()
                    if (event.type == PointerEventType.Press && event.buttons.isSecondaryPressed) {
                        event.changes.forEach(PointerInputChange::consume)
                        onCommand(PopupCommand.ShowActions(currentEntry))
                    }
                }
            }
            .focusProperties { canFocus = false }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = entry.isSelectable,
                onClick = { onCommand(PopupCommand.Open(currentEntry, focus = true)) },
            )
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ToolWindowIcon(entry.icon)
        Spacer(Modifier.width(8.dp))

        Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
            val title = remember(entry, colors) { entry.highlightedTitle(colors) }
            Text(
                text = title,
                color = if (selected) colors.selectedContent else Color.Unspecified,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
            )

            if (showsVisibility) {
                Spacer(Modifier.width(6.dp))
                Box(
                    Modifier
                        .size(6.dp)
                        .background(if (selected) colors.selectedContent else colors.visibleMarker, CircleShape),
                )
            }
        }

        val secondary = if (entry.tab != null) entry.item.title else entry.item.shortcut
        secondary?.let { text ->
            Spacer(Modifier.width(8.dp))
            Text(
                text = text,
                color = if (selected) colors.selectedContent else JewelTheme.globalColors.text.info,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun Footer(links: List<FooterLink>, onCommand: (PopupCommand) -> Unit) {
    val hint = remember { popupHint() }
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        links.forEach { link ->
            Link(
                text = link.text,
                onClick = { onCommand(PopupCommand.RunAction(link.actionId)) },
                enabled = link.isEnabled,
                modifier = Modifier.focusProperties { canFocus = false },
            )
        }
        Text(
            text = hint,
            color = JewelTheme.globalColors.text.info,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1f),
        )
    }
}

private fun popupHint(): String {
    fun enterWith(modifier: Int) = KeymapUtil.getKeystrokeText(KeyStroke.getKeyStroke(AwtKeyEvent.VK_ENTER, modifier))
    return ToolsFleetBundle.message(
        "popup.hint",
        enterWith(InputEvent.SHIFT_DOWN_MASK),
        enterWith(InputEvent.ALT_DOWN_MASK),
    )
}

@Immutable
private class RowColors(
    val selectedBackground: Color,
    val selectedContent: Color,
    val hoverBackground: Color,
    val matchBackground: Color,
    val matchContent: Color,
    val visibleMarker: Color,
) {
    companion object {
        fun fromTheme(): RowColors = RowColors(
            selectedBackground = JBUI.CurrentTheme.List.Selection.background(true).toComposeColor(),
            selectedContent = JBUI.CurrentTheme.List.Selection.foreground(true).toComposeColor(),
            hoverBackground = JBUI.CurrentTheme.List.Hover.background(true).toComposeColor(),
            matchBackground = UIUtil.getSearchMatchGradientStartColor().toComposeColor(),
            matchContent = JBColor(Gray._50, Gray._0).toComposeColor(),
            visibleMarker = JBUI.CurrentTheme.Focus.focusColor().toComposeColor(),
        )
    }
}

private fun ToolWindowEntry.highlightedTitle(colors: RowColors): AnnotatedString {
    if (highlights.isEmpty()) return AnnotatedString(title)

    val style = SpanStyle(
        color = colors.matchContent,
        background = colors.matchBackground,
        fontWeight = FontWeight.Bold,
    )
    return buildAnnotatedString {
        append(title)
        highlights.forEach { addStyle(style, it.first, it.last + 1) }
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

    data class Section(val kind: ToolWindowGroupKind, val title: String) : PopupRow {
        override val key: String = "section:$kind"
    }

    data class Entry(val entry: ToolWindowEntry, val showsVisibility: Boolean) : PopupRow {
        override val key: String = entry.key
    }
}

private fun ToolWindowsUiState.toRows(): List<PopupRow> = buildList {
    groups.forEach { group ->
        group.kind.title()?.let { add(PopupRow.Section(group.kind, it)) }
        group.entries.mapTo(this) { PopupRow.Entry(it, showsVisibility = group.kind != ToolWindowGroupKind.Active) }
    }
}

private fun ToolWindowGroupKind.title(): String? = when (this) {
    ToolWindowGroupKind.Pinned -> ToolsFleetBundle.message("popup.section.pinned")
    ToolWindowGroupKind.Active -> ToolsFleetBundle.message("popup.section.active")
    ToolWindowGroupKind.Recent -> ToolsFleetBundle.message("popup.section.recent")
    ToolWindowGroupKind.New -> ToolsFleetBundle.message("popup.section.new")
    ToolWindowGroupKind.Matches -> null
}
