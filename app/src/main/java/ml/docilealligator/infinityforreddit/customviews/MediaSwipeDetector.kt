package ml.docilealligator.infinityforreddit.customviews

import android.graphics.Rect
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.appcompat.widget.Toolbar
import androidx.media3.ui.DefaultTimeBar
import com.google.android.material.bottomappbar.BottomAppBar
import com.davemorrissey.labs.subscaleview.SubsamplingScaleImageView
import kotlin.math.abs

/**
 * Recognises a one-finger swipe across a full-screen media viewer. It only watches: feed it every
 * event from the activity's `dispatchTouchEvent`, which still goes on to the views.
 *
 * A gesture that starts on a zoomed-in picture is panning it, and one that starts on a video's time
 * bar is seeking, so neither counts.
 */
class MediaSwipeDetector(
    private val root: () -> View,
    private val listener: Listener,
) {

    /** [Direction.UP] is a swipe towards the top of the screen. */
    enum class Direction { LEFT, RIGHT, UP, DOWN }

    fun interface Listener {
        fun onSwipe(direction: Direction)
    }

    /** Called with where a tap on the media itself landed, in screen pixels; return true if it was used. */
    fun interface TapListener {
        fun onTap(rawX: Float, rawY: Float): Boolean
    }

    /** When set, a short press that barely moves is offered here before it reaches the views. */
    var tapListener: TapListener? = null

    private var startX = 0f
    private var startY = 0f
    private var tracking = false

    /**
     * Feeds [event] to this detector and then to [deliver], which is the activity's own
     * `dispatchTouchEvent`. A tap this detector used is delivered as a cancel instead of the lift,
     * so the views under it do not also act on it.
     */
    fun dispatch(event: MotionEvent, deliver: (MotionEvent) -> Boolean): Boolean {
        if (onTouchEvent(event)) {
            event.action = MotionEvent.ACTION_CANCEL
            deliver(event)
            return true
        }
        return deliver(event)
    }

    /** Returns true when the event ended a tap that [tapListener] used: the views should not see it. */
    fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                startX = event.rawX
                startY = event.rawY
                tracking = !ownsDrag(root(), startX.toInt(), startY.toInt())
            }
            MotionEvent.ACTION_POINTER_DOWN, MotionEvent.ACTION_CANCEL -> tracking = false
            MotionEvent.ACTION_UP -> {
                if (!tracking) return false
                tracking = false
                if (event.eventTime - event.downTime > MAX_DURATION_MS) return false
                val density = root().resources.displayMetrics.density
                val dx = event.rawX - startX
                val dy = event.rawY - startY
                val slop = TAP_SLOP_DP * density
                if (abs(dx) <= slop && abs(dy) <= slop) {
                    return event.eventTime - event.downTime <= TAP_MAX_MS &&
                        !onControl(root(), startX.toInt(), startY.toInt()) &&
                        tapListener?.onTap(event.rawX, event.rawY) == true
                }
                directionOf(dx, dy, MIN_DISTANCE_DP * density)?.let { listener.onSwipe(it) }
            }
        }
        return false
    }

    /**
     * Whether the finger is on a control rather than the media: a clickable view, or any part of a
     * bar that is showing, including the gaps between its buttons. A bar wins over the tap zone
     * under it.
     */
    private fun onControl(view: View, x: Int, y: Int): Boolean {
        val bounds = Rect()
        if (!view.isShown || !view.getGlobalVisibleRect(bounds) || !bounds.contains(x, y)) return false
        if (view is ViewGroup) {
            for (i in view.childCount - 1 downTo 0) {
                if (onControl(view.getChildAt(i), x, y)) return true
            }
        }
        if (view is BottomAppBar || view is Toolbar ||
            view.javaClass.name.startsWith("androidx.media3.ui.PlayerControlView")) return true
        if (!view.isClickable) return false
        return !(view is SubsamplingScaleImageView || view is ZoomableGifImageView ||
            view.javaClass.name.startsWith("androidx.media3.ui.PlayerView"))
    }

    /** Whether the view under the finger needs the drag for itself. */
    @OptIn(markerClass = [UnstableApi::class])
    private fun ownsDrag(view: View, x: Int, y: Int): Boolean {
        val bounds = Rect()
        if (!view.isShown || !view.getGlobalVisibleRect(bounds) || !bounds.contains(x, y)) {
            return false
        }
        if (view is DefaultTimeBar) return true
        if (view is SubsamplingScaleImageView) {
            return view.isReady && view.scale > view.minScale * ZOOMED
        }
        if (view is ZoomableGifImageView) return view.zoom > ZOOMED
        return view is ViewGroup && (0 until view.childCount).any { ownsDrag(view.getChildAt(it), x, y) }
    }

    companion object {
        private const val MIN_DISTANCE_DP = 80
        private const val MAX_DURATION_MS = 800
        private const val TAP_SLOP_DP = 12
        private const val TAP_MAX_MS = 300
        private const val ZOOMED = 1.05f

        /** The direction of a drag, or null for one too short or too diagonal to mean anything. */
        @JvmStatic
        fun directionOf(dx: Float, dy: Float, minimum: Float): Direction? = when {
            abs(dx) >= minimum && abs(dx) >= 2 * abs(dy) ->
                if (dx > 0) Direction.RIGHT else Direction.LEFT
            abs(dy) >= minimum && abs(dy) >= 2 * abs(dx) ->
                if (dy > 0) Direction.DOWN else Direction.UP
            else -> null
        }
    }
}
