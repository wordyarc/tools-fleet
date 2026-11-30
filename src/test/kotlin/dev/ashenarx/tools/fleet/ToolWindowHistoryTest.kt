package dev.ashenarx.tools.fleet

import com.intellij.testFramework.junit5.TestApplication
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

@TestApplication
class ToolWindowHistoryTest {

    @Test
    fun `tool windows visible on the first event are recorded`() {
        val history = ToolWindowHistory()

        history.onVisibleToolWindowsChanged(setOf("Project", "Terminal"))

        assertEquals(listOf("Project", "Terminal"), history.recentIds)
    }

    @Test
    fun `a tool window that was just hidden becomes the most recent one`() {
        val history = ToolWindowHistory()
        history.onVisibleToolWindowsChanged(setOf("Project"))
        history.onVisibleToolWindowsChanged(setOf("Project", "Terminal"))
        history.onVisibleToolWindowsChanged(setOf("Terminal"))

        assertEquals(listOf("Project", "Terminal"), history.recentIds)
    }

    @Test
    fun `a tool window that was just shown becomes the most recent one`() {
        val history = ToolWindowHistory()
        history.onVisibleToolWindowsChanged(setOf("Project"))
        history.onVisibleToolWindowsChanged(emptySet())
        history.onVisibleToolWindowsChanged(setOf("Terminal"))

        assertEquals(listOf("Terminal", "Project"), history.recentIds)
    }

    @Test
    fun `events without visibility changes keep the order`() {
        val history = ToolWindowHistory()
        history.onVisibleToolWindowsChanged(setOf("Project"))
        history.onVisibleToolWindowsChanged(setOf("Project", "Terminal"))

        history.onVisibleToolWindowsChanged(setOf("Project", "Terminal"))

        assertEquals(listOf("Terminal", "Project"), history.recentIds)
    }

    @Test
    fun `the history is limited in size`() {
        val history = ToolWindowHistory()

        (1..150).forEach { history.onVisibleToolWindowsChanged(setOf("tool$it")) }

        assertEquals(100, history.recentIds.size)
        assertEquals("tool150", history.recentIds.first())
    }
}
