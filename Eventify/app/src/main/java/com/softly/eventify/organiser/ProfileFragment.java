package com.softly.eventify.organiser;

import android.app.Dialog;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.softly.eventify.R;
import com.softly.eventify.RoleSelectActivity;
import com.softly.eventify.model.FirestoreEvent;
import com.softly.eventify.service.FirestoreEventRepository;
import com.softly.eventify.service.OrganiserAuthManager;

import java.util.List;

public class ProfileFragment extends Fragment {

    private TextView tvAvatarInitial, tvOrgName;
    private TextView tvStatEvents, tvStatPublished, tvStatPending;
    private TextInputEditText etOrganization, etDepartment, etEmail;

    private final FirestoreEventRepository repository = FirestoreEventRepository.getInstance();

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.organiser_fragment_profile, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        tvAvatarInitial  = view.findViewById(R.id.tvAvatarInitial);
        tvOrgName        = view.findViewById(R.id.tvOrgName);
        tvStatEvents     = view.findViewById(R.id.tvStatEvents);
        tvStatPublished  = view.findViewById(R.id.tvStatPublished);
        tvStatPending    = view.findViewById(R.id.tvStatPending);
        etOrganization   = view.findViewById(R.id.etOrganization);
        etDepartment     = view.findViewById(R.id.etDepartment);
        etEmail          = view.findViewById(R.id.etEmail);

        populateProfileFromSession();

        view.findViewById(R.id.tvChangePassword).setOnClickListener(v -> showChangePasswordDialog());
        view.findViewById(R.id.cardLogout).setOnClickListener(v -> showLogoutDialog());

        loadStats();
    }

    @Override
    public void onResume() {
        super.onResume();
        loadStats();
    }

    // ── Profile display ───────────────────────────────────────────────────────

    private void populateProfileFromSession() {
        OrganiserSession session = OrganiserSession.getInstance();

        String username   = session.getUsername() != null ? session.getUsername() : "";
        String email      = session.getEmail()    != null ? session.getEmail()    : "";
        String deptLabel  = session.getDepartmentLabel();

        // Avatar initial
        if (!username.isEmpty()) {
            tvAvatarInitial.setText(String.valueOf(Character.toUpperCase(username.charAt(0))));
        }
        tvOrgName.setText(username);
        etOrganization.setText(username);
        etDepartment.setText(deptLabel);
        etEmail.setText(email);
    }

    // ── Stats ─────────────────────────────────────────────────────────────────

    private void loadStats() {
        String uid = OrganiserSession.getInstance().getUid();
        if (uid == null) return;

        repository.getOrganiserEvents(uid, new FirestoreEventRepository.OnEventsLoadedCallback() {
            @Override
            public void onSuccess(List<FirestoreEvent> events) {
                if (!isAdded()) return;
                int total     = events.size();
                int published = (int) events.stream().filter(e -> "APPROVED".equals(e.getStatus())).count();
                int pending   = (int) events.stream().filter(e -> "PENDING".equals(e.getStatus())).count();
                tvStatEvents.setText(String.valueOf(total));
                tvStatPublished.setText(String.valueOf(published));
                tvStatPending.setText(String.valueOf(pending));
            }

            @Override
            public void onFailure(String message) { /* keep default zeros */ }
        });
    }

    // ── Change password dialog ────────────────────────────────────────────────

    private void showChangePasswordDialog() {
        View dialogView = LayoutInflater.from(requireContext())
                .inflate(R.layout.organiser_dialog_change_password, null);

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

        if (dialog.getWindow() != null) {
            int width = (int) (requireContext().getResources().getDisplayMetrics().widthPixels * 0.9f);
            dialog.getWindow().setLayout(width, ViewGroup.LayoutParams.WRAP_CONTENT);
        }

        TextInputLayout   tilCurrent  = dialogView.findViewById(R.id.tilCurrentPassword);
        TextInputLayout   tilNew      = dialogView.findViewById(R.id.tilNewPassword);
        TextInputLayout   tilConfirm  = dialogView.findViewById(R.id.tilConfirmPassword);
        TextInputEditText etCurrent   = dialogView.findViewById(R.id.etCurrentPassword);
        TextInputEditText etNew       = dialogView.findViewById(R.id.etNewPassword);
        TextInputEditText etConfirm   = dialogView.findViewById(R.id.etConfirmPassword);
        MaterialButton    btnCancel   = dialogView.findViewById(R.id.btnCancelPasswordChange);
        MaterialButton    btnConfirm  = dialogView.findViewById(R.id.btnConfirmPasswordChange);

        btnCancel.setOnClickListener(v -> dialog.dismiss());

        btnConfirm.setOnClickListener(v -> {
            String current = text(etCurrent);
            String newPwd  = text(etNew);
            String confirm = text(etConfirm);
            boolean valid  = true;

            if (TextUtils.isEmpty(current)) {
                tilCurrent.setError("Current password is required");
                valid = false;
            } else { tilCurrent.setError(null); }

            if (TextUtils.isEmpty(newPwd) || newPwd.length() < 6) {
                tilNew.setError("New password must be at least 6 characters");
                valid = false;
            } else { tilNew.setError(null); }

            if (!newPwd.equals(confirm)) {
                tilConfirm.setError("Passwords do not match");
                valid = false;
            } else { tilConfirm.setError(null); }

            if (!valid) return;

            btnConfirm.setEnabled(false);
            OrganiserAuthManager.getInstance().changePassword(current, newPwd,
                    new OrganiserAuthManager.AuthCallback() {
                        @Override public void onSuccess() {
                            if (!isAdded()) return;
                            dialog.dismiss();
                            Toast.makeText(requireContext(),
                                    "Password changed successfully.", Toast.LENGTH_SHORT).show();
                        }

                        @Override public void onFailure(String message) {
                            if (!isAdded()) return;
                            btnConfirm.setEnabled(true);
                            tilCurrent.setError(message);
                        }
                    });
        });

        dialog.show();
    }

    // ── Logout dialog ─────────────────────────────────────────────────────────

    private void showLogoutDialog() {
        View dialogView = LayoutInflater.from(requireContext())
                .inflate(R.layout.student_dialog_logout, null);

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

        if (dialog.getWindow() != null) {
            int width = (int) (requireContext().getResources().getDisplayMetrics().widthPixels * 0.88f);
            dialog.getWindow().setLayout(width, ViewGroup.LayoutParams.WRAP_CONTENT);
        }

        dialogView.findViewById(R.id.btnNo).setOnClickListener(v -> dialog.dismiss());
        dialogView.findViewById(R.id.btnYes).setOnClickListener(v -> {
            dialog.dismiss();
            OrganiserAuthManager.getInstance().signOut();
            OrganiserSession.getInstance().clear();
            Intent intent = new Intent(requireContext(), RoleSelectActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
        });

        dialog.show();
    }

    private String text(TextInputEditText et) {
        return et.getText() != null ? et.getText().toString().trim() : "";
    }
}
