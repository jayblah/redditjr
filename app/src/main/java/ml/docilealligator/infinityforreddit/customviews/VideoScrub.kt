package ml.docilealligator.infinityforreddit.customviews

import kotlin.math.abs
import kotlin.math.roundToLong

/**
 * The sideways drag that scrubs a video, the same in the single video viewer and in the video pages
 * of galleries and albums.
 */
object VideoScrub {

    /** The most a drag across the whole width moves: a long video is not crossed in one swipe. */
    const val MAX_SPAN_MS = 120_000L

    /** How far a drag goes before it is a scrub, in dp; further than a tap wobbles. */
    const val MIN_DISTANCE_DP = 16

    /** Whether a drag of [dx] across and [dy] up or down is a scrub: far enough, and clearly sideways. */
    @JvmStatic
    fun shouldBegin(dx: Float, dy: Float, minDistance: Float): Boolean =
        abs(dx) >= minDistance && abs(dx) >= 2 * abs(dy)

    /** Where the video is after a drag of [dx] on a screen [width] wide, from [startPosition]. */
    @JvmStatic
    fun target(startPosition: Long, dx: Float, width: Float, duration: Long): Long {
        if (width <= 0f || duration <= 0L) return startPosition
        val span = minOf(duration, MAX_SPAN_MS)
        return (startPosition + (dx / width * span).toLong()).coerceIn(0L, duration)
    }

    /** "1:23 / 17:32 (+15s)": [target], [duration] and the change from [startPosition], all in ms. */
    @JvmStatic
    fun label(startPosition: Long, target: Long, duration: Long): String {
        val change = ((target - startPosition) / 1000.0).roundToLong()
        val sign = if (change >= 0) "+" else "\u2212"
        return "${time(target)} / ${time(duration)} ($sign${abs(change)}s)"
    }

    private fun time(ms: Long): String {
        val seconds = ms / 1000
        return "${seconds / 60}:${(seconds % 60).toString().padStart(2, '0')}"
    }
}
