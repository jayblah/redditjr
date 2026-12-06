package ml.docilealligator.infinityforreddit.bottomsheetfragments;


import android.content.Context;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.content.res.AppCompatResources;
import androidx.fragment.app.Fragment;
import ml.docilealligator.infinityforreddit.R;
import ml.docilealligator.infinityforreddit.activities.BaseActivity;
import ml.docilealligator.infinityforreddit.customviews.LandscapeExpandedRoundedBottomSheetDialogFragment;
import ml.docilealligator.infinityforreddit.databinding.FragmentPostLayoutBottomSheetBinding;
import ml.docilealligator.infinityforreddit.utils.SharedPreferencesUtils;

/**
 * A simple {@link Fragment} subclass.
 */
public class PostLayoutBottomSheetFragment extends LandscapeExpandedRoundedBottomSheetDialogFragment {

    private BaseActivity activity;

    public PostLayoutBottomSheetFragment() {
        // Required empty public constructor
    }


    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        // Inflate the layout for this fragment
        FragmentPostLayoutBottomSheetBinding binding = FragmentPostLayoutBottomSheetBinding.inflate(inflater, container, false);

        binding.cardLayoutTextViewPostLayoutBottomSheetFragment.setOnClickListener(view -> {
            ((PostLayoutSelectionCallback) activity).postLayoutSelected(SharedPreferencesUtils.POST_LAYOUT_CARD);
            dismiss();
        });
        binding.compactLayout2TextViewPostLayoutBottomSheetFragment.setOnClickListener(view -> {
            ((PostLayoutSelectionCallback) activity).postLayoutSelected(SharedPreferencesUtils.POST_LAYOUT_COMPACT_2);
            dismiss();
        });
        binding.cardLayout3TextViewPostLayoutBottomSheetFragment.setOnClickListener(view -> {
            ((PostLayoutSelectionCallback) activity).postLayoutSelected(SharedPreferencesUtils.POST_LAYOUT_CARD_3);
            dismiss();
        });
        binding.mediaFocusedLayoutTextViewPostLayoutBottomSheetFragment.setOnClickListener(view -> {
            ((PostLayoutSelectionCallback) activity).postLayoutSelected(SharedPreferencesUtils.POST_LAYOUT_MEDIA_FOCUSED);
            dismiss();
        });

        // The layout in use gets the same check mark the sort type sheets give theirs.
        int current = activity.currentPostLayout();
        TextView selected = null;
        if (current == SharedPreferencesUtils.POST_LAYOUT_CARD) {
            selected = binding.cardLayoutTextViewPostLayoutBottomSheetFragment;
        } else if (current == SharedPreferencesUtils.POST_LAYOUT_COMPACT_2) {
            selected = binding.compactLayout2TextViewPostLayoutBottomSheetFragment;
        } else if (current == SharedPreferencesUtils.POST_LAYOUT_CARD_3) {
            selected = binding.cardLayout3TextViewPostLayoutBottomSheetFragment;
        } else if (current == SharedPreferencesUtils.POST_LAYOUT_MEDIA_FOCUSED) {
            selected = binding.mediaFocusedLayoutTextViewPostLayoutBottomSheetFragment;
        }
        if (selected != null) {
            selected.setCompoundDrawablesRelativeWithIntrinsicBounds(null, null,
                    AppCompatResources.getDrawable(activity, R.drawable.ic_check_circle_day_night_24dp), null);
        }

        return binding.getRoot();
    }

    @Override
    public void onAttach(@NonNull Context context) {
        super.onAttach(context);
        this.activity = (BaseActivity) context;
    }

    public interface PostLayoutSelectionCallback {
        void postLayoutSelected(int postLayout);
    }
}
