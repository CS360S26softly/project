package com.softly.eventify.student.dialog;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.softly.eventify.R;
import com.softly.eventify.model.enums.Category;
import com.softly.eventify.service.FirestoreEventRepository;
import com.softly.eventify.student.SessionManager;

import java.util.ArrayList;
import java.util.List;

/**
 * Bottom-sheet dialog for editing a student's event category interests; persists changes to Firestore.
 */
public class EditInterestsDialog extends BottomSheetDialogFragment {

    public interface OnSaveListener { void onSave(List<Category> selected); }

    private OnSaveListener saveListener;

    public void setOnSaveListener(OnSaveListener l) { this.saveListener = l; }

    @Nullable @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.student_dialog_edit_interests, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        ChipGroup group   = view.findViewById(R.id.chipGroupInterests);
        TextView  tvCount = view.findViewById(R.id.tvCount);

        // Pre-check current interests
        List<Category> current = SessionManager.getInterests();
        setChipChecked(group, R.id.chipTechnology,   current.contains(Category.TECHNOLOGY));
        setChipChecked(group, R.id.chipArts,          current.contains(Category.ARTS_AND_CULTURE));
        setChipChecked(group, R.id.chipCareer,        current.contains(Category.CAREER_DEVELOPMENT));
        setChipChecked(group, R.id.chipSocialImpact,  current.contains(Category.SOCIAL_IMPACT));
        setChipChecked(group, R.id.chipBusiness,      current.contains(Category.BUSINESS));
        setChipChecked(group, R.id.chipSports,        current.contains(Category.SPORTS));
        setChipChecked(group, R.id.chipAcademic,      current.contains(Category.ACADEMIC));

        updateCount(tvCount, group.getCheckedChipIds().size());
        group.setOnCheckedStateChangeListener((g, ids) ->
                updateCount(tvCount, ids.size()));

        view.findViewById(R.id.btnCancel).setOnClickListener(v -> dismiss());
        view.findViewById(R.id.btnSave).setOnClickListener(v -> {
            List<Category> selected = collectSelected(group);
            SessionManager.setInterests(selected);

            // Persist to Firestore if the student is logged in
            if (SessionManager.isInitialized()) {
                List<String> names = new ArrayList<>();
                for (Category c : selected) names.add(c.name());
                FirestoreEventRepository.getInstance()
                        .updateStudentInterests(SessionManager.getUid(), names, null);
            }

            if (saveListener != null) saveListener.onSave(selected);
            dismiss();
        });
    }

    private void setChipChecked(ChipGroup group, int chipId, boolean checked) {
        Chip chip = group.findViewById(chipId);
        if (chip != null) chip.setChecked(checked);
    }

    private void updateCount(TextView tv, int count) {
        tv.setText(count + " of 7 selected");
    }

    private List<Category> collectSelected(ChipGroup group) {
        List<Category> result = new ArrayList<>();
        int[] chipIds  = { R.id.chipTechnology, R.id.chipArts, R.id.chipCareer,
                           R.id.chipSocialImpact, R.id.chipBusiness, R.id.chipSports, R.id.chipAcademic };
        Category[] cats = { Category.TECHNOLOGY, Category.ARTS_AND_CULTURE, Category.CAREER_DEVELOPMENT,
                            Category.SOCIAL_IMPACT, Category.BUSINESS, Category.SPORTS, Category.ACADEMIC };
        for (int i = 0; i < chipIds.length; i++) {
            Chip chip = group.findViewById(chipIds[i]);
            if (chip != null && chip.isChecked()) result.add(cats[i]);
        }
        return result;
    }
}
