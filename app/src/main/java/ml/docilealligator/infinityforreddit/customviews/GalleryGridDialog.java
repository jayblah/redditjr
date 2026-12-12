package ml.docilealligator.infinityforreddit.customviews;

import android.app.Dialog;
import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.bumptech.glide.Glide;
import java.util.List;
import ml.docilealligator.infinityforreddit.R;

/**
 * Every item of a gallery or album as a grid of thumbnails; tap one to go to it.
 *
 * <p>The tiles never get smaller than {@link #MIN_TILE_DP}. A fixed number of columns would turn a
 * large gallery into a page of specks on a phone, so the column count follows the width instead,
 * and the grid scrolls: a long gallery costs more scrolling, not smaller pictures. The item being
 * viewed has a white frame, and every tile carries its number, which is what the reader needs to
 * find their place again in a long one.
 */
public final class GalleryGridDialog {
    /** The smallest a thumbnail is allowed to be: three across on a 360dp phone. */
    private static final int MIN_TILE_DP = 104;
    private static final int GAP_DP = 2;
    /** How far, as a share of the screen height, a pull must go to be let go of for good. */
    private static final float PULL_COMMIT = 0.2f;

    public static final class Item {
        /** A picture to show, or null for one that has none (a video): the tile shows a play mark. */
        @Nullable
        final String thumbnailUrl;
        final boolean isVideo;

        public Item(@Nullable String thumbnailUrl, boolean isVideo) {
            this.thumbnailUrl = thumbnailUrl;
            this.isVideo = isVideo;
        }
    }

    public interface OnItemPicked {
        void onItemPicked(int index);
    }

    private GalleryGridDialog() {
        // Prevent instantiation
    }

    public static void show(Context context, List<Item> items, int currentIndex, OnItemPicked onPicked) {
        show(context, items, currentIndex, onPicked, null, null);
    }

    /**
     * As above, but closing the grid by any means (the X, Back, pulling down past the top) runs
     * {@code onClosed}, which leaves the viewer too, back to where it was opened from; only picking
     * a tile goes on to an item. Pulling up past the bottom runs {@code onPullUp} (null where there
     * is nothing to open).
     *
     * <p>A pull only counts if the finger went down while the grid was already at that end, so
     * scrolling to an end and carrying on never closes it; the grid follows the finger and fades,
     * and letting go past a fifth of the screen commits, anything less springs back.
     */
    public static void show(Context context, List<Item> items, int currentIndex, OnItemPicked onPicked,
                            @Nullable Runnable onClosed, @Nullable Runnable onPullUp) {
        // Black and full screen, like the viewer it opens over.
        Dialog dialog = new Dialog(context, android.R.style.Theme_Black_NoTitleBar_Fullscreen);
        float density = context.getResources().getDisplayMetrics().density;
        // Leaving is the X, Back and a pull down. The grid stays up while the viewer finishes, so the
        // single image under it is never seen on the way out; it goes with the activity.
        Runnable leave = onClosed != null ? onClosed : dialog::dismiss;
        dialog.setOnKeyListener((d, keyCode, event) -> {
            if (keyCode == android.view.KeyEvent.KEYCODE_BACK && event.getAction() == android.view.KeyEvent.ACTION_UP) {
                leave.run();
                return true;
            }
            return keyCode == android.view.KeyEvent.KEYCODE_BACK;
        });
        if (context instanceof androidx.lifecycle.LifecycleOwner) {
            ((androidx.lifecycle.LifecycleOwner) context).getLifecycle().addObserver(
                    (androidx.lifecycle.LifecycleEventObserver) (source, event) -> {
                        if (event == androidx.lifecycle.Lifecycle.Event.ON_DESTROY) {
                            dialog.dismiss();
                        }
                    });
        }

        LinearLayout root = new LinearLayout(context);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.BLACK);

