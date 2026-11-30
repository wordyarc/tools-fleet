package dev.ashenarx.tools.fleet.ui

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import java.awt.Color
import java.awt.Component
import java.awt.Graphics
import java.awt.image.BufferedImage
import javax.swing.Icon

class IconRasterizationTest {

    @Test
    fun `an icon is rasterized at the device pixel size, not at its logical size`() {
        val image = SolidIcon(16, 16).rasterize(32)!!

        assertEquals(32, image.width)
        assertEquals(32, image.height)
        assertEquals(255, image.alphaAt(0, 0))
        assertEquals(255, image.alphaAt(31, 31))
    }

    @Test
    fun `a smaller icon is scaled up to fill the slot`() {
        val image = SolidIcon(13, 13).rasterize(16)!!

        assertEquals(255, image.alphaAt(0, 0))
        assertEquals(255, image.alphaAt(15, 15))
    }

    @Test
    fun `a narrow icon is centred horizontally`() {
        val image = SolidIcon(8, 16).rasterize(16)!!

        assertEquals(0, image.alphaAt(0, 8))
        assertEquals(255, image.alphaAt(8, 8))
        assertEquals(0, image.alphaAt(15, 8))
    }

    @Test
    fun `an empty icon is not rasterized`() {
        assertNull(SolidIcon(0, 0).rasterize(16))
    }

    private fun BufferedImage.alphaAt(x: Int, y: Int): Int = getRGB(x, y) ushr 24

    private class SolidIcon(private val width: Int, private val height: Int) : Icon {
        override fun paintIcon(c: Component?, g: Graphics, x: Int, y: Int) {
            g.color = Color.RED
            g.fillRect(x, y, width, height)
        }

        override fun getIconWidth(): Int = width

        override fun getIconHeight(): Int = height
    }
}
