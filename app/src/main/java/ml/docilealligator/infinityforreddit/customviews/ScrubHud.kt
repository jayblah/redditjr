package ml.docilealligator.infinityforreddit.customviews

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.util.TypedValue
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.TextView
import kotlin.math.roundToInt

/**
 * The pill over a video that reads out a sideways scrub: where it is going, out of how long, and how
 * far that is from where the drag started. It fills its parent only to place the pill, and takes no
 * touches.
 */
class ScrubHud private constructor(context: Context) : FrameLayout(context) {

    private val pill = TextView(context).apply {
        setTextColor(Color.WHITE)
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 18f)
        typeface = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            Typeface.create(Typeface.DEFAULT, 600, false)
        } else {
            Typeface.DEFAULT_BOLD
        }
        fontFeatureSettings = "tnum"
        maxLines = 1
        setPadding(dp(14), dp(8), dp(14), dp(8))
        background = GradientDrawable().apply {
            setColor(Color.argb(179, 0, 0, 0))
            cornerRadius = dp(8).toFloat()
        }
    }

    init {
        visibility = GONE
        addView(pill, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT))
    }

    /** Shows, or updates, the readout for a scrub from [startPosition] to [target], in milliseconds. */
    fun show(startPosition: Long, target: Long, duration: Long) {
        pill.text = VideoScrub.label(startPosition, target, duration)
        visibility = VISIBLE
    }

    fun hide() {
        visibility = GONE
    }

    // Centred across, with the middle of the pill 40% of the way down.
    override fun onLayout(changed: Boolean, left: Int, top: Int, right: Int, bottom: Int) {
        val x = (right - left - pill.measuredWidth) / 2
        val y = ((bottom - top) * 0.4f - pill.measuredHeight / 2f).roundToInt()
        pill.layout(x, y, x + pill.measuredWidth, y + pill.measuredHeight)
    }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).roundToInt()

    companion object {
        /** Puts a hidden readout over everything already in [parent]. */
        @JvmStatic
        fun attach(parent: ViewGroup): ScrubHud = ScrubHud(parent.context).also {
            parent.addView(it, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
        }
    }
}
