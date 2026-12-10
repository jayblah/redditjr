package ml.docilealligator.infinityforreddit.customviews

import android.app.Activity
import android.os.SystemClock
import android.view.MotionEvent
import androidx.viewpager.widget.ViewPager
import java.util.function.BiPredicate
import java.util.function.BooleanSupplier
import java.util.function.IntSupplier
import java.util.function.Supplier

/**
 * The gestures of one full-screen media viewer, as [MediaGestures] defines them: what it hears,
 * and what it does about it. Everything a viewer differs in is handed in.
 *
 * A viewer gives its touches to [dispatch] from its own `dispatchTouchEvent`.
 *
 * @param pager the gallery's pager, or null for a viewer with one item. Asked each time, because a
 *   viewer builds its views after it builds this.
 * @param count how many items the viewer holds; none while they are still loading.
 * @param hasComments whether there is a post whose comments [showComments] can open.
 * @param close what closing does, where it needs more than leaving.
 */
class MediaViewerGestures @JvmOverloads constructor(
    private val activity: Activity,
    private val pager: Supplier<ViewPager?>,
    private val count: IntSupplier,
    private val hasComments: BooleanSupplier,
    private val showComments: Runnable,
    private val close: Runnable = Runnable { MediaGestures.close(activity) },
) {

    private var lastSideTapTime = 0L
    private var lastSideTapY = 0f

    /** Shows the grid of the gallery's items; set by a viewer that has one, a gallery or an album. */
    var showGrid: Runnable? = null

    private fun hasGrid() = showGrid != null && count.asInt > 1

    /** Taps the viewer answers itself, such as one on its own controls, given where they landed. */
    var ignoreTap: BiPredicate<Float, Float>? = null

    private val detector = MediaSwipeDetector({ activity.window.decorView }) { direction ->
        if (!activity.isFinishing) {
            act(MediaGestures.swipeAction(direction, hasComments.asBoolean, hasGrid()), null, 0)
        }
    }.also { detector ->
        detector.tapListener = MediaSwipeDetector.TapListener { rawX, rawY -> onTap(rawX, rawY) }
    }

    /**
     * Hands [event] on to [deliver] after offering it to the gestures. Once the viewer is closing
     * nothing else is delivered, so the second tap of a double tap on a side does not act on it.
     */
    fun dispatch(event: MotionEvent, deliver: (MotionEvent) -> Boolean): Boolean {
        if (activity.isFinishing) {
            return true
        }
        return detector.dispatch(event, deliver)
    }

    /**
     * Returns whether the tap was used. One in the middle is left to the media. One on a side is
     * always used, even where it does nothing, so a double tap there can never zoom.
     */
    private fun onTap(rawX: Float, rawY: Float): Boolean {
        val items = count.asInt
        if (items <= 0 || ignoreTap?.test(rawX, rawY) == true) {
            return false
        }
        val viewPager = pager.get()
        val page = viewPager?.currentItem ?: 0
        val width = activity.window.decorView.width.toFloat()
        val height = activity.window.decorView.height.toFloat()
        if (!MediaGestures.isSideZone(rawX, width)) {
            return false
        }
        // The second tap of a double tap on a side is ignored, so it steps once, not twice.
        val now = SystemClock.uptimeMillis()
        // Same half of the screen: the top steps back and the bottom steps on, so the two are not one tap twice.
        val sameHalf = (rawY < height / 2) == (lastSideTapY < height / 2)
        if (sameHalf && now - lastSideTapTime <= DOUBLE_TAP_WINDOW_MS) {
            lastSideTapTime = 0
            return true
        }
        lastSideTapTime = now
        lastSideTapY = rawY
        act(MediaGestures.tapAction(rawX, rawY, width, height, page, items, hasComments.asBoolean), viewPager, page)
        return true
    }

    private fun act(action: MediaGestures.Action, viewPager: ViewPager?, page: Int) {
        when (action) {
            MediaGestures.Action.NEXT -> viewPager?.setCurrentItem(page + 1, true)
            MediaGestures.Action.PREVIOUS -> viewPager?.setCurrentItem(page - 1, true)
            MediaGestures.Action.CLOSE -> close.run()
            MediaGestures.Action.COMMENTS -> showComments.run()
            MediaGestures.Action.GRID -> showGrid?.run()
            MediaGestures.Action.NONE -> {}
        }
    }

    private companion object {
        /** A second tap this soon after the first, on the same side, is half of a double tap. */
        const val DOUBLE_TAP_WINDOW_MS = 200L
    }
}
