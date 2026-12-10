package ml.docilealligator.infinityforreddit.customviews

import android.app.Activity
import ml.docilealligator.infinityforreddit.customviews.MediaSwipeDetector.Direction

/**
 * What a swipe or a tap does in every full-screen media viewer, a gallery, a single image or gif and
 * a video alike, so they all answer the same way:
 *
 * - Swipe down closes the viewer. Swipe up shows the grid of every item of a gallery or album, as
 *   the grid button does; with one item it opens the comments of the post the media belongs to.
 * - The screen is three zones. In the left and right ones, a tap in the top half goes back and a
 *   tap in the bottom half goes forward, in a gallery. Past either end they leave the viewer: back
 *   from the first item closes it, as a swipe down does, and forward from the last opens the
 *   comments, as a swipe up does.
 * - A viewer with one image or video has nothing to go back or forward to, so a tap on either side
 *   closes it, to whatever is underneath.
 * - A tap in the middle only shows or hides the toolbar. The middle is also the only place a double
 *   tap, a pinch or a drag zooms and pans; a tap on either side never reaches the media.
 *
 * Where there are no comments to open, swipe up and forward from the last item do nothing.
 */
object MediaGestures {

    enum class Action { NONE, NEXT, PREVIOUS, CLOSE, COMMENTS, GRID }

    /** The share of the screen width each side zone takes; the middle takes the rest. */
    const val SIDE_ZONE = 0.15f

    @JvmStatic
    fun swipeAction(direction: Direction, hasComments: Boolean, hasGrid: Boolean = false): Action = when (direction) {
        Direction.UP -> if (hasGrid) Action.GRID else if (hasComments) Action.COMMENTS else Action.NONE
        Direction.DOWN -> Action.CLOSE
        else -> Action.NONE
    }

    /** Whether [x] is in the left or right zone of a screen [width] wide, where a tap is never the media's. */
    @JvmStatic
    fun isSideZone(x: Float, width: Float): Boolean =
        width > 0f && (x < width * SIDE_ZONE || x > width * (1 - SIDE_ZONE))

    @JvmStatic
    fun tapAction(
        x: Float, y: Float, width: Float, height: Float, page: Int, count: Int, hasComments: Boolean,
    ): Action = when {
        !isSideZone(x, width) -> Action.NONE
        count == 1 -> Action.CLOSE
        y < height / 2 -> if (page > 0) Action.PREVIOUS else Action.CLOSE
        else ->
            if (page < count - 1) Action.NEXT else if (hasComments) Action.COMMENTS else Action.NONE
    }

    /** Leaves the viewer, back to the feed or post it was opened from. */
    @JvmStatic
    fun close(activity: Activity) {
        if (activity.isFinishing) {
            return
        }
        activity.finish()
    }
}
