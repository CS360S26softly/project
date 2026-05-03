package com.softly.eventify.organiser;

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
import com.softly.eventify.model.FirestoreEvent;
import com.softly.eventify.organiser.adapter.DelegateAdapter;
import com.softly.eventify.service.FirestoreEventRepository;
import com.softly.eventify.service.OrganiserAuthManager;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Organiser profile fragment supporting profile-image upload and account details editing.
 */
public class ProfileFragment extends Fragment {

    private TextView      tvAvatarInitial, tvOrgName;
    private FrameLayout   flAvatarFallback;
    private ImageView     ivAvatarImage;
    private TextView      tvStatEvents, tvStatPublished, tvStatPending;
    private TextInputEditText etOrganization, etDepartment, etEmail;

    private ActivityResultLauncher<String> imagePickerLauncher;

    private final FirestoreEventRepository repository = FirestoreEventRepository.getInstance();

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        imagePickerLauncher = registerForActivityResult(
                new ActivityResultContracts.GetContent(),
                uri -> {
                    if (uri != null) uploadProfileImage(uri);
                }
        );
    }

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

        view.findViewById(R.id.btnHeaderNotification).setOnClickListener(v ->
                startActivity(new Intent(requireContext(), OrganiserNotificationsActivity.class)));

        tvAvatarInitial  = view.findViewById(R.id.tvAvatarInitial);
        tvOrgName        = view.findViewById(R.id.tvOrgName);
        flAvatarFallback = view.findViewById(R.id.flAvatarFallback);
        ivAvatarImage    = view.findViewById(R.id.ivAvatarImage);
        tvStatEvents     = view.findViewById(R.id.tvStatEvents);
        tvStatPublished  = view.findViewById(R.id.tvStatPublished);
        tvStatPending    = view.findViewById(R.id.tvStatPending);
        etOrganization   = view.findViewById(R.id.etOrganization);
        etDepartment     = view.findViewById(R.id.etDepartment);
        etEmail          = view.findViewById(R.id.etEmail);

        populateProfileFromSession();

        if (OrganiserSession.getInstance().isDelegateMode()) {
            view.findViewById(R.id.tvChangePassword).setVisibility(View.GONE);
            view.findViewById(R.id.btnGrantAccess).setVisibility(View.GONE);
        } else {
            view.findViewById(R.id.flAvatarContainer).setOnClickListener(v ->
                    imagePickerLauncher.launch("image/*"));
            view.findViewById(R.id.tvChangePassword).setOnClickListener(v -> showChangePasswordDialog());
            view.findViewById(R.id.btnGrantAccess).setOnClickListener(v -> showGrantAccessDialog());
        }

        view.findViewById(R.id.cardLogout).setOnClickListener(v -> showLogoutDialog());

        loadProfileImage();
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

        String username  = session.getUsername() != null ? session.getUsername() : "";
        String email     = session.getEmail()    != null ? session.getEmail()    : "";
        String deptLabel = session.getDepartmentLabel();

        if (!username.isEmpty()) {
            tvAvatarInitial.setText(String.valueOf(Character.toUpperCase(username.charAt(0))));
        }
        tvOrgName.setText(username);
        etOrganization.setText(username);
        etDepartment.setText(deptLabel);
        etEmail.setText(email);
    }

    private void loadProfileImage() {
        String uid = OrganiserSession.getInstance().getUid();
        if (uid == null) return;

        repository.getOrganiserProfileImageUrl(uid, url -> {
            if (!isAdded()) return;
            if (url != null && !url.isEmpty()) {
                showProfileImage(url);
            }
        });
    }

    private void showProfileImage(String url) {
        flAvatarFallback.setVisibility(View.GONE);
        ivAvatarImage.setVisibility(View.VISIBLE);
        Glide.with(this)
                .load(url)
                .circleCrop()
                .placeholder(R.drawable.bg_avatar)
                .into(ivAvatarImage);
    }

    // ── Profile image upload ──────────────────────────────────────────────────

    private void uploadProfileImage(Uri imageUri) {
        String uid = OrganiserSession.getInstance().getUid();
        if (uid == null) return;

        StorageReference ref = FirebaseStorage.getInstance()
                .getReference("organisers/" + uid + "/profile.jpg");

        ref.putFile(imageUri)
                .addOnSuccessListener(taskSnapshot ->
                        ref.getDownloadUrl()
                                .addOnSuccessListener(downloadUri -> {
                                    String url = downloadUri.toString();
                                    repository.updateOrganiserProfileImageUrl(uid, url);
                                    if (isAdded()) showProfileImage(url);
                                })
                                .addOnFailureListener(e -> showUploadError())
                )
                .addOnFailureListener(e -> showUploadError());
    }

    private void showUploadError() {
        if (!isAdded()) return;
        Toast.makeText(requireContext(), "Failed to upload profile image.", Toast.LENGTH_SHORT).show();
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

    // ── Grant access dialog ───────────────────────────────────────────────────

    private void showGrantAccessDialog() {
        View dialogView = LayoutInflater.from(requireContext())
                .inflate(R.layout.organiser_dialog_grant_access, null);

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
            int width = (int) (requireContext().getResources().getDisplayMetrics().widthPixels * 0.92f);
            dialog.getWindow().setLayout(width, ViewGroup.LayoutParams.WRAP_CONTENT);
        }

        TextInputLayout   tilEmail   = dialogView.findViewById(R.id.tilStudentEmail);
        TextInputEditText etEmail    = dialogView.findViewById(R.id.etStudentEmail);
        MaterialButton    btnAdd     = dialogView.findViewById(R.id.btnAddDelegate);
        MaterialButton    btnDone    = dialogView.findViewById(R.id.btnDone);
        TextView          tvError    = dialogView.findViewById(R.id.tvDelegateError);
        TextView          tvNone     = dialogView.findViewById(R.id.tvNoDelegates);
        RecyclerView      rv         = dialogView.findViewById(R.id.rvDelegates);

        rv.setLayoutManager(new LinearLayoutManager(requireContext()));

        List<Map<String, Object>> delegates = new ArrayList<>();
        DelegateAdapter[] adapterHolder = new DelegateAdapter[1];
        adapterHolder[0] = new DelegateAdapter(delegates, delegate -> {
            String studentUid = (String) delegate.get("studentUid");
            String orgUid     = OrganiserSession.getInstance().getUid();
            if (studentUid == null || orgUid == null) return;
            repository.revokeDelegateAccess(orgUid, studentUid,
                    new FirestoreEventRepository.OnOperationCallback() {
                        @Override public void onSuccess() {
                            if (!isAdded()) return;
                            delegates.remove(delegate);
                            adapterHolder[0].notifyDataSetChanged();
                            tvNone.setVisibility(delegates.isEmpty() ? View.VISIBLE : View.GONE);
                        }
                        @Override public void onFailure(String msg) {
                            if (!isAdded()) return;
                            Toast.makeText(requireContext(),
                                    "Failed to remove access.", Toast.LENGTH_SHORT).show();
                        }
                    });
        });
        DelegateAdapter adapter = adapterHolder[0];
        rv.setAdapter(adapter);

        // Load current delegates
        String orgUid = OrganiserSession.getInstance().getUid();
        if (orgUid != null) {
            repository.getDelegateStudents(orgUid,
                    new FirestoreEventRepository.OnDelegateStudentsCallback() {
                        @Override public void onSuccess(List<Map<String, Object>> result) {
                            if (!isAdded()) return;
                            delegates.clear();
                            delegates.addAll(result);
                            adapter.notifyDataSetChanged();
                            tvNone.setVisibility(delegates.isEmpty() ? View.VISIBLE : View.GONE);
                        }
                        @Override public void onFailure(String msg) { /* keep empty state */ }
                    });
        }

        btnAdd.setOnClickListener(v -> {
            String email = etEmail.getText() != null ? etEmail.getText().toString().trim() : "";
            if (email.isEmpty()) {
                tilEmail.setError("Enter a student email");
                return;
            }
            tilEmail.setError(null);
            tvError.setVisibility(View.GONE);
            btnAdd.setEnabled(false);

            OrganiserSession session = OrganiserSession.getInstance();
            repository.grantDelegateAccess(
                    session.getUid(), session.getUsername(), session.getEmail(),
                    session.getDepartment(), email,
                    new FirestoreEventRepository.OnOperationCallback() {
                        @Override public void onSuccess() {
                            if (!isAdded()) return;
                            btnAdd.setEnabled(true);
                            etEmail.setText("");
                            // Reload list
                            repository.getDelegateStudents(session.getUid(),
                                    new FirestoreEventRepository.OnDelegateStudentsCallback() {
                                        @Override public void onSuccess(List<Map<String, Object>> result) {
                                            if (!isAdded()) return;
                                            delegates.clear();
                                            delegates.addAll(result);
                                            adapter.notifyDataSetChanged();
                                            tvNone.setVisibility(delegates.isEmpty() ? View.VISIBLE : View.GONE);
                                        }
                                        @Override public void onFailure(String msg) {}
                                    });
                        }
                        @Override public void onFailure(String msg) {
                            if (!isAdded()) return;
                            btnAdd.setEnabled(true);
                            tvError.setText(msg != null ? msg : "Student not found.");
                            tvError.setVisibility(View.VISIBLE);
                        }
                    });
        });

        btnDone.setOnClickListener(v -> dialog.dismiss());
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
            if (OrganiserSession.getInstance().isDelegateMode()) {
                // Delegate student: just clear the organiser session and return to student portal
                OrganiserSession.getInstance().clear();
                Intent intent = new Intent(requireContext(),
                        com.softly.eventify.student.MainActivity.class);
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
                startActivity(intent);
            } else {
                OrganiserAuthManager.getInstance().signOut();
                OrganiserSession.getInstance().clear();
                Intent intent = new Intent(requireContext(), RoleSelectActivity.class);
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                startActivity(intent);
            }
        });

        dialog.show();
    }

    private String text(TextInputEditText et) {
        return et.getText() != null ? et.getText().toString().trim() : "";
    }
}
