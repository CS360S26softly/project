package com.softly.eventify;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.UserProfileChangeRequest;

/**
 * Student registration screen using Firebase Auth.
 * Creates the user account, sets display name, sends a verification email,
 * and redirects the user back to login. Firestore profile is created only
 * after successful email verification on first login.
 */
public class StudentSignupActivity extends AppCompatActivity {

    private TextInputLayout   tilName, tilEmail, tilPassword, tilConfirmPassword;
    private TextInputEditText etName, etEmail, etPassword, etConfirmPassword;
    private MaterialButton    btnSignUp;

    private FirebaseAuth      mAuth;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.student_activity_register);

        mAuth = FirebaseAuth.getInstance();

        tilName            = findViewById(R.id.tilFullName);
        tilEmail           = findViewById(R.id.tilEmail);
        tilPassword        = findViewById(R.id.tilPassword);
        tilConfirmPassword = findViewById(R.id.tilConfirmPassword);
        etName             = findViewById(R.id.etFullName);
        etEmail            = findViewById(R.id.etEmail);
        etPassword         = findViewById(R.id.etPassword);
        etConfirmPassword  = findViewById(R.id.etConfirmPassword);
        btnSignUp          = findViewById(R.id.btnSignUp);

        btnSignUp.setOnClickListener(v -> handleSignup());

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        findViewById(R.id.tvSignIn).setOnClickListener(v ->
                startActivity(new Intent(StudentSignupActivity.this, StudentLoginActivity.class)));
    }


    private void handleSignup() {
        String name            = text(etName);
        String email           = text(etEmail);
        String password        = text(etPassword);
        String confirmPassword = text(etConfirmPassword);
        boolean valid          = true;

        if (name.isEmpty()) {
            tilName.setError("Full name is required");
            valid = false;
        } else {
            tilName.setError(null);
        }

        if (email.isEmpty()) {
            tilEmail.setError("Email is required");
            valid = false;
        } else if (!email.endsWith("@lums.edu.pk")) {
            tilEmail.setError("Please use a valid LUMS email");
            valid = false;
        } else {
            tilEmail.setError(null);
        }

        if (password.isEmpty()) {
            tilPassword.setError("Password is required");
            valid = false;
        } else if (password.length() < 6) {
            tilPassword.setError("Password must be at least 6 characters");
            valid = false;
        } else {
            tilPassword.setError(null);
        }

        if (confirmPassword.isEmpty()) {
            tilConfirmPassword.setError("Please confirm your password");
            valid = false;
        } else if (!password.equals(confirmPassword)) {
            tilConfirmPassword.setError("Passwords do not match");
            valid = false;
        } else {
            tilConfirmPassword.setError(null);
        }

        if (!valid) return;

        // Create User in Firebase Auth
        mAuth.createUserWithEmailAndPassword(email, password)
                .addOnCompleteListener(this, task -> {
                    if (task.isSuccessful()) {
                        FirebaseUser user = mAuth.getCurrentUser();
                        if (user != null) {
                            UserProfileChangeRequest profile =
                                    new UserProfileChangeRequest.Builder()
                                            .setDisplayName(name)
                                            .build();
                            user.updateProfile(profile)
                                    .addOnCompleteListener(updateTask ->
                                            user.sendEmailVerification()
                                                    .addOnCompleteListener(verifyTask -> {
                                                        if (verifyTask.isSuccessful()) {
                                                            Toast.makeText(StudentSignupActivity.this,
                                                                    "Verification email sent to " + email,
                                                                    Toast.LENGTH_LONG).show();
                                                            mAuth.signOut();
                                                            goToLogin();
                                                        } else {
                                                            Toast.makeText(StudentSignupActivity.this,
                                                                    "Failed to send verification email. Please try again.",
                                                                    Toast.LENGTH_SHORT).show();
                                                        }
                                                    }));
                        }
                    } else {
                        Log.e("AUTH_ERROR", task.getException().getMessage());
                        Toast.makeText(this, "Signup Failed: " + task.getException().getMessage(),
                                Toast.LENGTH_LONG).show();
                    }
                });
    }

    private void goToLogin() {
        Intent intent = new Intent(this, StudentLoginActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    private String text(TextInputEditText et) {
        return et.getText() != null ? et.getText().toString().trim() : "";
    }
}
