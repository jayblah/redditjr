package ml.docilealligator.infinityforreddit.customviews;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.util.AttributeSet;
import android.view.Display;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewParent;
import androidx.annotation.Nullable;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import ml.docilealligator.infinityforreddit.customviews.slidr.widget.SliderPanel;
import ml.docilealligator.infinityforreddit.utils.SharedPreferencesUtils;

/**
 * A floating action button that can be moved. Where it has been left is kept, once for each
 * orientation, under the keys of its [PositionKeys].
 *
 * It moves in one of two ways. By default a press that drags far enough carries it along, and a
 * long press runs its long-click action as well. With {@link #setHoldToDrag} a quick tap clicks it
 * and nothing else does: holding it for a moment lifts it, and it then follows the finger until
 * the finger leaves the screen.
 */
public class MovableFloatingActionButton extends FloatingActionButton implements View.OnTouchListener {
    private final static float CLICK_DRAG_TOLERANCE = 50;
    private final static long HOLD_MS = 300;

    /** The preference keys a button keeps its position under. */
    public interface PositionKeys {
        String x(@Nullable Display display, boolean portrait);

        String y(@Nullable Display display, boolean portrait);
    }

    private static final PositionKeys POST_DETAIL_KEYS = new PositionKeys() {
        @Override
        public String x(@Nullable Display display, boolean portrait) {
            return portrait ? SharedPreferencesUtils.getPostDetailFabPortraitX(display)
                    : SharedPreferencesUtils.getPostDetailFabLandscapeX(display);
        }

        @Override
        public String y(@Nullable Display display, boolean portrait) {
            return portrait ? SharedPreferencesUtils.getPostDetailFabPortraitY(display)
                    : SharedPreferencesUtils.getPostDetailFabLandscapeY(display);
        }
    };

    private long downTime = 0;
    private boolean moved = false;
    private boolean longClicked = false;

    private float downRawX, downRawY;
    private float dX, dY;

    @Nullable
    private Display display;
    @Nullable
    private SharedPreferences postDetailsSharedPreferences;
    private boolean portrait;
    private PositionKeys positionKeys = POST_DETAIL_KEYS;
    @Nullable
    private SliderPanel sliderPanel;

    private boolean holdToDrag;
    /** Hold to drag: the button has been lifted and is following the finger. */
    private boolean dragging;
    /** Hold to drag: the finger moved before the hold finished, so this press is not a tap or a drag. */
    private boolean slipped;
    private final Runnable lift = () -> {
        dragging = true;
        performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
    };

    public MovableFloatingActionButton(Context context) {
        super(context);
        init();
    }

