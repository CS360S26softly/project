package com.softly.eventify.student.dialog;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.firebase.auth.AuthCredential;
import com.google.firebase.auth.EmailAuthProvider;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.softly.eventify.R;
import com.softly.eventify.service.FirestoreEventRepository;
import com.softly.eventify.student.SessionManager;

/**
 * Bottom-sheet dialog for editing the student's display name and password via Firebase Auth.
 */
public class EditProfileDialog extends BottomSheetDialogFragment {

    public interface OnSaveListener { void onSaved(); }
    private OnSaveListener saveListener;
    public void setOnSaveListener(OnSaveListener l) { this.saveListener = l; }

    @Nullable @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.student_dialog_edit_profile, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        TextInputEditText etName     = view.findViewById(R.id.etFullName);
        TextInputEditText etEmail    = view.findViewById(R.id.etEmail);
        TextInputLayout   tilConfirm = view.findViewById(R.id.tilConfirmPassword);

        etName.setText(SessionManager.getStudentName());
        etEmail.setText(SessionManager.getStudentEmail());
        // Email field is read-only (changing email via Firebase requires re-auth)
        etEmail.setEnabled(false);

        view.findViewById(R.id.btnCancel).setOnClickListener(v -> dismiss());

        view.findViewById(R.id.btnSave).setOnClickListener(v -> {
            String name = etName.getText() != null ? etName.getText().toString().trim() : "";
            if (TextUtils.isEmpty(name)) {
                ((TextInputLayout) view.findViewById(R.id.tilFullName)).setError("Name is required");
                return;
            }

            TextInputLayout tilOld     = view.findViewById(R.id.tilOldPassword);
            TextInputLayout tilNew     = view.findViewById(R.id.tilNewPassword);
            TextInputEditText etNew     = view.findViewById(R.id.etNewPassword);
            TextInputEditText etConfirm = view.findViewById(R.id.etConfirmPassword);
            TextInputEditText etOld     = view.findViewById(R.id.etOldPassword);
            String oldPwd  = etOld.getText() != null ? etOld.getText().toString() : "";
            String newPwd  = etNew    .getText() != null ? etNew    .getText().toString() : "";
            String confPwd = etConfirm.getText() != null ? etConfirm.getText().toString() : "";
            boolean isPasswordChangeRequested =
                    !oldPwd.isEmpty() || !newPwd.isEmpty() || !confPwd.isEmpty();

            tilOld.setError(null);
            tilNew.setError(null);
            tilConfirm.setError(null);

            if (isPasswordChangeRequested && oldPwd.isEmpty()) {
                tilOld.setError("Old password is required");
                return;
            }

            if (isPasswordChangeRequested && (newPwd.isEmpty() || newPwd.length() < 6)) {
                tilNew.setError("New password must be at least 6 characters");
                return;
            }

            if (isPasswordChangeRequested && !newPwd.equals(confPwd)) {
                tilConfirm.setError("Passwords do not match");
                return;
            }

            saveChanges(name, isPasswordChangeRequested ? oldPwd : null,
                    isPasswordChangeRequested ? newPwd : null, tilOld);
        });
    }

    private void saveChanges(String newName, @Nullable String oldPassword,
                             @Nullable String newPassword,
                             @NonNull TextInputLayout tilOldPassword) {
        // 1. Persist name to Firestore (fire-and-forget)
        if (SessionManager.isInitialized()) {
            FirestoreEventRepository.getInstance()
                    .updateStudentName(SessionManager.getUid(), newName, null);
        }

        // 2. Update local session name without touching anything else
        SessionManager.setName(newName);

        // 3. Update Firebase Auth password if the user filled in a new one
        if (newPassword != null) {
            FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
            if (user == null || user.getEmail() == null || oldPassword == null) {
                if (getContext() != null) {
                    Toast.makeText(getContext(),
                            "No signed-in user found to update password.",
                            Toast.LENGTH_LONG).show();
                }
                return;
            }

            AuthCredential credential = EmailAuthProvider
                    .getCredential(user.getEmail(), oldPassword);
            user.reauthenticate(credential)
                    .addOnSuccessListener(v -> user.updatePassword(newPassword)
                            .addOnSuccessListener(v2 -> {
                                if (getContext() != null) {
                                    Toast.makeText(getContext(),
                                            "Password updated.", Toast.LENGTH_SHORT).show();
                                }
                                if (saveListener != null) saveListener.onSaved();
                                dismiss();
                            })
                            .addOnFailureListener(e -> {
                                if (getContext() != null) {
                                    Toast.makeText(getContext(),
                                            "Password update failed: " + e.getMessage(),
                                            Toast.LENGTH_LONG).show();
                                }
                            }))
                    .addOnFailureListener(e -> tilOldPassword.setError("Old password is incorrect"));
            return;
        }

        if (saveListener != null) saveListener.onSaved();
        dismiss();
    }
}
