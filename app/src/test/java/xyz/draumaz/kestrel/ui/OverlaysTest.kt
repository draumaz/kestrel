package xyz.draumaz.kestrel.ui

import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.yield
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OverlaysTest {
    @Test
    fun `a second modal is ignored while one is open`() = runBlocking {
        try {
            val first = async { Overlays.show<String> { done -> } }
            yield()
            assertEquals(1, Overlays.stack.size)

            val second = async { Overlays.show<String> { done -> } }
            yield()
            assertEquals("only one modal stays open", 1, Overlays.stack.size)
            assertTrue("the second request returns at once", second.isCompleted)
            assertNull(second.await())

            Overlays.launch { done -> }
            assertEquals("launch is ignored too", 1, Overlays.stack.size)

            Overlays.dismissAll()
            assertNull(first.await())
            assertTrue(Overlays.stack.isEmpty())
        } finally {
            Overlays.dismissAll()
        }
    }

    @Test
    fun `launch opens once the stack is empty`() = runBlocking {
        try {
            Overlays.dismissAll()
            Overlays.launch { done -> }
            assertEquals(1, Overlays.stack.size)
            Overlays.launch { done -> }
            assertEquals(1, Overlays.stack.size)
            Overlays.dismissAll()
            assertTrue(Overlays.stack.isEmpty())
        } finally {
            Overlays.dismissAll()
        }
    }
}
