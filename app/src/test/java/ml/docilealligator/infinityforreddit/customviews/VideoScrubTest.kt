package ml.docilealligator.infinityforreddit.customviews

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VideoScrubTest {

    @Test
    fun `a short wobble is not a scrub`() {
        assertFalse(VideoScrub.shouldBegin(10f, 0f, 40f))
    }

    @Test
    fun `a clear sideways drag is a scrub`() {
        assertTrue(VideoScrub.shouldBegin(60f, 20f, 40f))
        assertTrue(VideoScrub.shouldBegin(-60f, 5f, 40f))
    }

    @Test
    fun `a diagonal or vertical drag is not a scrub`() {
        assertFalse(VideoScrub.shouldBegin(60f, 40f, 40f))
        assertFalse(VideoScrub.shouldBegin(10f, 200f, 40f))
    }

    @Test
    fun `a short video is crossed by the whole width`() {
        assertEquals(60_000L, VideoScrub.target(0L, 1000f, 1000f, 60_000L))
        assertEquals(30_000L, VideoScrub.target(0L, 500f, 1000f, 60_000L))
    }

    @Test
    fun `a long video moves at most the span across the whole width`() {
        assertEquals(60_000L, VideoScrub.target(0L, 500f, 1000f, 3_600_000L))
        assertEquals(VideoScrub.MAX_SPAN_MS + 10_000L, VideoScrub.target(10_000L, 1000f, 1000f, 3_600_000L))
    }

    @Test
    fun `the position stays inside the video`() {
        assertEquals(0L, VideoScrub.target(5_000L, -1000f, 1000f, 60_000L))
        assertEquals(60_000L, VideoScrub.target(50_000L, 1000f, 1000f, 60_000L))
        assertEquals(7L, VideoScrub.target(7L, 100f, 0f, 60_000L))
    }
}
