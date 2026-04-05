package com.softly.eventify.student;

import android.app.Dialog;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.textfield.TextInputEditText;
import com.softly.eventify.LoginActivity;
import com.softly.eventify.R;
import com.softly.eventify.model.enums.Category;
import com.softly.eventify.student.dialog.EditInterestsDialog;
import com.softly.eventify.student.dialog.EditProfileDialog;

import java.util.List;

public class ProfileFragment extends Fragment {

    @Nullable @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.student_fragment_profile, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        populateProfile(view);

        // Edit profile
        view.findViewById(R.id.tvEditProfile).setOnClickListener(v -> {
            EditProfileDialog dlg = new EditProfileDialog();
            dlg.setOnSaveListener(() -> populateProfile(view));
            dlg.show(getChildFragmentManager(), "editProfile");
        });

        // Edit interests
        view.findViewById(R.id.tvEditInterests).setOnClickListener(v -> {
            EditInterestsDialog dlg = new EditInterestsDialog();
            dlg.setOnSaveListener(selected -> refreshInterestChips(
                    view.findViewById(R.id.chipGroupInterests), selected));
            dlg.show(getChildFragmentManager(), "editInterests");
        });

        // Header buttons
        view.findViewById(R.id.btnBookmark).setOnClickListener(v ->
                ((MainActivity) requireActivity()).showLiked());
        view.findViewById(R.id.btnNotification).setOnClickListener(v ->
                startActivity(new Intent(requireContext(), NotificationsActivity.class)));

        // Logout button
        view.findViewById(R.id.btnLogout).setOnClickListener(v -> showLogoutDialog());
    }

    private void showLogoutDialog() {
        android.view.View dialogView = android.view.LayoutInflater.from(requireContext())
                .inflate(R.layout.student_dialog_logout, null);

        // Round the card
        GradientDrawable bg = new GradientDrawable();
        bg.setShape(GradientDrawable.RECTANGLE);
        bg.setCornerRadius(24 * getResources().getDisplayMetrics().density);
        bg.setColor(androidx.core.content.ContextCompat.getColor(
                requireContext(), R.color.primary_color));
        dialogView.setBackground(bg);
        dialogView.setClipToOutline(true);

        Dialog dialog = new Dialog(requireContext());
        dialog.requestWindowFeature(android.view.Window.FEATURE_NO_TITLE);
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        }
        dialog.setContentView(dialogView);

        // Set width to 88% of screen
        if (dialog.getWindow() != null) {
            int width = (int) (requireContext().getResources().getDisplayMetrics().widthPixels * 0.88f);
            dialog.getWindow().setLayout(width, android.view.ViewGroup.LayoutParams.WRAP_CONTENT);
        }

        dialogView.findViewById(R.id.btnNo).setOnClickListener(v -> dialog.dismiss());
        dialogView.findViewById(R.id.btnYes).setOnClickListener(v -> {
            dialog.dismiss();
            Intent intent = new Intent(requireContext(), LoginActivity.class);
            intent.putExtra(LoginActivity.EXTRA_ROLE, LoginActivity.ROLE_STUDENT);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
        });

        dialog.show();
    }

    @Override public void onResume() {
        super.onResume();
        if (getView() != null) populateProfile(getView());
    }

    private void populateProfile(View view) {
        ((android.widget.TextView) view.findViewById(R.id.tvInitial))
                .setText(SessionManager.getInitial());
        ((android.widget.TextView) view.findViewById(R.id.tvName))
                .setText(SessionManager.getStudentName());

        TextInputEditText etName  = view.findViewById(R.id.etFullName);
        TextInputEditText etEmail = view.findViewById(R.id.etEmail);
        etName.setText(SessionManager.getStudentName());
        etEmail.setText(SessionManager.getStudentEmail());

        refreshInterestChips(view.findViewById(R.id.chipGroupInterests),
                SessionManager.getInterests());
    }

    private void refreshInterestChips(ChipGroup group, List<Category> interests) {
        group.removeAllViews();
        for (Category cat : interests) {
            Chip chip = new Chip(requireContext());
            chip.setText(categoryLabel(cat));
            chip.setCheckable(false);
            chip.setClickable(false);
            chip.setChipBackgroundColorResource(R.color.secondary_color);
            chip.setTextColor(getResources().getColor(R.color.dark_text, null));
            group.addView(chip);
        }
    }

    private String categoryLabel(Category c) {
        switch (c) {
            case TECHNOLOGY:         return "Technology";
            case ARTS_AND_CULTURE:   return "Arts & Culture";
            case CAREER_DEVELOPMENT: return "Career Development";
            case SOCIAL_IMPACT:      return "Social Impact";
            case BUSINESS:           return "Business";
            case SPORTS:             return "Sports";
            case ACADEMIC:           return "Academic";
            default:                 return c.name();
        }
    }
}
