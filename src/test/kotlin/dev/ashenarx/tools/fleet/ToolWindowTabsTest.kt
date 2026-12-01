package dev.ashenarx.tools.fleet

import com.intellij.testFramework.junit5.TestApplication
import com.intellij.ui.content.Content
import com.intellij.ui.content.ContentFactory
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import javax.swing.JPanel

@TestApplication
class ToolWindowTabsTest {

    @Test
    fun `named contents become tabs with their positions`() {
        val tabs = arrayOf(content("Local"), content(""), content("server")).toTabs("Terminal")

        assertEquals(listOf(0 to "Local", 2 to "server"), tabs.map { it.index to it.name })
    }

    @Test
    fun `a single content named after its tool window is not a tab`() {
        assertEquals(emptyList<ToolWindowTab>(), arrayOf(content("Problems")).toTabs("problems"))
    }

    @Test
    fun `a single content with its own name is a tab`() {
        assertEquals(listOf("Local"), arrayOf(content("Local")).toTabs("Terminal").map(ToolWindowTab::name))
    }

    @Test
    fun `markup is removed from tab names`() {
        assertEquals("server", content("<html><b>server</b></html>").tabTitle())
    }

    private fun content(name: String): Content = ContentFactory.getInstance().createContent(JPanel(), name, false)
}
