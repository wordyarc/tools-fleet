package dev.ashenarx.tools.fleet

import com.intellij.testFramework.junit5.TestApplication
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

@TestApplication
class ToolWindowHistoryTest {

    @Test
    fun `tool windows visible on the first event are recorded`() {
        val history = ToolWindowHistory()

        history.record(setOf("Project", "Terminal"), lastActiveId = null)

        assertEquals(listOf("Project", "Terminal"), history.recentIds)
    }

    @Test
    fun `a tool window that was just hidden becomes the most recent one`() {
        val history = ToolWindowHistory()
        history.record(setOf("Project"), lastActiveId = null)
        history.record(setOf("Project", "Terminal"), lastActiveId = null)
        history.record(setOf("Terminal"), lastActiveId = null)

        assertEquals(listOf("Project", "Terminal"), history.recentIds)
    }

    @Test
    fun `a tool window that was just shown becomes the most recent one`() {
        val history = ToolWindowHistory()
        history.record(setOf("Project"), lastActiveId = null)
        history.record(emptySet(), lastActiveId = null)
        history.record(setOf("Terminal"), lastActiveId = null)

        assertEquals(listOf("Terminal", "Project"), history.recentIds)
    }

    @Test
    fun `a tool window that was just activated becomes the most recent one`() {
        val history = ToolWindowHistory()
        history.record(setOf("Project", "Terminal"), lastActiveId = "Terminal")

        history.record(setOf("Project", "Terminal"), lastActiveId = "Project")

        assertEquals(listOf("Project", "Terminal"), history.recentIds)
    }

    @Test
    fun `events without visibility or activation changes keep the order`() {
        val history = ToolWindowHistory()
        history.record(setOf("Project"), lastActiveId = "Project")
        history.record(setOf("Project", "Terminal"), lastActiveId = "Project")

        history.record(setOf("Project", "Terminal"), lastActiveId = "Project")

        assertEquals(listOf("Terminal", "Project"), history.recentIds)
    }

    @Test
    fun `the history is limited in size`() {
        val history = ToolWindowHistory()

        (1..150).forEach { history.record(setOf("tool$it"), lastActiveId = null) }

        assertEquals(100, history.recentIds.size)
        assertEquals("tool150", history.recentIds.first())
    }
}
