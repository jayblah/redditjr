package ml.docilealligator.infinityforreddit.customviews

import androidx.viewpager.widget.ViewPager
import ml.docilealligator.infinityforreddit.customviews.MediaSwipeDetector.Direction

/** What a swipe on the full-screen gallery does. */
object GallerySwipe {

    enum class Action { NONE, NEXT, PREVIOUS, CLOSE, COMMENTS }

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
     * What a tap does with Tap to Change Item on: the left half of the screen goes back and the
     * right half goes forward. At either end it does nothing, so the tap is left for the item.
     */
    @JvmStatic
    fun tapPage(pager: ViewPager, rawX: Float, width: Float, count: Int): Boolean {
        val page = pager.currentItem
        return when (tapAction(rawX, width, page, count)) {
            Action.NEXT -> true.also { pager.setCurrentItem(page + 1, true) }
            Action.PREVIOUS -> true.also { pager.setCurrentItem(page - 1, true) }
            else -> false
        }
    }

    @JvmStatic
    fun tapAction(x: Float, width: Float, page: Int, count: Int): Action = when {
        width <= 0f -> Action.NONE
        x < width / 2 -> if (page > 0) Action.PREVIOUS else Action.NONE
        else -> if (page < count - 1) Action.NEXT else Action.NONE
    }
}
