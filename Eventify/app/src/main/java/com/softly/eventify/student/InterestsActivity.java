package com.softly.eventify.student;

import android.content.Intent;
import android.os.Bundle;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.chip.ChipGroup;
import com.softly.eventify.R;
import com.softly.eventify.model.enums.Category;

import java.util.ArrayList;

/**
 * Shown after a student registers — lets them pick at least one interest
 * category to personalise their event feed.
 *
 * Receives EXTRA_FULL_NAME and EXTRA_EMAIL from RegisterActivity.
 * After Continue, forwards to the student portal main screen.
 */
public class InterestsActivity extends AppCompatActivity {

    private static final int TOTAL = 7;

    private TextView      tvSelectedCount;
    private MaterialButton btnContinue;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.student_activity_interests);

        tvSelectedCount = findViewById(R.id.tvSelectedCount);
        btnContinue     = findViewById(R.id.btnContinue);

        ChipGroup chipGroup = findViewById(R.id.chipGroupInterests);
        chipGroup.setOnCheckedStateChangeListener((group, checkedIds) ->
                onSelectionChanged(checkedIds.size()));

        btnContinue.setOnClickListener(v -> launchStudentPortal());
    }

    private void onSelectionChanged(int count) {
        tvSelectedCount.setText(getString(R.string.interests_count, count, TOTAL));

        boolean hasSelection = count > 0;
        btnContinue.setEnabled(hasSelection);
        btnContinue.setAlpha(hasSelection ? 1f : 0.5f);
    }

    private void launchStudentPortal() {
        // Collect selected category names to pass to the student portal for "Your Interests" filter
        ChipGroup chipGroup = findViewById(R.id.chipGroupInterests);
        ArrayList<String> selectedInterests = new ArrayList<>();

        int[] chipIds = {
                R.id.chipTechnology, R.id.chipArts, R.id.chipCareer,
                R.id.chipSocialImpact, R.id.chipBusiness, R.id.chipSports, R.id.chipAcademic
        };
        Category[] categories = {
                Category.TECHNOLOGY, Category.ARTS_AND_CULTURE, Category.CAREER_DEVELOPMENT,
                Category.SOCIAL_IMPACT, Category.BUSINESS, Category.SPORTS, Category.ACADEMIC
        };

        for (int i = 0; i < chipIds.length; i++) {
            com.google.android.material.chip.Chip chip = chipGroup.findViewById(chipIds[i]);
            if (chip != null && chip.isChecked()) {
                selectedInterests.add(categories[i].name());
            }
        }

        Intent intent = new Intent(this, MainActivity.class);
        intent.putStringArrayListExtra(MainActivity.EXTRA_INTERESTS, selectedInterests);
        // Pass registration data along
        if (getIntent().getExtras() != null) intent.putExtras(getIntent().getExtras());
        startActivity(intent);
        finish();
    }
}
