package ml.docilealligator.infinityforreddit.fragments;

import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;

/**
 * A page of a full-screen media viewer whose bars follow the screen's hidden state.
 *
 * The state is the screen's, but each page draws its own bars, and the pager keeps the pages next to
 * the current one built already. Without being told, those would still show their bars after the
 * reader hid them and flash them as the swipe to that page began.
 */
public interface ToolbarStateFollower {

    /** Shows or hides this page's bars to match the screen. Does nothing before the view exists. */
    void applyToolbarState();

    /** Tells every page that follows the screen that the state changed. */
    static void applyToAll(FragmentManager fragmentManager) {
        for (Fragment fragment : fragmentManager.getFragments()) {
            if (fragment instanceof ToolbarStateFollower) {
                ((ToolbarStateFollower) fragment).applyToolbarState();
            }
        }
    }
}
