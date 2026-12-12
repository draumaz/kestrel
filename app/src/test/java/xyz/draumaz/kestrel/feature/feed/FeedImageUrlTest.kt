package xyz.draumaz.kestrel.feature.feed

import xyz.draumaz.kestrel.core.AppJson
import xyz.draumaz.kestrel.model.Post
import xyz.draumaz.kestrel.settings.Settings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** A card's picture is a still preview: never the animated GIF a GIF post's url points at. */
class FeedImageUrlTest {
    private fun post(json: String) = Post.fromData(AppJson.parseToJsonElement(json))

    @Test
    fun `a gif post's card image is its mid-res preview`() {
        // Reddit serves a GIF post's preview at every resolution (source 1080px here), so the
        // card takes the smaller copy of the animation and shows one frame of it.
        val p = post(
            """
            {
              "id": "g1", "title": "GIF", "url": "https://i.redd.it/g1.gif", "domain": "i.redd.it",
              "preview": { "images": [ {
                "source": { "url": "https://preview.redd.it/g1.gif?width=1080&s=a", "width": 1080, "height": 1080 },
                "resolutions": [ { "url": "https://preview.redd.it/g1.gif?width=640&s=b", "width": 640, "height": 640 } ],
                "variants": { "mp4": { "source": { "url": "https://preview.redd.it/g1.gif?format=mp4&s=c" } } }
              } ] }
            }
            """,
        )
        assertEquals("https://preview.redd.it/g1.gif?width=640&s=b", feedImageUrl(p, Settings()))
    }

    @Test
    fun `a gif post with no preview has no card image, not the animation`() {
        val p = post("""{ "id": "g2", "title": "GIF", "url": "https://i.redd.it/g2.gif", "domain": "i.redd.it" }""")
        assertNull(feedImageUrl(p, Settings()))
    }

    @Test
    fun `an image post still falls back to its own url`() {
        val p = post("""{ "id": "i1", "title": "PNG", "url": "https://i.redd.it/i1.png", "domain": "i.redd.it" }""")
        assertEquals("https://i.redd.it/i1.png", feedImageUrl(p, Settings()))
    }
}