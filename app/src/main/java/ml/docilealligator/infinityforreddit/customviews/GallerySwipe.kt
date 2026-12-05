package ml.docilealligator.infinityforreddit.customviews

import androidx.viewpager.widget.ViewPager
import ml.docilealligator.infinityforreddit.customviews.MediaSwipeDetector.Direction

/** What a swipe on the full-screen gallery does. */
object GallerySwipe {

    enum class Action { NONE, NEXT, PREVIOUS, CLOSE, COMMENTS }

    /** The share of the screen width each side zone takes; the middle takes the rest. */
    private const val SIDE_ZONE = 0.3f

    /**
     * With [vertical] swiping, up and down change the item, a swipe right closes the gallery and a
     * swipe left opens the comments from any item. Without it the pager changes the item sideways by itself, a swipe right on the first
     * item closes, and [dragDismisses] says another view already handles up and down.
     *
     * Either way, swiping on past the last item opens the comments. [atStart] and [atEnd] are where
     * the gallery stood as the finger went down.
     */
    @JvmStatic
    fun actionFor(
        direction: Direction,
        vertical: Boolean,
        atStart: Boolean,
        atEnd: Boolean,
        dragDismisses: Boolean,
    ): Action = if (vertical) {
        when (direction) {
            Direction.LEFT -> Action.COMMENTS
            Direction.RIGHT -> Action.CLOSE
            Direction.UP -> if (atEnd) Action.COMMENTS else Action.NEXT
            Direction.DOWN -> if (atStart) Action.NONE else Action.PREVIOUS
        }
    } else {
        when (direction) {
            Direction.RIGHT -> if (atStart) Action.CLOSE else Action.NONE
            Direction.LEFT -> if (atEnd) Action.COMMENTS else Action.NONE
            Direction.UP -> if (dragDismisses) Action.NONE else Action.COMMENTS
            Direction.DOWN -> Action.NONE
        }
    }

    /**
     * What a tap does with Tap to Change Item on. The screen is three zones: the left goes back, the
     * right goes forward, and the middle is none of the gallery's business, so it reaches the item,
     * which shows or hides the toolbar as it does with the setting off. Past either end the sides
     * leave the item, as swiping on past it does: a tap on the left of the first item closes the
     * gallery and, where the gallery has comments, a tap on the right of the last one opens them.
     */
    @JvmStatic
    fun tapPage(
        pager: ViewPager,
        rawX: Float,
        width: Float,
        count: Int,
        hasComments: Boolean,
        onLeave: (Action) -> Unit,
    ): Boolean {
        val page = pager.currentItem
        val action = tapAction(rawX, width, page, count, hasComments)
        when (action) {
            Action.NEXT -> pager.setCurrentItem(page + 1, true)
            Action.PREVIOUS -> pager.setCurrentItem(page - 1, true)
            Action.NONE -> return false
            else -> onLeave(action)
        }
        return true
    }

    @JvmStatic
    fun tapAction(x: Float, width: Float, page: Int, count: Int, hasComments: Boolean): Action = when {
        width <= 0f -> Action.NONE
        x < width * SIDE_ZONE -> if (page > 0) Action.PREVIOUS else Action.CLOSE
        x > width * (1 - SIDE_ZONE) ->
            if (page < count - 1) Action.NEXT else if (hasComments) Action.COMMENTS else Action.NONE
        else -> Action.NONE
    }
}
