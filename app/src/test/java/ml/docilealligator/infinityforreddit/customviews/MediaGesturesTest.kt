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
    fun `swipe up shows the grid of a gallery, before the comments`() {
        assertEquals(Action.GRID, MediaGestures.swipeAction(Direction.UP, true, true))
        assertEquals(Action.GRID, MediaGestures.swipeAction(Direction.UP, false, true))
        assertEquals(Action.CLOSE, MediaGestures.swipeAction(Direction.DOWN, true, true))
    }

    @Test
    fun `sideways swipes are left to the pager and the timeline`() {
        assertEquals(Action.NONE, MediaGestures.swipeAction(Direction.LEFT, true))
        assertEquals(Action.NONE, MediaGestures.swipeAction(Direction.RIGHT, true))
    }

    // A 1000 x 2000 screen: the sides are x < 150 and x > 850, the halves split at y = 1000.
    private fun tap(x: Float, y: Float, page: Int, count: Int, comments: Boolean = true) =
        MediaGestures.tapAction(x, y, 1000f, 2000f, page, count, comments)

    @Test
    fun `the top half of either side goes back and the bottom half goes on`() {
        assertEquals(Action.PREVIOUS, tap(50f, 400f, 2, 5))
        assertEquals(Action.PREVIOUS, tap(950f, 400f, 2, 5))
        assertEquals(Action.NEXT, tap(50f, 1600f, 2, 5))
        assertEquals(Action.NEXT, tap(950f, 1600f, 2, 5))
    }

    @Test
    fun `tap in the middle is left for the toolbar`() {
        for (page in 0..4) {
            assertEquals(Action.NONE, tap(500f, 400f, page, 5))
            assertEquals(Action.NONE, tap(500f, 1600f, page, 5))
        }
        assertEquals(Action.NONE, tap(151f, 400f, 0, 5))
        assertEquals(Action.NONE, tap(849f, 1600f, 4, 5))
    }

    @Test
    fun `back from the first item closes and forward from the last opens the comments`() {
        assertEquals(Action.CLOSE, tap(50f, 400f, 0, 5))
        assertEquals(Action.CLOSE, tap(950f, 400f, 0, 5))
        assertEquals(Action.COMMENTS, tap(50f, 1600f, 4, 5))
        assertEquals(Action.COMMENTS, tap(950f, 1600f, 4, 5))
    }

    @Test
    fun `forward from the last item does nothing where there are no comments`() {
        assertEquals(Action.NONE, tap(50f, 1600f, 4, 5, comments = false))
        assertEquals(Action.CLOSE, tap(50f, 400f, 0, 5, comments = false))
    }

    @Test
    fun `a single item closes from any side tap and not from the middle`() {
        assertEquals(Action.CLOSE, tap(50f, 400f, 0, 1))
        assertEquals(Action.CLOSE, tap(950f, 1600f, 0, 1))
        assertEquals(Action.CLOSE, tap(950f, 1600f, 0, 1, comments = false))
        assertEquals(Action.NONE, tap(500f, 400f, 0, 1))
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
