package dev.ashenarx.tools.fleet

import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.awt.Component
import java.awt.event.InputEvent.ALT_DOWN_MASK
import java.awt.event.InputEvent.META_DOWN_MASK
import java.awt.event.InputEvent.SHIFT_DOWN_MASK
import java.awt.event.KeyEvent
import java.awt.event.KeyEvent.VK_ALT
import java.awt.event.KeyEvent.VK_F2
import java.awt.event.KeyEvent.VK_META
import java.awt.event.KeyEvent.VK_SHIFT
import java.awt.event.MouseEvent
import javax.swing.JPanel

class QuickSwitchTest {

    @Test
    fun `pressing the shortcut again while its modifiers are held moves the selection`() {
        val quickSwitch = QuickSwitch(VK_F2, META_DOWN_MASK or ALT_DOWN_MASK)

        assertTrue(quickSwitch.onShortcut())
        assertTrue(quickSwitch.onShortcut())
    }

    @Test
    fun `releasing a held modifier after cycling opens the selection`() {
        val quickSwitch = QuickSwitch(VK_F2, META_DOWN_MASK or ALT_DOWN_MASK)
        quickSwitch.onShortcut()

        assertFalse(quickSwitch.onKeyReleased(VK_SHIFT))
        assertTrue(quickSwitch.onKeyReleased(VK_ALT))
        assertFalse(quickSwitch.onKeyReleased(VK_META))
    }

    @Test
    fun `releasing the modifiers without cycling keeps the popup open and the next shortcut closes it`() {
        val quickSwitch = QuickSwitch(VK_F2, META_DOWN_MASK or ALT_DOWN_MASK)

        assertFalse(quickSwitch.onKeyReleased(VK_META))
        assertFalse(quickSwitch.onShortcut())
    }

    @Test
    fun `the shortcut with shift moves the selection back while the modifiers are held`() {
        val quickSwitch = QuickSwitch(VK_F2, META_DOWN_MASK or ALT_DOWN_MASK)

        assertTrue(quickSwitch.onKeyPressed(VK_F2, META_DOWN_MASK or ALT_DOWN_MASK or SHIFT_DOWN_MASK))
        assertFalse(quickSwitch.onKeyPressed(VK_F2, META_DOWN_MASK or ALT_DOWN_MASK))
        assertFalse(quickSwitch.onKeyPressed(VK_F2, META_DOWN_MASK or SHIFT_DOWN_MASK))
        assertTrue(quickSwitch.onKeyReleased(VK_META))
    }

    @Test
    fun `a shortcut without held modifiers does not cycle`() {
        val quickSwitch = QuickSwitch.from(keyEvent(VK_F2, modifiers = 0))

        assertFalse(quickSwitch.isEnabled)
        assertFalse(quickSwitch.onShortcut())
    }

    @Test
    fun `an action invoked with the mouse does not cycle`() {
        val event = MouseEvent(JPanel(), MouseEvent.MOUSE_CLICKED, 0, 0, 0, 0, 1, false)

        assertFalse(QuickSwitch.from(event).isEnabled)
    }

    @Test
    fun `modifiers of the invoking key event are held`() {
        val quickSwitch = QuickSwitch.from(keyEvent(VK_F2, META_DOWN_MASK or ALT_DOWN_MASK or SHIFT_DOWN_MASK))

        assertTrue(quickSwitch.isEnabled)
        assertTrue(quickSwitch.onShortcut())
    }

    private fun keyEvent(keyCode: Int, modifiers: Int, source: Component = JPanel()) =
        KeyEvent(source, KeyEvent.KEY_PRESSED, 0, modifiers, keyCode, KeyEvent.CHAR_UNDEFINED)
}
