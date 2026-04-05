package com.softly.eventify.student.dialog;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.softly.eventify.R;
import com.softly.eventify.student.SessionManager;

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

        TextInputEditText etName    = view.findViewById(R.id.etFullName);
        TextInputEditText etEmail   = view.findViewById(R.id.etEmail);
        TextInputLayout   tilNew    = view.findViewById(R.id.tilNewPassword);
        TextInputLayout   tilConfirm = view.findViewById(R.id.tilConfirmPassword);

        etName.setText(SessionManager.getStudentName());
        etEmail.setText(SessionManager.getStudentEmail());

        view.findViewById(R.id.btnCancel).setOnClickListener(v -> dismiss());

        view.findViewById(R.id.btnSave).setOnClickListener(v -> {
            String name = etName.getText() != null ? etName.getText().toString().trim() : "";
            if (TextUtils.isEmpty(name)) {
                ((TextInputLayout) view.findViewById(R.id.tilFullName)).setError("Name is required");
                return;
            }
            // Validate new password match if provided
            TextInputEditText etNew     = view.findViewById(R.id.etNewPassword);
            TextInputEditText etConfirm = view.findViewById(R.id.etConfirmPassword);
            String newPwd  = etNew.getText() != null ? etNew.getText().toString() : "";
            String confPwd = etConfirm.getText() != null ? etConfirm.getText().toString() : "";
            if (!newPwd.isEmpty() && !newPwd.equals(confPwd)) {
                tilConfirm.setError("Passwords do not match");
                return;
            }
            // TODO: persist via backend once connected
            if (saveListener != null) saveListener.onSaved();
            dismiss();
        });
    }
}
