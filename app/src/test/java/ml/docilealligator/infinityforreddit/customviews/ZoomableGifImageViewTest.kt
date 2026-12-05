package ml.docilealligator.infinityforreddit.customviews

import android.app.Activity
import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import android.os.Looper
import android.os.SystemClock
import android.view.MotionEvent
import android.widget.FrameLayout
import ml.docilealligator.infinityforreddit.TestInfinity
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.util.concurrent.TimeUnit

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], application = TestInfinity::class)
class ZoomableGifImageViewTest {

    private fun tap(view: ZoomableGifImageView) {
        val down = SystemClock.uptimeMillis()
        for ((action, at) in listOf(MotionEvent.ACTION_DOWN to down, MotionEvent.ACTION_UP to down + 40)) {
            val event = MotionEvent.obtain(down, at, action, 50f, 50f, 0)
            view.dispatchTouchEvent(event)
            event.recycle()
        }
    }

    private fun idle(millis: Long) =
        shadowOf(Looper.getMainLooper()).idleFor(millis, TimeUnit.MILLISECONDS)

    private var clicks = 0

    private fun gifView(): ZoomableGifImageView {
        val controller = Robolectric.buildActivity(Activity::class.java).create()
        val activity = controller.get()
        val view = ZoomableGifImageView(activity)
        view.setImageDrawable(BitmapDrawable(activity.resources, Bitmap.createBitmap(100, 100, Bitmap.Config.ARGB_8888)))
        clicks = 0
        view.setOnClickListener { clicks++ }
        activity.setContentView(view, FrameLayout.LayoutParams(300, 300))
        controller.start().postCreate(null).resume().visible()
        return view
    }

    @Test
    fun `one tap is one click`() {
        val view = gifView()

        tap(view)
        idle(600)

        assertEquals(1, clicks)
    }

    @Test
    fun `a click is not made as the finger lifts`() {
        val view = gifView()

        tap(view)
        idle(100)

        // Before the tap is confirmed it may be the first half of a double tap.
        assertEquals(0, clicks)
    }

    @Test
    fun `an accessibility click still goes through`() {
        val view = gifView()

        view.performAccessibilityAction(android.view.accessibility.AccessibilityNodeInfo.ACTION_CLICK, null)

        assertEquals(1, clicks)
    }
}
