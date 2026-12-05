package ml.docilealligator.infinityforreddit.utils

import android.app.Activity
import android.content.SharedPreferences
import android.content.res.Configuration
import android.os.Build
import android.view.Display
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.doOnLayout
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.customviews.MovableFloatingActionButton

/**
 * Closing a full-screen media viewer. Every viewer has the same small round button, which shows and
 * hides with the bars. It starts in the top-right corner below the status bar, and a long press
 * lifts it to be dragged to wherever suits the hand holding the phone; Gestures and Buttons turns it
 * off or puts it back. Every way out of a viewer (the button, a swipe, a tap at the end of a
 * gallery) leaves the same way.
 */
object MediaClose {

    private val positionKeys = object : MovableFloatingActionButton.PositionKeys {
        override fun x(display: Display?, portrait: Boolean) =
            if (portrait) SharedPreferencesUtils.MEDIA_CLOSE_BUTTON_PORTRAIT_X
            else SharedPreferencesUtils.MEDIA_CLOSE_BUTTON_LANDSCAPE_X

        override fun y(display: Display?, portrait: Boolean) =
            if (portrait) SharedPreferencesUtils.MEDIA_CLOSE_BUTTON_PORTRAIT_Y
            else SharedPreferencesUtils.MEDIA_CLOSE_BUTTON_LANDSCAPE_Y
    }

    /** Leaves the viewer, sliding off to the right, back to the feed or post it was opened from. */
    @Suppress("DEPRECATION")
    @JvmStatic
    fun close(activity: Activity) {
        if (activity.isFinishing) {
            return
        }
        activity.finish()
        activity.overridePendingTransition(0, R.anim.slide_out_right)
    }

    /**
     * Wires up the viewer's `view_media_close_button`, or takes it out of the viewer if the setting
     * is off. The button stays inside the status bar, the navigation bar and any cutout, which is
     * also as far as it can be dragged.
     *
     * The status bar's height is applied at once, from the system resource, rather than waited for
     * from the window insets: a viewer whose layout does not pass insets down to the button, a tall
     * video for one, would otherwise draw it under the status bar where it cannot be tapped. The
     * insets then refine that where they are known.
     */
    @JvmStatic
    fun bind(activity: Activity, preferences: SharedPreferences) {
        val button = activity.findViewById<MovableFloatingActionButton>(R.id.media_close_button) ?: return
        if (!preferences.getBoolean(SharedPreferencesUtils.MEDIA_CLOSE_BUTTON, true)) {
            (button.parent as? ViewGroup)?.removeView(button)
            return
        }
        button.setOnClickListener { close(activity) }
        button.setHoldToDrag(true)
        val portrait = activity.resources.configuration.orientation == Configuration.ORIENTATION_PORTRAIT
        button.bindRequiredData(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) activity.display else null,
            preferences, portrait, positionKeys
        )

        val params = button.layoutParams as ViewGroup.MarginLayoutParams
        val gap = params.topMargin
        val resources = activity.resources
        val statusBarId = resources.getIdentifier("status_bar_height", "dimen", "android")
        val statusBar = if (statusBarId > 0) resources.getDimensionPixelSize(statusBarId) else 0
        place(button, gap, gap + statusBar, gap, gap)
        ViewCompat.setOnApplyWindowInsetsListener(button) { view, insets ->
            val bars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
            )
            place(view, gap + bars.left, gap + maxOf(statusBar, bars.top), gap + bars.right, gap + bars.bottom)
            insets
        }
        button.doOnLayout { button.setCoordinates() }
        button.post { ViewCompat.requestApplyInsets(button) }
    }

    private fun place(view: View, left: Int, top: Int, right: Int, bottom: Int) {
        val current = view.layoutParams as ViewGroup.MarginLayoutParams
        if (current.leftMargin != left || current.topMargin != top
            || current.rightMargin != right || current.bottomMargin != bottom
        ) {
            current.leftMargin = left
            current.topMargin = top
            current.rightMargin = right
            current.bottomMargin = bottom
            view.layoutParams = current
            // Where it was left is kept as screen coordinates, and the bounds it is held to moved.
            view.post { (view as? MovableFloatingActionButton)?.setCoordinates() }
        }
    }

    @JvmStatic
    fun setShown(activity: Activity, shown: Boolean) {
        activity.findViewById<View>(R.id.media_close_button)?.visibility =
            if (shown) View.VISIBLE else View.GONE
    }

    /** Whether [event] is on the button, which then has the touch to itself. */
    @JvmStatic
    fun isTouching(activity: Activity, event: MotionEvent): Boolean {
        val button = activity.findViewById<View>(R.id.media_close_button) ?: return false
        if (!button.isShown) return false
        val location = IntArray(2)
        button.getLocationOnScreen(location)
        return event.rawX >= location[0] && event.rawX <= location[0] + button.width &&
            event.rawY >= location[1] && event.rawY <= location[1] + button.height
    }

    /** Puts the button back in the top-right corner. */
    @JvmStatic
    fun resetPosition(preferences: SharedPreferences) {
        preferences.edit()
            .remove(SharedPreferencesUtils.MEDIA_CLOSE_BUTTON_PORTRAIT_X)
            .remove(SharedPreferencesUtils.MEDIA_CLOSE_BUTTON_PORTRAIT_Y)
            .remove(SharedPreferencesUtils.MEDIA_CLOSE_BUTTON_LANDSCAPE_X)
            .remove(SharedPreferencesUtils.MEDIA_CLOSE_BUTTON_LANDSCAPE_Y)
            .apply()
    }
}
