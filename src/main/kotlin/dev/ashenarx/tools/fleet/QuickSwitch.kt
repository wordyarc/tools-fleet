package dev.ashenarx.tools.fleet

import java.awt.event.InputEvent
import java.awt.event.KeyEvent

private const val HOLD_MODIFIERS =
    InputEvent.ALT_DOWN_MASK or InputEvent.ALT_GRAPH_DOWN_MASK or InputEvent.CTRL_DOWN_MASK or InputEvent.META_DOWN_MASK

internal class QuickSwitch(private val keyCode: Int, private val heldModifiers: Int) {
    private var isHolding = heldModifiers != 0
    private var isCycling = false

    val isEnabled: Boolean
        get() = heldModifiers != 0

    fun onShortcut(): Boolean {
        if (isHolding) isCycling = true
        return isHolding
    }

    fun onKeyPressed(keyCode: Int, modifiers: Int): Boolean {
        val isBackwardShortcut = keyCode == this.keyCode &&
            (modifiers and InputEvent.SHIFT_DOWN_MASK) != 0 &&
            (modifiers and HOLD_MODIFIERS) == heldModifiers
        return isBackwardShortcut && onShortcut()
    }

    fun onKeyReleased(keyCode: Int): Boolean {
        if (!isHolding || (keyCode.modifierMask() and heldModifiers) == 0) return false
        isHolding = false
        return isCycling
    }

    companion object {
        fun from(event: InputEvent?): QuickSwitch =
            if (event is KeyEvent && event.id == KeyEvent.KEY_PRESSED) {
                QuickSwitch(event.keyCode, event.modifiersEx and HOLD_MODIFIERS)
            } else {
                QuickSwitch(KeyEvent.VK_UNDEFINED, 0)
            }
    }
}

private fun Int.modifierMask(): Int = when (this) {
    KeyEvent.VK_ALT -> InputEvent.ALT_DOWN_MASK
    KeyEvent.VK_ALT_GRAPH -> InputEvent.ALT_GRAPH_DOWN_MASK
    KeyEvent.VK_CONTROL -> InputEvent.CTRL_DOWN_MASK
    KeyEvent.VK_META -> InputEvent.META_DOWN_MASK
    else -> 0
}
