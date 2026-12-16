package xyz.draumaz.kestrel.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SwipeActionTest {
    @Test
    fun `vote is not a swipe action`() {
        val keys = SwipeAction.entries.map { it.key }
        assertFalse("upvote" in keys)
        assertFalse("downvote" in keys)
    }

    @Test
    fun `old saved vote swipes load as nothing`() {
        assertEquals(SwipeAction.NONE, SwipeAction.parse("upvote", SwipeAction.NONE))
        assertEquals(SwipeAction.NONE, SwipeAction.parse("downvote", SwipeAction.NONE))
        assertEquals(SwipeAction.NONE, SwipeAction.parse(null, SwipeAction.NONE))
    }

    @Test
    fun `posts and comments default to no swipe action`() {
        val s = Settings()
        assertEquals(SwipeAction.NONE, s.swipePostStart)
        assertEquals(SwipeAction.NONE, s.swipePostEnd)
        assertEquals(SwipeAction.NONE, s.swipeCommentStart)
        assertEquals(SwipeAction.NONE, s.swipeCommentEnd)
        assertTrue(SwipeAction.SAVE in SwipeAction.entries)
    }
}
