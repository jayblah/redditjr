package ml.docilealligator.infinityforreddit.customviews

import android.app.Activity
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

    /** Taps the viewer answers itself, such as one on its own controls, given where they landed. */
    var ignoreTap: BiPredicate<Float, Float>? = null

    private val detector = MediaSwipeDetector({ activity.window.decorView }) { direction ->
        if (!activity.isFinishing) {
            act(MediaGestures.swipeAction(direction, hasComments.asBoolean), null, 0)
        }
    }.also { detector ->
        detector.tapListener = MediaSwipeDetector.TapListener { rawX, rawY -> onTap(rawX, rawY) }
    }

    /** Hands [event] on to [deliver] after offering it to the gestures. */
    fun dispatch(event: MotionEvent, deliver: (MotionEvent) -> Boolean): Boolean =
        detector.dispatch(event, deliver)

    /** Returns whether the tap was used, so that one in the middle still reaches the media. */
    private fun onTap(rawX: Float, rawY: Float): Boolean {
        val items = count.asInt
        if (items <= 0 || ignoreTap?.test(rawX, rawY) == true) {
            return false
        }
        val viewPager = pager.get()
        val page = viewPager?.currentItem ?: 0
        val width = activity.window.decorView.width.toFloat()
        val action = MediaGestures.tapAction(rawX, width, page, items, hasComments.asBoolean)
        act(action, viewPager, page)
        return action != MediaGestures.Action.NONE
    }

    private fun act(action: MediaGestures.Action, viewPager: ViewPager?, page: Int) {
        when (action) {
            MediaGestures.Action.NEXT -> viewPager?.setCurrentItem(page + 1, true)
            MediaGestures.Action.PREVIOUS -> viewPager?.setCurrentItem(page - 1, true)
            MediaGestures.Action.CLOSE -> close.run()
            MediaGestures.Action.COMMENTS -> showComments.run()
            MediaGestures.Action.NONE -> {}
        }
    }
}