        LinearLayout header = new LinearLayout(context);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(dp(density, 16), dp(density, 4), dp(density, 4), dp(density, 4));
        TextView title = new TextView(context);
        title.setText(context.getString(R.string.gallery_grid_title, items.size()));
        title.setTextColor(Color.WHITE);
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18);
        header.addView(title, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        ImageView close = new ImageView(context);
        close.setImageResource(R.drawable.ic_close_24dp);
        close.setContentDescription(context.getString(R.string.gallery_grid_close));
        close.setScaleType(ImageView.ScaleType.CENTER);
        close.setBackgroundResource(selectableBackground(context));
        close.setOnClickListener(v -> leave.run());
        header.addView(close, new LinearLayout.LayoutParams(dp(density, 48), dp(density, 48)));
        root.addView(header, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        RecyclerView grid = new RecyclerView(context);
        int gap = dp(density, GAP_DP);
        grid.setPadding(gap, 0, gap, 0);
        grid.setClipToPadding(false);
        GridLayoutManager layoutManager = new GridLayoutManager(context, 3);
        grid.setLayoutManager(layoutManager);
        grid.setAdapter(new Adapter(items, currentIndex, density, index -> {
            dialog.dismiss();
            onPicked.onItemPicked(index);
        }));
        // The columns follow the width the grid actually gets, which is not the screen's: it loses
        // the system bars' insets, and it changes if the window is resized.
        grid.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> {
            int width = r - l - grid.getPaddingLeft() - grid.getPaddingRight();
            int columns = Math.max(2, width / dp(density, MIN_TILE_DP));
            if (layoutManager.getSpanCount() != columns) {
                layoutManager.setSpanCount(columns);
            }
        });
        grid.addOnItemTouchListener(new EdgePull(grid, root, dialog, leave, onPullUp));
        // Start with the item being viewed in sight, in a long gallery.
        grid.scrollToPosition(Math.max(0, currentIndex));
        root.addView(grid, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        // Keep the header and the last row clear of the system bars.
        ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
            androidx.core.graphics.Insets bars = insets.getInsets(
                    WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout());
            v.setPadding(bars.left, bars.top, bars.right, 0);
            grid.setPadding(gap, 0, gap, bars.bottom);
            return WindowInsetsCompat.CONSUMED;
        });

        dialog.setContentView(root);
        dialog.show();
    }

    /** Pulling the grid past its top or bottom edge, with the grid following the finger. */
    private static final class EdgePull implements RecyclerView.OnItemTouchListener {
        private final RecyclerView grid;
        private final View content;
        private final Dialog dialog;
        private final Runnable leave;
        @Nullable
        private final Runnable onPullUp;
        private final int slop;
        private float startX;
        private float startY;
        private boolean atTop;
        private boolean atBottom;
        private boolean pulling;
        private float offset;

        EdgePull(RecyclerView grid, View content, Dialog dialog, Runnable leave, @Nullable Runnable onPullUp) {
            this.leave = leave;
            this.grid = grid;
            this.content = content;
            this.dialog = dialog;
            this.onPullUp = onPullUp;
            this.slop = android.view.ViewConfiguration.get(grid.getContext()).getScaledTouchSlop();
        }

        @Override
        public boolean onInterceptTouchEvent(@NonNull RecyclerView rv, @NonNull android.view.MotionEvent e) {
            switch (e.getActionMasked()) {
                case android.view.MotionEvent.ACTION_DOWN:
                    startX = e.getRawX();
                    startY = e.getRawY();
                    atTop = !grid.canScrollVertically(-1);
                    atBottom = !grid.canScrollVertically(1);
                    pulling = false;
                    offset = 0;
                    return false;
                case android.view.MotionEvent.ACTION_MOVE:
                    if (pulling) {
                        return true;
                    }
                    float dx = e.getRawX() - startX;
                    float dy = e.getRawY() - startY;
                    if (Math.abs(dy) > slop && Math.abs(dy) > 2 * Math.abs(dx)
                            && ((dy > 0 && atTop) || (dy < 0 && atBottom && onPullUp != null))) {
                        pulling = true;
                        return true;
                    }
                    return false;
                default:
                    return false;
            }
        }

        @Override
        public void onTouchEvent(@NonNull RecyclerView rv, @NonNull android.view.MotionEvent e) {
            float height = Math.max(1, content.getHeight());
            float dy = e.getRawY() - startY;
            switch (e.getActionMasked()) {
                case android.view.MotionEvent.ACTION_MOVE:
                    offset = dy > 0 ? (atTop ? dy : 0) : (atBottom && onPullUp != null ? dy : 0);
                    content.setTranslationY(offset);
                    content.setAlpha(1f - 0.6f * Math.min(1f, Math.abs(offset) / height));
                    break;
                case android.view.MotionEvent.ACTION_UP:
                    pulling = false;
                    if (Math.abs(offset) > PULL_COMMIT * height) {
                        boolean pulledDown = offset > 0;
                        content.animate().translationY(pulledDown ? height : -height).alpha(0f)
                                .setDuration(120).withEndAction(() -> {
                                    if (pulledDown) {
                                        leave.run();
                                    } else {
                                        dialog.dismiss();
                                        if (onPullUp != null) {
                                            onPullUp.run();
                                        }
                                    }
                                }).start();
                    } else {
                        springBack();
                    }
                    break;
                case android.view.MotionEvent.ACTION_CANCEL:
                    pulling = false;
                    springBack();
                    break;
                default:
                    break;
            }
        }

        private void springBack() {
            content.animate().translationY(0f).alpha(1f).setDuration(150).start();
        }

        @Override
        public void onRequestDisallowInterceptTouchEvent(boolean disallowIntercept) {
        }
    }

    private static int selectableBackground(Context context) {
        TypedValue value = new TypedValue();
        context.getTheme().resolveAttribute(android.R.attr.selectableItemBackgroundBorderless, value, true);
        return value.resourceId;
    }

    private static int dp(float density, int dp) {
        return Math.round(dp * density);
    }

    private static final class Adapter extends RecyclerView.Adapter<Adapter.Holder> {
        private final List<Item> items;
        private final int currentIndex;
        private final float density;
        private final OnItemPicked onPicked;

        Adapter(List<Item> items, int currentIndex, float density, OnItemPicked onPicked) {
            this.items = items;
            this.currentIndex = currentIndex;
            this.density = density;
            this.onPicked = onPicked;
        }

        @NonNull
        @Override
        public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            return new Holder(new Tile(parent.getContext(), density));
        }

        @Override
        public void onBindViewHolder(@NonNull Holder holder, int position) {
            Item item = items.get(position);
            Tile tile = holder.tile;
            Context context = tile.getContext();
            tile.picture.setImageDrawable(null);
            if (item.thumbnailUrl != null) {
                Glide.with(context).asBitmap().load(item.thumbnailUrl).centerCrop().into(tile.picture);
            }
            tile.play.setVisibility(item.isVideo ? View.VISIBLE : View.GONE);
            tile.number.setText(String.valueOf(position + 1));
            tile.frame.setVisibility(position == currentIndex ? View.VISIBLE : View.GONE);
            tile.setContentDescription(context.getString(R.string.gallery_grid_item_description, position + 1));
            tile.setOnClickListener(v -> {
                int adapterPosition = holder.getBindingAdapterPosition();
                if (adapterPosition != RecyclerView.NO_POSITION) {
                    onPicked.onItemPicked(adapterPosition);
                }
            });
        }

        @Override
        public void onViewRecycled(@NonNull Holder holder) {
            Glide.with(holder.tile.getContext()).clear(holder.tile.picture);
        }

        @Override
        public int getItemCount() {
            return items.size();
        }

        static final class Holder extends RecyclerView.ViewHolder {
            final Tile tile;

            Holder(Tile tile) {
                super(tile);
                this.tile = tile;
            }
        }
    }

    /** One thumbnail: square, with its number in a corner and a frame if it is the current one. */
    private static final class Tile extends FrameLayout {
        final ImageView picture;
        final ImageView play;
        final TextView number;
        final View frame;

        Tile(Context context, float density) {
            super(context);
            int gap = dp(density, GAP_DP);
            setLayoutParams(new RecyclerView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            setPadding(gap, gap, gap, gap);
            setClickable(true);
            setFocusable(true);

            picture = new ImageView(context);
            picture.setScaleType(ImageView.ScaleType.CENTER_CROP);
            picture.setBackgroundColor(0xFF1E1E1E);
            addView(picture, new LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

            play = new ImageView(context);
            play.setImageResource(R.drawable.ic_play_circle_36dp);
            addView(play, new LayoutParams(dp(density, 36), dp(density, 36), Gravity.CENTER));

            number = new TextView(context);
            number.setTextColor(Color.WHITE);
            number.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
            number.setTypeface(number.getTypeface(), Typeface.BOLD);
            number.setPadding(dp(density, 6), dp(density, 2), dp(density, 6), dp(density, 2));
            GradientDrawable pill = new GradientDrawable();
            pill.setColor(0xB0000000);
            pill.setCornerRadius(dp(density, 8));
            number.setBackground(pill);
            LayoutParams numberParams = new LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT,
                    Gravity.BOTTOM | Gravity.END);
            numberParams.setMargins(0, 0, dp(density, 4), dp(density, 4));
            addView(number, numberParams);

            frame = new View(context);
            GradientDrawable outline = new GradientDrawable();
            outline.setColor(Color.TRANSPARENT);
            outline.setStroke(dp(density, 3), Color.WHITE);
            frame.setBackground(outline);
            addView(frame, new LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        }

        // Square whatever the column count: the height is the width the column gave it.
        @Override
        protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
            super.onMeasure(widthMeasureSpec, widthMeasureSpec);
        }
    }
}
