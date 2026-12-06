package ml.docilealligator.infinityforreddit.utils;

import android.content.Context;
import android.view.View;
import android.widget.PopupMenu;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import ml.docilealligator.infinityforreddit.R;

/**
 * What the Download button of a media viewer offers: saving the item on screen and, where they
 * apply, setting it as the wallpaper and saving the whole gallery. One button instead of three, so
 * the toolbar stays as short for a gallery as it is for a single picture.
 */
public final class MediaDownloadMenu {
    private MediaDownloadMenu() {
        // Prevent instantiation
    }

    /**
     * Asks which of the offered actions to run, anchored to the button that was tapped. With only
     * the one to choose from the menu would be a pointless extra tap, so it runs at once.
     *
     * @param downloadThis      saves the item on screen.
     * @param downloadThisLabel names what is saved: image, GIF or video.
     * @param setWallpaper      null when the item cannot be a wallpaper (a GIF or a video).
     * @param downloadAll       null when this is not a gallery or album.
     * @param downloadAllLabel  names the gallery or album; ignored when {@code downloadAll} is null.
     */
    public static void show(Context context, View anchor,
                            @StringRes int downloadThisLabel, Runnable downloadThis,
                            @Nullable Runnable setWallpaper,
                            @StringRes int downloadAllLabel, @Nullable Runnable downloadAll) {
        if (setWallpaper == null && downloadAll == null) {
            downloadThis.run();
            return;
        }
        PopupMenu menu = new PopupMenu(context, anchor);
        menu.getMenu().add(0, 0, 0, downloadThisLabel);
        if (setWallpaper != null) {
            menu.getMenu().add(0, 1, 1, R.string.action_set_wallpaper);
        }
        if (downloadAll != null) {
            menu.getMenu().add(0, 2, 2, downloadAllLabel);
        }
        menu.setOnMenuItemClickListener(item -> {
            switch (item.getItemId()) {
                case 0:
                    downloadThis.run();
                    break;
                case 1:
                    if (setWallpaper != null) setWallpaper.run();
                    break;
                default:
                    if (downloadAll != null) downloadAll.run();
                    break;
            }
            return true;
        });
        menu.show();
    }
}
