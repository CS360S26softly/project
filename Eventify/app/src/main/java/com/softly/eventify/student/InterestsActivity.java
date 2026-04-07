package com.softly.eventify.student;

import android.content.Intent;
import android.os.Bundle;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.chip.ChipGroup;
import com.softly.eventify.R;
import com.softly.eventify.model.enums.Category;
import com.softly.eventify.service.FirestoreEventRepository;
import com.softly.eventify.student.SessionManager;

import java.util.ArrayList;
import java.util.List;

/**
 * Shown after a student registers — lets them pick at least one interest
 * category to personalise their event feed.
 *
 * Receives EXTRA_FULL_NAME and EXTRA_EMAIL from RegisterActivity or StudentSignupActivity.
 * After Continue, saves interests to Firestore (if uid is available) then opens the student portal.
 */
public class InterestsActivity extends AppCompatActivity {

    /** Keys forwarded from RegisterActivity / StudentSignupActivity. */
    public static final String EXTRA_FULL_NAME = "full_name";
    public static final String EXTRA_EMAIL     = "email";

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

        findViewById(R.id.btnSkip).setOnClickListener(v -> skipOnboarding());
    }

    private void onSelectionChanged(int count) {
        tvSelectedCount.setText(getString(R.string.interests_count, count, TOTAL));

        boolean hasSelection = count > 0;
        btnContinue.setEnabled(hasSelection);
        btnContinue.setAlpha(hasSelection ? 1f : 0.5f);
    }

    private void launchStudentPortal() {
        ChipGroup chipGroup = findViewById(R.id.chipGroupInterests);

        int[]      chipIds    = {
                R.id.chipTechnology, R.id.chipArts, R.id.chipCareer,
                R.id.chipSocialImpact, R.id.chipBusiness, R.id.chipSports, R.id.chipAcademic
        };
        Category[] categories = {
                Category.TECHNOLOGY, Category.ARTS_AND_CULTURE, Category.CAREER_DEVELOPMENT,
                Category.SOCIAL_IMPACT, Category.BUSINESS, Category.SPORTS, Category.ACADEMIC
        };

        ArrayList<String>  selectedNames  = new ArrayList<>();
        List<Category>     selectedCats   = new ArrayList<>();

        for (int i = 0; i < chipIds.length; i++) {
            com.google.android.material.chip.Chip chip = chipGroup.findViewById(chipIds[i]);
            if (chip != null && chip.isChecked()) {
                selectedNames.add(categories[i].name());
                selectedCats.add(categories[i]);
            }
        }

        // Update session interests
        if (SessionManager.isInitialized()) {
            // Came from StudentSignupActivity — interests were not saved yet, save them now
            SessionManager.setInterests(selectedCats);
            FirestoreEventRepository.getInstance()
                    .updateStudentInterests(SessionManager.getUid(), selectedNames, null);
        } else {
            // Came from RegisterActivity (local-only flow) — init the local session
            String name  = getIntent().getStringExtra(EXTRA_FULL_NAME);
            String email = getIntent().getStringExtra(EXTRA_EMAIL);
            SessionManager.initLocal(name != null ? name : "", email != null ? email : "", selectedCats);
        }

        markOnboardingDone();

        Intent intent = new Intent(this, MainActivity.class);
        intent.putStringArrayListExtra(MainActivity.EXTRA_INTERESTS, selectedNames);
        startActivity(intent);
        finish();
    }

    private void skipOnboarding() {
        markOnboardingDone();
        Intent intent = new Intent(this, MainActivity.class);
        intent.putStringArrayListExtra(MainActivity.EXTRA_INTERESTS, new ArrayList<>());
        startActivity(intent);
        finish();
    }

    private void markOnboardingDone() {
        if (SessionManager.isInitialized()) {
            getSharedPreferences("eventify_prefs", MODE_PRIVATE)
                    .edit()
                    .putBoolean("onboarding_done_" + SessionManager.getUid(), true)
                    .apply();
        }
    }
}
