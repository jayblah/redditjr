package ml.docilealligator.infinityforreddit.customviews

import android.annotation.SuppressLint
import android.content.Context
import android.os.Bundle
import android.view.GestureDetector
import android.view.MotionEvent
import android.view.accessibility.AccessibilityNodeInfo
import com.otaliastudios.zoom.ZoomImageView

/**
 * A [ZoomImageView] for displaying animated GIFs with pinch-to-zoom and pan.
 *
 * The bare ZoomImageView swallows touch events in its zoom engine, which breaks two things we
 * rely on, so this subclass restores them:
 *  - Single taps are forwarded to the view's OnClickListener, once. BigImageView sets that listener
 *    on the GIF view to toggle the toolbar, so without this a tap would do nothing. Once, because
 *    the view also clicks as the finger lifts, and the confirmed tap arrives a moment after that:
 *    both toggled the toolbar, so it flicked off and on again by itself. Only the confirmed one
 *    counts, which is also the only one that is not the first half of a double tap to zoom.
 *  - While the user is pinching (two fingers) or panning a zoomed-in GIF, parent views (the
 *    gallery ViewPager, for one) are asked to stop intercepting touches, mirroring what
 *    SubsamplingScaleImageView already does for static images. At rest (zoom == 1, one finger) the
 *    parents keep their gestures, so paging between gallery items still works.
 */
class ZoomableGifImageView(context: Context) : ZoomImageView(context) {

    /** Whether the next click is one this view means to make: a confirmed tap, or an accessibility click. */
    private var clickAllowed = false

    private val tapDetector = GestureDetector(context, object : GestureDetector.SimpleOnGestureListener() {
        /** In the middle of the screen a double tap zooms in, and zoomed in it zooms back out. The sides never get here. */
        override fun onDoubleTap(e: MotionEvent): Boolean {
            zoomTo(if (zoom > 1.00001f) 1f else DOUBLE_TAP_ZOOM, true)
            return true
        }

        override fun onSingleTapConfirmed(e: MotionEvent): Boolean {
            clickAllowed = true
            performClick()
            return true
        }
    })

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(ev: MotionEvent): Boolean {
        tapDetector.onTouchEvent(ev)

        if (ev.pointerCount >= 2 || zoom > 1.00001f) {
            parent?.requestDisallowInterceptTouchEvent(true)
        }

        return super.onTouchEvent(ev)
    }

    override fun performClick(): Boolean {
        if (clickAllowed) {
            clickAllowed = false
            super.performClick()
        }
        // Otherwise it is the click View makes as the finger lifts, posted to run after the touch.
        return true
    }

    override fun performAccessibilityAction(action: Int, arguments: Bundle?): Boolean {
        if (action == AccessibilityNodeInfo.ACTION_CLICK) {
            clickAllowed = true
        }
        return super.performAccessibilityAction(action, arguments)
    }

    private companion object {
        const val DOUBLE_TAP_ZOOM = 2.5f
    }
}
