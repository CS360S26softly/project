package com.softly.eventify.admin;

import android.app.Dialog;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.bumptech.glide.Glide;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;
import com.softly.eventify.R;
import com.softly.eventify.RoleSelectActivity;
import com.softly.eventify.service.FirestoreEventRepository;
import com.softly.eventify.service.OrganiserAuthManager;

import java.util.List;

/**
 * Admin profile fragment supporting profile-image upload and basic account editing.
 */
public class ProfileFragment extends Fragment {

    private TextView        tvAvatarInitial, tvAdminName;
    private FrameLayout     flAvatarFallback;
    private ImageView       ivAvatarImage;
    private TextInputEditText etAdminName, etEmail, etDepartment;
    private TextView        tvStatTotal, tvStatPending, tvStatApproved;

    private ActivityResultLauncher<String> imagePickerLauncher;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        imagePickerLauncher = registerForActivityResult(
                new ActivityResultContracts.GetContent(),
                uri -> { if (uri != null) uploadProfileImage(uri); }
        );
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.admin_fragment_profile, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        tvAvatarInitial = view.findViewById(R.id.tvAvatarInitial);
        tvAdminName     = view.findViewById(R.id.tvAdminName);
        flAvatarFallback = view.findViewById(R.id.flAvatarFallback);
        ivAvatarImage   = view.findViewById(R.id.ivAvatarImage);
        etAdminName     = view.findViewById(R.id.etAdminName);
        etEmail         = view.findViewById(R.id.etEmail);
        etDepartment    = view.findViewById(R.id.etDepartment);
        tvStatTotal     = view.findViewById(R.id.tvStatTotal);
        tvStatPending   = view.findViewById(R.id.tvStatPending);
        tvStatApproved  = view.findViewById(R.id.tvStatApproved);

        View btnNotification = view.findViewById(R.id.btnHeaderNotification);
        if (btnNotification != null) {
            btnNotification.setOnClickListener(v ->
                    startActivity(new Intent(requireContext(), AdminNotificationsActivity.class)));
        }

        populateFromSession();
        loadProfileImage();
        loadStats();

        view.findViewById(R.id.flAvatarContainer).setOnClickListener(v ->
                imagePickerLauncher.launch("image/*"));

        view.findViewById(R.id.tvEdit).setOnClickListener(v -> showChangePasswordDialog());

        view.findViewById(R.id.cardLogout).setOnClickListener(v -> {
            OrganiserAuthManager.getInstance().signOut();
            AdminSession.getInstance().clear();
            Intent intent = new Intent(requireActivity(), RoleSelectActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
        });
    }

    @Override
    public void onResume() {
        super.onResume();
        loadStats();
    }

    // ── Profile image ─────────────────────────────────────────────────────────

    private void loadProfileImage() {
        String uid = AdminSession.getInstance().getUid();
        if (uid == null) return;

        String cached = AdminSession.getInstance().getProfileImageUrl();
        if (cached != null && !cached.isEmpty()) {
            showProfileImage(cached);
            return;
        }

        FirestoreEventRepository.getInstance().getAdminProfileImageUrl(uid, url -> {
            if (!isAdded()) return;
            if (url != null && !url.isEmpty()) {
                AdminSession.getInstance().setProfileImageUrl(url);
                showProfileImage(url);
            }
        });
    }

    private void showProfileImage(String url) {
        if (!isAdded()) return;
        flAvatarFallback.setVisibility(View.GONE);
        ivAvatarImage.setVisibility(View.VISIBLE);
        Glide.with(this)
                .load(url)
                .circleCrop()
                .placeholder(R.drawable.bg_avatar)
                .into(ivAvatarImage);
    }

    private void uploadProfileImage(Uri uri) {
        String uid = AdminSession.getInstance().getUid();
        if (uid == null) {
            Toast.makeText(requireContext(), "Not signed in.", Toast.LENGTH_SHORT).show();
            return;
        }

        StorageReference ref = FirebaseStorage.getInstance()
                .getReference("admins/" + uid + "/profile.jpg");
        ref.putFile(uri)
                .continueWithTask(task -> {
                    if (!task.isSuccessful()) throw task.getException();
                    return ref.getDownloadUrl();
                })
                .addOnSuccessListener(downloadUri -> {
                    if (!isAdded()) return;
                    String url = downloadUri.toString();
                    AdminSession.getInstance().setProfileImageUrl(url);
                    FirestoreEventRepository.getInstance().updateAdminProfileImageUrl(uid, url);
                    showProfileImage(url);
                })
                .addOnFailureListener(e -> {
                    if (!isAdded()) return;
                    Toast.makeText(requireContext(),
                            "Upload failed: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }

    // ── Session data ──────────────────────────────────────────────────────────

    private void populateFromSession() {
        AdminSession session = AdminSession.getInstance();
        String name  = session.getName()       != null ? session.getName()       : "";
        String email = session.getEmail()      != null ? session.getEmail()      : "";
        String dept  = session.getDepartment() != null ? session.getDepartment() : "CCA";

        tvAvatarInitial.setText(session.getInitial());
        tvAdminName.setText(name);
        etAdminName.setText(name);
        etEmail.setText(email);
        etDepartment.setText(dept);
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

        TextInputLayout   tilCurrent = dialogView.findViewById(R.id.tilCurrentPassword);
        TextInputLayout   tilNew     = dialogView.findViewById(R.id.tilNewPassword);
        TextInputLayout   tilConfirm = dialogView.findViewById(R.id.tilConfirmPassword);
        TextInputEditText etCurrent  = dialogView.findViewById(R.id.etCurrentPassword);
        TextInputEditText etNew      = dialogView.findViewById(R.id.etNewPassword);
        TextInputEditText etConfirm  = dialogView.findViewById(R.id.etConfirmPassword);
        MaterialButton    btnCancel  = dialogView.findViewById(R.id.btnCancelPasswordChange);
        MaterialButton    btnConfirm = dialogView.findViewById(R.id.btnConfirmPasswordChange);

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

    private String text(TextInputEditText et) {
        return et.getText() != null ? et.getText().toString().trim() : "";
    }

    private void loadStats() {
        FirestoreEventRepository.getInstance().getAllEvents(
                new FirestoreEventRepository.OnEventsLoadedCallback() {
                    @Override
                    public void onSuccess(List<com.softly.eventify.model.FirestoreEvent> events) {
                        if (!isAdded()) return;
                        int total    = events.size();
                        int pending  = (int) events.stream().filter(e -> "PENDING".equals(e.getStatus())).count();
                        int approved = (int) events.stream().filter(e -> "APPROVED".equals(e.getStatus())).count();
                        tvStatTotal.setText(String.valueOf(total));
                        tvStatPending.setText(String.valueOf(pending));
                        tvStatApproved.setText(String.valueOf(approved));
                    }

                    @Override
                    public void onFailure(String message) { /* keep zeros */ }
                });
    }
}
