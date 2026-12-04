package ml.docilealligator.infinityforreddit.utils

import android.view.View

/** The system bars of a full-screen media viewer: shown with the toolbar, hidden with it. */
object MediaSystemUi {

    private const val LAYOUT = View.SYSTEM_UI_FLAG_LAYOUT_STABLE or
        View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION or
        View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN

    private const val HIDDEN = LAYOUT or
        View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or
        View.SYSTEM_UI_FLAG_FULLSCREEN or
        View.SYSTEM_UI_FLAG_IMMERSIVE

    @Suppress("DEPRECATION")
    @JvmStatic
    fun apply(view: View, hidden: Boolean) {
        view.systemUiVisibility = if (hidden) HIDDEN else LAYOUT
    }
}
