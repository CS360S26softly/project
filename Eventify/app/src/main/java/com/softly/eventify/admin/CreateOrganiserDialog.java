package com.softly.eventify.admin;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.google.firebase.FirebaseApp;
import com.google.firebase.auth.FirebaseAuth;
import com.softly.eventify.R;
import com.softly.eventify.service.AuthRoleRepository;
import com.softly.eventify.service.FirestoreEventRepository;

/** Bottom-sheet dialog allowing an admin to provision a new organiser Firebase Auth account. */
public class CreateOrganiserDialog extends BottomSheetDialogFragment {

    private TextInputLayout   tilEmail, tilUsername, tilPassword, tilConfirmPassword;
    private TextInputEditText etEmail, etUsername, etPassword, etConfirmPassword;
    private MaterialButton    btnCreate, btnCancel;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.admin_dialog_create_organiser, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        tilEmail           = view.findViewById(R.id.tilEmail);
        tilUsername        = view.findViewById(R.id.tilUsername);
        tilPassword        = view.findViewById(R.id.tilPassword);
        tilConfirmPassword = view.findViewById(R.id.tilConfirmPassword);
        etEmail            = view.findViewById(R.id.etEmail);
        etUsername         = view.findViewById(R.id.etUsername);
        etPassword         = view.findViewById(R.id.etPassword);
        etConfirmPassword  = view.findViewById(R.id.etConfirmPassword);
        btnCreate          = view.findViewById(R.id.btnCreate);
        btnCancel          = view.findViewById(R.id.btnCancel);

        btnCancel.setOnClickListener(v -> dismiss());
        btnCreate.setOnClickListener(v -> attemptCreate());
    }

    private void attemptCreate() {
        clearErrors();

        String email      = text(etEmail);
        String username   = text(etUsername);
        String department = AdminSession.getInstance().getDepartment();
        String password   = text(etPassword);
        String confirm    = text(etConfirmPassword);

        boolean valid = true;

        if (email.isEmpty()) {
            tilEmail.setError("Required");
            valid = false;
        } else if (!email.endsWith("@lums.edu.pk")) {
            tilEmail.setError("Must end with @lums.edu.pk");
            valid = false;
        }
        if (username.isEmpty()) {
            tilUsername.setError("Required");
            valid = false;
        }
        if (password.isEmpty()) {
            tilPassword.setError("Required");
            valid = false;
        } else if (password.length() < 6) {
            tilPassword.setError("At least 6 characters");
            valid = false;
        }
        if (!password.equals(confirm)) {
            tilConfirmPassword.setError("Passwords do not match");
            valid = false;
        }

        if (!valid) return;

        btnCreate.setEnabled(false);
        btnCreate.setText("Creating…");

        // Use a secondary FirebaseApp so the admin stays signed in
        FirebaseApp secondaryApp;
        try {
            secondaryApp = FirebaseApp.getInstance("organiserProvisioning");
        } catch (IllegalStateException ignored) {
            secondaryApp = FirebaseApp.initializeApp(
                    requireContext(), FirebaseApp.getInstance().getOptions(), "organiserProvisioning");
        }

        FirebaseAuth secondaryAuth = FirebaseAuth.getInstance(secondaryApp);
        final String finalEmail    = email;
        final String finalUsername = username;
        final String finalDept     = department;
        final String finalPassword = password;

        secondaryAuth.createUserWithEmailAndPassword(finalEmail, finalPassword)
                .addOnSuccessListener(result -> {
                    String uid = result.getUser().getUid();
                    secondaryAuth.signOut();

                    // Save organiser profile to Firestore
                    FirestoreEventRepository.getInstance().createOrganiserProfile(
                            uid, finalEmail, finalUsername, finalDept,
                            new FirestoreEventRepository.OnOperationCallback() {
                                @Override public void onSuccess() {
                                    // Save role
                                    AuthRoleRepository.getInstance()
                                            .saveRole(uid, AuthRoleRepository.ROLE_ORGANISER);
                                    if (getContext() == null) return;
                                    showSuccessDialog(finalEmail, finalPassword,
                                            finalUsername, finalDept);
                                }
                                @Override public void onFailure(String message) {
                                    resetButton();
                                    Toast.makeText(requireContext(),
                                            "Profile save failed: " + message,
                                            Toast.LENGTH_LONG).show();
                                }
                            });
                })
                .addOnFailureListener(e -> {
                    resetButton();
                    String msg = e.getMessage() != null ? e.getMessage() : "Account creation failed";
                    if (msg.contains("email address is already in use")) {
                        tilEmail.setError("This email already has an account");
                    } else {
                        Toast.makeText(requireContext(), msg, Toast.LENGTH_LONG).show();
                    }
                });
    }

    private void showSuccessDialog(String email, String password,
                                   String username, String department) {
        View view = LayoutInflater.from(requireContext())
                .inflate(R.layout.admin_dialog_account_created, null);

        String credentials = "Email: " + email + "\n"
                + "Password: " + password + "\n"
                + "Organisation: " + username + "\n"
                + "Department: " + department;

        ((TextView) view.findViewById(R.id.tvCredentials)).setText(credentials);

        AlertDialog dialog = new AlertDialog.Builder(requireContext())
                .setView(view)
                .setCancelable(false)
                .create();
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        }

        view.findViewById(R.id.btnDone).setOnClickListener(v -> {
            dialog.dismiss();
            dismiss();
        });
        view.findViewById(R.id.btnCopy).setOnClickListener(v -> {
            ClipboardManager clipboard = (ClipboardManager)
                    requireContext().getSystemService(Context.CLIPBOARD_SERVICE);
            clipboard.setPrimaryClip(ClipData.newPlainText("Organiser Credentials", credentials));
            Toast.makeText(requireContext(), "Credentials copied!", Toast.LENGTH_SHORT).show();
        });
        dialog.show();
    }

    private void sendCredentialsEmail(String email, String password,
                                      String username, String department) {
        String subject = "Your Eventify Organiser Account";
        String body    = "Hi " + username + ",\n\n"
                + "Your Eventify organiser account has been created.\n\n"
                + "Email: " + email + "\n"
                + "Password: " + password + "\n"
                + "Organisation: " + username + "\n"
                + "Department: " + department + "\n\n"
                + "Please log in and change your password after your first login.\n\n"
                + "Regards,\nEventify Admin";

        Intent intent = new Intent(Intent.ACTION_SENDTO);
        intent.setData(Uri.parse("mailto:"));
        intent.putExtra(Intent.EXTRA_EMAIL,   new String[]{ email });
        intent.putExtra(Intent.EXTRA_SUBJECT, subject);
        intent.putExtra(Intent.EXTRA_TEXT,    body);
        if (intent.resolveActivity(requireContext().getPackageManager()) != null) {
            startActivity(intent);
        } else {
            Toast.makeText(requireContext(),
                    "No email app found. Share credentials manually.", Toast.LENGTH_LONG).show();
        }
    }

    private void clearErrors() {
        tilEmail.setError(null);
        tilUsername.setError(null);
        tilPassword.setError(null);
        tilConfirmPassword.setError(null);
    }

    private void resetButton() {
        if (btnCreate == null) return;
        btnCreate.setEnabled(true);
        btnCreate.setText("Create Account");
    }

    private String text(TextInputEditText et) {
        return et.getText() != null ? et.getText().toString().trim() : "";
    }
}
