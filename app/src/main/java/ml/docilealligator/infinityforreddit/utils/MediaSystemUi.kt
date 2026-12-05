package ml.docilealligator.infinityforreddit.utils

import android.view.View
import androidx.core.graphics.Insets
import androidx.core.view.WindowInsetsCompat

/** The system bars of a full-screen media viewer: shown with the toolbar, hidden with it. */
object MediaSystemUi {

    private const val LAYOUT = View.SYSTEM_UI_FLAG_LAYOUT_STABLE or
        View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION or
        View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN

    private const val HIDDEN = LAYOUT or
        View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or
        View.SYSTEM_UI_FLAG_FULLSCREEN or
        View.SYSTEM_UI_FLAG_IMMERSIVE

    /**
     * The system bars and cutout as they are when shown, whether or not they are at the moment.
     *
     * A viewer that sizes its bars from the live insets moves them as the system bars slide in and
     * out, which is an animation on top of the toolbar's own that nobody asked for. These stay put.
     */
    @JvmStatic
    fun stableInsets(insets: WindowInsetsCompat): Insets = insets.getInsetsIgnoringVisibility(
        WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
    )

    @Suppress("DEPRECATION")
    @JvmStatic
    fun apply(view: View, hidden: Boolean) {
        view.systemUiVisibility = if (hidden) HIDDEN else LAYOUT
    }
}
