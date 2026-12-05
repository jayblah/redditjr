package ml.docilealligator.infinityforreddit.customviews

import ml.docilealligator.infinityforreddit.customviews.MediaGestures.Action
import ml.docilealligator.infinityforreddit.customviews.MediaSwipeDetector.Direction
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MediaGesturesTest {

    @Test
    fun `a drag is read in all four directions`() {
        assertEquals(Direction.LEFT, MediaSwipeDetector.directionOf(-100f, 10f, 80f))
        assertEquals(Direction.RIGHT, MediaSwipeDetector.directionOf(100f, 10f, 80f))
        assertEquals(Direction.UP, MediaSwipeDetector.directionOf(10f, -100f, 80f))
        assertEquals(Direction.DOWN, MediaSwipeDetector.directionOf(10f, 100f, 80f))
        assertNull(MediaSwipeDetector.directionOf(90f, 90f, 80f))
        assertNull(MediaSwipeDetector.directionOf(0f, 40f, 80f))
    }

    @Test
    fun `swipe up opens the comments and swipe down closes`() {
        assertEquals(Action.COMMENTS, MediaGestures.swipeAction(Direction.UP, true))
        assertEquals(Action.CLOSE, MediaGestures.swipeAction(Direction.DOWN, true))
    }

    @Test
    fun `swipe up does nothing where there are no comments but swipe down still closes`() {
        assertEquals(Action.NONE, MediaGestures.swipeAction(Direction.UP, false))
        assertEquals(Action.CLOSE, MediaGestures.swipeAction(Direction.DOWN, false))
    }

    @Test
    fun `sideways swipes are left to the pager and the timeline`() {
        assertEquals(Action.NONE, MediaGestures.swipeAction(Direction.LEFT, true))
        assertEquals(Action.NONE, MediaGestures.swipeAction(Direction.RIGHT, true))
    }

    @Test
    fun `tap left goes back and right goes on`() {
        assertEquals(Action.PREVIOUS, MediaGestures.tapAction(100f, 1000f, 2, 5, true))
        assertEquals(Action.NEXT, MediaGestures.tapAction(900f, 1000f, 2, 5, true))
    }

    @Test
    fun `tap in the middle is left for the toolbar`() {
        for (page in 0..4) {
            assertEquals(Action.NONE, MediaGestures.tapAction(500f, 1000f, page, 5, true))
        }
        assertEquals(Action.NONE, MediaGestures.tapAction(301f, 1000f, 0, 5, true))
        assertEquals(Action.NONE, MediaGestures.tapAction(699f, 1000f, 4, 5, true))
    }

    @Test
    fun `tap past either end leaves the viewer`() {
        assertEquals(Action.CLOSE, MediaGestures.tapAction(100f, 1000f, 0, 5, true))
        assertEquals(Action.COMMENTS, MediaGestures.tapAction(900f, 1000f, 4, 5, true))
        assertEquals(Action.NONE, MediaGestures.tapAction(900f, 1000f, 4, 5, false))
    }

    @Test
    fun `a single item is both the first and the last`() {
        assertEquals(Action.CLOSE, MediaGestures.tapAction(100f, 1000f, 0, 1, true))
        assertEquals(Action.COMMENTS, MediaGestures.tapAction(900f, 1000f, 0, 1, true))
        assertEquals(Action.NONE, MediaGestures.tapAction(900f, 1000f, 0, 1, false))
        assertEquals(Action.CLOSE, MediaGestures.tapAction(100f, 1000f, 0, 1, false))
    }
}
