package ml.docilealligator.infinityforreddit.customviews

import android.app.Activity
import androidx.viewpager.widget.ViewPager
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.customviews.MediaSwipeDetector.Direction

/**
 * What a swipe or a tap does in every full-screen media viewer, a gallery, a single image or gif and
 * a video alike, so they all answer the same way:
 *
 * - Swipe up opens the comments of the post the media belongs to; swipe down closes the viewer.
 * - The screen is three zones. A tap on the left goes back, on the right goes forward, and in the
 *   middle is left for the media, which shows or hides the toolbar.
 * - Past either end the sides leave the viewer: the left of the first item closes it, as a swipe
 *   down does, and the right of the last one opens the comments, as a swipe up does. A single
 *   image or video is the first and the last.
 *
 * Where there are no comments to open, those gestures do nothing.
 */
object MediaGestures {

    enum class Action { NONE, NEXT, PREVIOUS, CLOSE, COMMENTS }

    /** The share of the screen width each side zone takes; the middle takes the rest. */
    private const val SIDE_ZONE = 0.3f

    @JvmStatic
    fun swipeAction(direction: Direction, hasComments: Boolean): Action = when (direction) {
        Direction.UP -> if (hasComments) Action.COMMENTS else Action.NONE
        Direction.DOWN -> Action.CLOSE
        else -> Action.NONE
    }

    @JvmStatic
    fun tapAction(x: Float, width: Float, page: Int, count: Int, hasComments: Boolean): Action = when {
        width <= 0f -> Action.NONE
        x < width * SIDE_ZONE -> if (page > 0) Action.PREVIOUS else Action.CLOSE
        x > width * (1 - SIDE_ZONE) ->
            if (page < count - 1) Action.NEXT else if (hasComments) Action.COMMENTS else Action.NONE
        else -> Action.NONE
    }

    /**
     * Acts on a tap at [rawX] and returns whether it did, so that a tap in the middle still reaches
     * the media. [pager] is null for a viewer with one item.
     */
    @JvmStatic
    fun onTap(
        activity: Activity,
        pager: ViewPager?,
        rawX: Float,
        count: Int,
        hasComments: Boolean,
        showComments: Runnable,
    ): Boolean {
        val page = pager?.currentItem ?: 0
        val width = activity.window.decorView.width.toFloat()
        when (tapAction(rawX, width, page, count, hasComments)) {
            Action.NEXT -> pager?.setCurrentItem(page + 1, true)
            Action.PREVIOUS -> pager?.setCurrentItem(page - 1, true)
            Action.CLOSE -> close(activity)
            Action.COMMENTS -> showComments.run()
            Action.NONE -> return false
        }
        return true
    }

    @JvmStatic
    fun onSwipe(activity: Activity, direction: Direction, hasComments: Boolean, showComments: Runnable) {
        if (activity.isFinishing) {
            return
        }
        when (swipeAction(direction, hasComments)) {
            Action.CLOSE -> close(activity)
            Action.COMMENTS -> showComments.run()
            else -> {}
        }
    }

    /** Leaves the viewer, back to the feed or post it was opened from. */
    @Suppress("DEPRECATION")
    @JvmStatic
    fun close(activity: Activity) {
        if (activity.isFinishing) {
            return
        }
        activity.finish()
        activity.overridePendingTransition(0, R.anim.slide_out_down)
    }
}
