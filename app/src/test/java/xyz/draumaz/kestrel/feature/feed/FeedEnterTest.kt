package xyz.draumaz.kestrel.feature.feed

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FeedEnterTest {
    @Test
    fun `subreddit keys auto refresh on entry but frontpage, custom feeds and the main tab do not`() {
        assertTrue(isSubredditKey("pics", ""))
        assertTrue(isSubredditKey("all", ""))
        assertFalse(isSubredditKey("", ""))
        assertFalse(isSubredditKey("m::me::feed", ""))
        assertFalse(isSubredditKey("all", "all"))
    }
}
