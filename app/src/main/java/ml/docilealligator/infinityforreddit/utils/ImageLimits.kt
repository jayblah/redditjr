package ml.docilealligator.infinityforreddit.utils

/** What the app asks of Glide and the full-screen image viewer when it decodes an image. */
object ImageLimits {

    /**
     * The most pixels an image is decoded at, past which it is downsampled to save memory. This was
     * a setting under Device that nobody should have needed: raising it only made large images
     * crash the app.
     */
    const val MAX_PIXELS = 5_000_000
}
