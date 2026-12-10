package ml.docilealligator.infinityforreddit.customviews

import kotlin.math.abs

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
}
