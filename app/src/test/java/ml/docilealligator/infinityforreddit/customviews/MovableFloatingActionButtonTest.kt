package ml.docilealligator.infinityforreddit.customviews

import android.app.Activity
import android.content.Context
import android.content.SharedPreferences
import android.os.Looper
import android.os.SystemClock
import android.view.Display
import android.view.MotionEvent
import android.view.View
import android.widget.FrameLayout
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.TestInfinity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.util.concurrent.TimeUnit

/** The hold-to-drag mode the media viewers' close button uses. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], application = TestInfinity::class)
class MovableFloatingActionButtonTest {

    private lateinit var preferences: SharedPreferences
    private lateinit var button: MovableFloatingActionButton
    private var clicks = 0

    private val keys = object : MovableFloatingActionButton.PositionKeys {
        override fun x(display: Display?, portrait: Boolean) = "test_x"
        override fun y(display: Display?, portrait: Boolean) = "test_y"
    }

    private lateinit var parent: FrameLayout

    @Before
    fun setUp() {
        // On a window, because a view that is not attached keeps what it posts until it is.
        val controller = Robolectric.buildActivity(Activity::class.java)
        val activity = controller.get()
        activity.setTheme(R.style.AppTheme_NoActionBarWithTransparentStatusBar)
        controller.create()
        preferences = activity.getSharedPreferences("movable_fab_test", Context.MODE_PRIVATE)
        preferences.edit().clear().commit()

        parent = FrameLayout(activity)
        button = MovableFloatingActionButton(activity)
        parent.addView(button, FrameLayout.LayoutParams(40, 40).apply { setMargins(10, 10, 10, 10) })
        activity.setContentView(parent)
        controller.start().postCreate(null).resume().visible()

        button.bindRequiredData(null, preferences, true, keys)
        button.setHoldToDrag(true)
        button.setOnClickListener { clicks++ }
        clicks = 0
    }

    private fun send(action: Int, x: Float, y: Float, downTime: Long) {
        val event = MotionEvent.obtain(downTime, SystemClock.uptimeMillis(), action, x, y, 0)
        button.dispatchTouchEvent(event)
        event.recycle()
    }

    /** A point that far across, or down, the parent. */
    private fun target(fraction: Float, down: Boolean = false) =
        (if (down) parent.height else parent.width) * fraction

    private fun holdFor(millis: Long) =
        shadowOf(Looper.getMainLooper()).idleFor(millis, TimeUnit.MILLISECONDS)

    @Test
    fun `a quick tap clicks`() {
        val down = SystemClock.uptimeMillis()
        send(MotionEvent.ACTION_DOWN, 30f, 30f, down)
        holdFor(50)
        send(MotionEvent.ACTION_UP, 30f, 30f, down)

        assertEquals(1, clicks)
    }

    @Test
    fun `holding then dragging moves it, keeps the place, and does not click`() {
        val down = SystemClock.uptimeMillis()
        send(MotionEvent.ACTION_DOWN, 30f, 30f, down)
        holdFor(400)
        send(MotionEvent.ACTION_MOVE, target(0.6f), target(0.6f, true), down)
        send(MotionEvent.ACTION_UP, target(0.6f), target(0.6f, true), down)

        assertEquals(0, clicks)
        assertTrue("moved right", button.x > 10f + 20f)
        assertTrue("moved down", button.y > 10f + 20f)
        assertEquals(button.x, preferences.getFloat("test_x", -1f), 0.01f)
        assertEquals(button.y, preferences.getFloat("test_y", -1f), 0.01f)
    }

    @Test
    fun `holding without moving does not click`() {
        val down = SystemClock.uptimeMillis()
        send(MotionEvent.ACTION_DOWN, 30f, 30f, down)
        holdFor(400)
        send(MotionEvent.ACTION_UP, 30f, 30f, down)

        assertEquals(0, clicks)
    }

    @Test
    fun `a swipe that starts on it neither moves nor clicks it`() {
        val down = SystemClock.uptimeMillis()
        val startX = button.x
        send(MotionEvent.ACTION_DOWN, 30f, 30f, down)
        holdFor(50)
        send(MotionEvent.ACTION_MOVE, 300f, 300f, down)
        holdFor(400)
        send(MotionEvent.ACTION_MOVE, 400f, 400f, down)
        send(MotionEvent.ACTION_UP, 400f, 400f, down)

        assertEquals(0, clicks)
        assertEquals(startX, button.x, 0.01f)
        assertFalse(preferences.contains("test_x"))
    }

    @Test
    fun `it stays inside its margins`() {
        val down = SystemClock.uptimeMillis()
        send(MotionEvent.ACTION_DOWN, 30f, 30f, down)
        holdFor(400)
        send(MotionEvent.ACTION_MOVE, 5000f, 5000f, down)
        send(MotionEvent.ACTION_UP, 5000f, 5000f, down)

        assertEquals(parent.width - 40f - 10f, button.x, 0.01f)
        assertEquals(parent.height - 40f - 10f, button.y, 0.01f)
    }

    @Test
    fun `where it was left is put back`() {
        preferences.edit().putFloat("test_x", 100f).putFloat("test_y", 120f).commit()

        button.setCoordinates()

        assertEquals(100f, button.x, 0.01f)
        assertEquals(120f, button.y, 0.01f)
    }
}
