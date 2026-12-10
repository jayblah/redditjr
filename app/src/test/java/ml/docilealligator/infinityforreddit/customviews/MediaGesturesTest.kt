package ml.docilealligator.infinityforreddit.customviews

import ml.docilealligator.infinityforreddit.customviews.MediaGestures.Action
import ml.docilealligator.infinityforreddit.customviews.MediaSwipeDetector.Direction
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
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
        assertEquals(Action.PREVIOUS, MediaGestures.tapAction(50f, 1000f, 2, 5))
        assertEquals(Action.NEXT, MediaGestures.tapAction(950f, 1000f, 2, 5))
    }

    @Test
    fun `tap in the middle is left for the toolbar`() {
        for (page in 0..4) {
            assertEquals(Action.NONE, MediaGestures.tapAction(500f, 1000f, page, 5))
        }
        assertEquals(Action.NONE, MediaGestures.tapAction(151f, 1000f, 0, 5))
        assertEquals(Action.NONE, MediaGestures.tapAction(849f, 1000f, 4, 5))
    }

    @Test
    fun `tap past either end of a gallery does nothing`() {
        assertEquals(Action.NONE, MediaGestures.tapAction(50f, 1000f, 0, 5))
        assertEquals(Action.NONE, MediaGestures.tapAction(950f, 1000f, 4, 5))
    }

    @Test
    fun `a single item closes from either side and not from the middle`() {
        assertEquals(Action.CLOSE, MediaGestures.tapAction(50f, 1000f, 0, 1))
        assertEquals(Action.CLOSE, MediaGestures.tapAction(950f, 1000f, 0, 1))
        assertEquals(Action.NONE, MediaGestures.tapAction(500f, 1000f, 0, 1))
    }

    @Test
    fun `the sides are the outer 15 percent and the middle is not a side`() {
        assertTrue(MediaGestures.isSideZone(149f, 1000f))
        assertTrue(MediaGestures.isSideZone(851f, 1000f))
        assertFalse(MediaGestures.isSideZone(150f, 1000f))
        assertFalse(MediaGestures.isSideZone(850f, 1000f))
        assertFalse(MediaGestures.isSideZone(10f, 0f))
    }
}