    public MovableFloatingActionButton(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public MovableFloatingActionButton(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init();
    }

    private void init() {
        setOnTouchListener(this);
        new Handler(Looper.getMainLooper()).post(() -> {
            ViewParent parent = getParent();
            while (parent != null) {
                if (parent instanceof SliderPanel) {
                    sliderPanel = (SliderPanel) parent;
                    break;
                }
                parent = parent.getParent();
            }
        });
    }

    /** Whether holding the button, instead of dragging it at once, is what picks it up. */
    public void setHoldToDrag(boolean holdToDrag) {
        this.holdToDrag = holdToDrag;
    }

    @Override
    public boolean onTouch(View view, MotionEvent motionEvent) {
        if (holdToDrag) {
            return onTouchHoldToDrag(motionEvent);
        }

        int action = motionEvent.getAction();
        if (action == MotionEvent.ACTION_DOWN) {
            downTime = System.currentTimeMillis();
            moved = false;

            downRawX = motionEvent.getRawX();
            downRawY = motionEvent.getRawY();
            dX = view.getX() - downRawX;
            dY = view.getY() - downRawY;

            if (sliderPanel != null) {
                sliderPanel.lock();
            }

            return true;

        } else if (action == MotionEvent.ACTION_MOVE) {
            if (!moved) {
                if (System.currentTimeMillis() - downTime >= 300) {
                    if (!longClicked) {
                        longClicked = true;
                        return performLongClick();
                    } else {
                        moved = true;
                    }
                }
                float upRawX = motionEvent.getRawX();
                float upRawY = motionEvent.getRawY();

                float upDX = upRawX - downRawX;
                float upDY = upRawY - downRawY;

                if (Math.abs(upDX) < CLICK_DRAG_TOLERANCE && Math.abs(upDY) < CLICK_DRAG_TOLERANCE) {
                    return true;
                } else {
                    moved = true;
                }
            }

            float newX = clampX(motionEvent.getRawX() + dX);
            float newY = clampY(motionEvent.getRawY() + dY);

            saveCoordinates(newX, newY);

            view.animate()
                    .x(newX)
                    .y(newY)
                    .setDuration(0)
                    .start();
            return true;
        } else if (action == MotionEvent.ACTION_UP) {
            if (longClicked) {
                longClicked = false;
                return true;
            }

            float upRawX = motionEvent.getRawX();
            float upRawY = motionEvent.getRawY();

            float upDX = upRawX - downRawX;
            float upDY = upRawY - downRawY;

            if (sliderPanel != null) {
                sliderPanel.unlock();
            }

            if (Math.abs(upDX) < CLICK_DRAG_TOLERANCE && Math.abs(upDY) < CLICK_DRAG_TOLERANCE) {
                return System.currentTimeMillis() - downTime >= 300 ? performLongClick() : performClick();
            } else {
                return true;
            }
        } else {
            if (sliderPanel != null) {
                sliderPanel.unlock();
            }
            return super.onTouchEvent(motionEvent);
        }
    }

    private boolean onTouchHoldToDrag(MotionEvent motionEvent) {
        switch (motionEvent.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                downTime = SystemClock.uptimeMillis();
                downRawX = motionEvent.getRawX();
                downRawY = motionEvent.getRawY();
                dX = getX() - downRawX;
                dY = getY() - downRawY;
                dragging = false;
                slipped = false;
                // Whatever is under this button, a pager or a drag-to-dismiss, is not to take the
                // gesture over once it is a drag of this.
                if (getParent() != null) {
                    getParent().requestDisallowInterceptTouchEvent(true);
                }
                if (sliderPanel != null) {
                    sliderPanel.lock();
                }
                postDelayed(lift, HOLD_MS);
                return true;
            case MotionEvent.ACTION_MOVE:
                if (!dragging) {
                    if (Math.abs(motionEvent.getRawX() - downRawX) >= CLICK_DRAG_TOLERANCE
                            || Math.abs(motionEvent.getRawY() - downRawY) >= CLICK_DRAG_TOLERANCE) {
                        // Moving on before the hold finished is a swipe that began here.
                        slipped = true;
                        removeCallbacks(lift);
                    }
                    return true;
                }
                setX(clampX(motionEvent.getRawX() + dX));
                setY(clampY(motionEvent.getRawY() + dY));
                return true;
            case MotionEvent.ACTION_UP:
                removeCallbacks(lift);
                if (sliderPanel != null) {
                    sliderPanel.unlock();
                }
                if (dragging) {
                    dragging = false;
                    saveCoordinates(getX(), getY());
                } else if (!slipped && SystemClock.uptimeMillis() - downTime < HOLD_MS) {
                    performClick();
                }
                return true;
            default:
                removeCallbacks(lift);
                dragging = false;
                if (sliderPanel != null) {
                    sliderPanel.unlock();
                }
                return true;
        }
    }

    /** Keeps the button from going past the left or right side of its parent, margins included. */
    private float clampX(float x) {
        ViewGroup.MarginLayoutParams layoutParams = (ViewGroup.MarginLayoutParams) getLayoutParams();
        int parentWidth = ((View) getParent()).getWidth();
        return Math.min(parentWidth - getWidth() - layoutParams.rightMargin, Math.max(layoutParams.leftMargin, x));
    }

    /** Keeps the button from going past the top or bottom of its parent, margins included. */
    private float clampY(float y) {
        ViewGroup.MarginLayoutParams layoutParams = (ViewGroup.MarginLayoutParams) getLayoutParams();
        int parentHeight = ((View) getParent()).getHeight();
        return Math.min(parentHeight - getHeight() - layoutParams.bottomMargin, Math.max(layoutParams.topMargin, y));
    }

    private void setPositionEnsureVisibility(float newX, float newY) {
        setX(clampX(newX));
        setY(clampY(newY));
    }

    public void bindRequiredData(@Nullable Display display, SharedPreferences postDetailsSharedPreferences, boolean portrait) {
        bindRequiredData(display, postDetailsSharedPreferences, portrait, POST_DETAIL_KEYS);
    }

    public void bindRequiredData(@Nullable Display display, SharedPreferences sharedPreferences, boolean portrait,
                                 PositionKeys positionKeys) {
        this.display = display;
        this.postDetailsSharedPreferences = sharedPreferences;
        this.portrait = portrait;
        this.positionKeys = positionKeys;
    }

    /** Puts the button where it was left, if it was ever moved. */
    public void setCoordinates() {
        if (postDetailsSharedPreferences == null) {
            return;
        }

        String xKey = positionKeys.x(display, portrait);
        String yKey = positionKeys.y(display, portrait);
        if (postDetailsSharedPreferences.contains(xKey) && postDetailsSharedPreferences.contains(yKey)) {
            setPositionEnsureVisibility(postDetailsSharedPreferences.getFloat(xKey, 0),
                    postDetailsSharedPreferences.getFloat(yKey, 0));
        }
    }

    public void resetCoordinates() {
        if (postDetailsSharedPreferences != null) {
            postDetailsSharedPreferences
                    .edit()
                    .remove(positionKeys.x(display, portrait))
                    .remove(positionKeys.y(display, portrait))
                    .apply();
        }

        setTranslationX(0);
        setTranslationY(0);
    }

    private void saveCoordinates(float x, float y) {
        if (postDetailsSharedPreferences == null) {
            return;
        }

        postDetailsSharedPreferences.edit()
                .putFloat(positionKeys.x(display, portrait), x)
                .putFloat(positionKeys.y(display, portrait), y)
                .apply();
    }
}
