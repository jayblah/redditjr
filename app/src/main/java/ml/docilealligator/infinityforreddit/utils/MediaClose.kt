package ml.docilealligator.infinityforreddit.utils

import android.app.Activity
import android.view.View
import android.view.ViewGroup
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import ml.docilealligator.infinityforreddit.R

/**
 * Closing a full-screen media viewer. Every viewer has the same round button in its top-right corner,
 * which shows and hides with the bars, and every way out of one (the button, a swipe, a tap at the
 * end of a gallery) leaves the same way.
 */
object MediaClose {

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
     * Wires up the viewer's `view_media_close_button`, which always sits in the top-right corner
     * below the status bar and clear of any cutout. The status bar's height is applied at once, from
     * the system resource, rather than waited for from the window insets: a viewer whose layout
     * does not pass insets down to the button, a tall video for one, would otherwise draw it under
     * the status bar where it cannot be tapped. The insets then refine that where they are known.
     */
    @JvmStatic
    fun bind(activity: Activity) {
        val button = activity.findViewById<View>(R.id.media_close_button) ?: return
        button.setOnClickListener { close(activity) }
        val params = button.layoutParams as ViewGroup.MarginLayoutParams
        val baseEnd = params.marginEnd
        val baseTop = params.topMargin
        val resources = activity.resources
        val statusBarId = resources.getIdentifier("status_bar_height", "dimen", "android")
        val statusBar = if (statusBarId > 0) resources.getDimensionPixelSize(statusBarId) else 0
        place(button, baseEnd, baseTop + statusBar)
        ViewCompat.setOnApplyWindowInsetsListener(button) { view, insets ->
            val bars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
            )
            val end = if (view.layoutDirection == View.LAYOUT_DIRECTION_RTL) bars.left else bars.right
            place(view, baseEnd + end, baseTop + maxOf(statusBar, bars.top))
            insets
        }
        button.post { ViewCompat.requestApplyInsets(button) }
    }

    private fun place(view: View, end: Int, top: Int) {
        val current = view.layoutParams as ViewGroup.MarginLayoutParams
        if (current.marginEnd != end || current.topMargin != top) {
            current.marginEnd = end
            current.topMargin = top
            view.layoutParams = current
        }
    }

    @JvmStatic
    fun setShown(activity: Activity, shown: Boolean) {
        activity.findViewById<View>(R.id.media_close_button)?.visibility =
            if (shown) View.VISIBLE else View.GONE
    }
}
