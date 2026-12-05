package ml.docilealligator.infinityforreddit.utils

import android.app.Activity
import android.view.View
import android.view.ViewGroup
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import ml.docilealligator.infinityforreddit.R

/**
 * Closing a full-screen media viewer. Every viewer has the same round button in its top corner,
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

    /** Wires up the viewer's `view_media_close_button`, kept clear of the status bar and a cutout. */
    @JvmStatic
    fun bind(activity: Activity) {
        val button = activity.findViewById<View>(R.id.media_close_button) ?: return
        button.setOnClickListener { close(activity) }
        val params = button.layoutParams as ViewGroup.MarginLayoutParams
        val startMargin = params.leftMargin
        val topMargin = params.topMargin
        ViewCompat.setOnApplyWindowInsetsListener(button) { view, insets ->
            val bars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
            )
            val current = view.layoutParams as ViewGroup.MarginLayoutParams
            if (current.leftMargin != startMargin + bars.left || current.topMargin != topMargin + bars.top) {
                current.leftMargin = startMargin + bars.left
                current.topMargin = topMargin + bars.top
                view.layoutParams = current
            }
            insets
        }
    }

    @JvmStatic
    fun setShown(activity: Activity, shown: Boolean) {
        activity.findViewById<View>(R.id.media_close_button)?.visibility =
            if (shown) View.VISIBLE else View.GONE
    }
}
