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

    @Test
    fun `the label gives the target, the duration and the change`() {
        assertEquals("1:23 / 17:32 (+15s)", VideoScrub.label(68_000L, 83_000L, 1_052_000L))
        assertEquals("0:05 / 1:00 (\u221210s)", VideoScrub.label(15_000L, 5_000L, 60_000L))
        assertEquals("0:05 / 1:00 (+0s)", VideoScrub.label(5_200L, 5_000L, 60_000L))
    }
}
