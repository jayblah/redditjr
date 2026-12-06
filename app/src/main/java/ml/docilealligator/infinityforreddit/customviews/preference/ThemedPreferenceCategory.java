package ml.docilealligator.infinityforreddit.customviews.preference;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.drawable.Drawable;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.View;
import java.util.ArrayList;
import java.util.List;
import android.widget.TextView;
import androidx.annotation.Nullable;
import androidx.appcompat.content.res.AppCompatResources;
import androidx.preference.Preference;
import androidx.preference.PreferenceGroup;
import androidx.preference.PreferenceCategory;
import androidx.preference.PreferenceViewHolder;
import ml.docilealligator.infinityforreddit.R;
import ml.docilealligator.infinityforreddit.customtheme.CustomThemeWrapper;
import ml.docilealligator.infinityforreddit.customtheme.CustomThemeWrapperReceiver;
import ml.docilealligator.infinityforreddit.utils.SharedPreferencesUtils;

// Fields are populated after construction via setCustomThemeWrapper and null-checked
// at use; suppress only the field-init check.
@SuppressWarnings("NullAway.Init")
public class ThemedPreferenceCategory extends PreferenceCategory implements CustomThemeWrapperReceiver {
    private CustomThemeWrapper customThemeWrapper;
    private static final String COLLAPSED_KEY_PREFIX = "settings_category_collapsed_";
    // Marks a row this category hid, so that opening it again shows only those: a row that was
    // already hidden for another reason (Security, on a phone with no lock) must stay hidden.
    private static final String HIDDEN_BY_COLLAPSE = "hidden_by_collapse";
    private boolean collapsed = false;

    public ThemedPreferenceCategory(Context context, AttributeSet attrs, int defStyleAttr, int defStyleRes) {
        super(context, attrs, defStyleAttr, defStyleRes);
    }

    public ThemedPreferenceCategory(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
    }

    public ThemedPreferenceCategory(Context context, AttributeSet attrs) {
        super(context, attrs);
    }

    public ThemedPreferenceCategory(Context context) {
        super(context);
    }

    @Override
    public void onBindViewHolder(PreferenceViewHolder holder) {
        super.onBindViewHolder(holder);
        View titleTextView = holder.findViewById(android.R.id.title);
        holder.setDividerAllowedAbove(false);

        if (customThemeWrapper != null) {
            if (titleTextView instanceof TextView) {
                ((TextView) titleTextView).setTextColor(customThemeWrapper.getColorAccent());
            }
        }

        // A tap on the heading folds the group away or opens it again, and an arrow says which.
        // Set after super's bind: a category is not selectable, so that left no click handler of
        // its own for this to replace.
        if (titleTextView instanceof TextView) {
            TextView title = (TextView) titleTextView;
            Drawable arrow = AppCompatResources.getDrawable(getContext(),
                    collapsed ? R.drawable.ic_expand_more_grey_24dp : R.drawable.ic_expand_less_grey_24dp);
            if (arrow != null) {
                arrow = arrow.mutate();
                if (customThemeWrapper != null) {
                    arrow.setTint(customThemeWrapper.getColorAccent());
                }
                title.setCompoundDrawablesRelativeWithIntrinsicBounds(null, null, arrow, null);
            }
        }
        TypedValue ripple = new TypedValue();
        if (getContext().getTheme().resolveAttribute(android.R.attr.selectableItemBackground, ripple, true)) {
            holder.itemView.setBackgroundResource(ripple.resourceId);
        }
        holder.itemView.setClickable(true);
        holder.itemView.setFocusable(true);
        holder.itemView.setOnClickListener(v -> setCollapsed(!collapsed, true));
    }

    /**
     * Puts the group in the state it was left in. Called once the screen is built and its rows have
     * had their own say about being visible, so only rows that are showing are folded away.
     */
    public void applyStoredState() {
        boolean stored = preferences().getBoolean(stateKey(), false);
        if (stored != collapsed) {
            setCollapsed(stored, false);
        }
    }

    /** Opens the group, for a search result that sits inside it. */
    public void expand() {
        if (collapsed) {
            setCollapsed(false, true);
        }
    }

    public boolean containsKey(@Nullable String key) {
        if (key == null) {
            return false;
        }
        for (Preference member : members()) {
            if (key.equals(member.getKey())) {
                return true;
            }
        }
        return false;
    }

    /**
     * The rows this heading folds away. The settings screens declare a heading as a row of its own
     * with its rows after it, not inside it, so unless it was given children the group is whatever
     * follows it up to the next heading.
     */
    private List<Preference> members() {
        List<Preference> members = new ArrayList<>();
        for (int i = 0; i < getPreferenceCount(); i++) {
            members.add(getPreference(i));
        }
        PreferenceGroup parent = getParent();
        if (!members.isEmpty() || parent == null) {
            return members;
        }
        boolean after = false;
        for (int i = 0; i < parent.getPreferenceCount(); i++) {
            Preference sibling = parent.getPreference(i);
            if (sibling == this) {
                after = true;
            } else if (after) {
                if (sibling instanceof PreferenceCategory) {
                    break;
                }
                members.add(sibling);
            }
        }
        return members;
    }

    @androidx.annotation.VisibleForTesting
    void expandOrCollapseForTest(boolean collapse) {
        setCollapsed(collapse, true);
    }

    private void setCollapsed(boolean collapse, boolean remember) {
        collapsed = collapse;
        for (Preference child : members()) {
            if (collapse) {
                if (child.isVisible()) {
                    child.getExtras().putBoolean(HIDDEN_BY_COLLAPSE, true);
                    child.setVisible(false);
                }
            } else if (child.getExtras().getBoolean(HIDDEN_BY_COLLAPSE, false)) {
                child.getExtras().remove(HIDDEN_BY_COLLAPSE);
                child.setVisible(true);
            }
        }
        if (remember) {
            preferences().edit().putBoolean(stateKey(), collapse).apply();
        }
        // The heading is rebound so its arrow follows.
        notifyChanged();
    }

    // Bookkeeping file, like the other things about the screen rather than the settings themselves,
    // so it is not part of a backup. Keyed by the title and the first row: the headings on
    // different screens share names, and a row's key is what tells two of them apart.
    private SharedPreferences preferences() {
        return getContext().getSharedPreferences(SharedPreferencesUtils.INTERNAL_SHARED_PREFERENCES_FILE,
                Context.MODE_PRIVATE);
    }

    private String stateKey() {
        List<Preference> members = members();
        // The first row's key, or its title: not every row has a key, and the headings on
        // different screens share names.
        Preference first = members.isEmpty() ? null : members.get(0);
        CharSequence firstId = first == null ? null : (first.getKey() != null ? first.getKey() : first.getTitle());
        return COLLAPSED_KEY_PREFIX + getTitle() + "|" + (firstId == null ? "" : firstId);
    }

    @Override
    public void setCustomThemeWrapper(CustomThemeWrapper customThemeWrapper) {
        this.customThemeWrapper = customThemeWrapper;
    }
}
