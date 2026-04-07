package com.softly.eventify.student;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.softly.eventify.R;

/**
 * Student registration screen — collects Full Name, Email, and Password.
 * On successful sign-up the user is forwarded to InterestsActivity to
 * personalise their event feed before entering the student portal.
 */
public class RegisterActivity extends AppCompatActivity {

    public static final String EXTRA_FULL_NAME = "full_name";
    public static final String EXTRA_EMAIL     = "email";

    private TextInputLayout   tilFullName, tilEmail, tilPassword, tilConfirmPassword;
    private TextInputEditText etFullName, etEmail, etPassword, etConfirmPassword;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.student_activity_register);

        tilFullName        = findViewById(R.id.tilFullName);
        tilEmail           = findViewById(R.id.tilEmail);
        tilPassword        = findViewById(R.id.tilPassword);
        tilConfirmPassword = findViewById(R.id.tilConfirmPassword);
        etFullName         = findViewById(R.id.etFullName);
        etEmail            = findViewById(R.id.etEmail);
        etPassword         = findViewById(R.id.etPassword);
        etConfirmPassword  = findViewById(R.id.etConfirmPassword);

        findViewById(R.id.btnBack).setOnClickListener(v -> {
            // Navigate back to student login, clearing any stale back-stack entries
            Intent back = new Intent(this, com.softly.eventify.StudentLoginActivity.class);
            back.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            startActivity(back);
            finish();
        });
        findViewById(R.id.btnSignUp).setOnClickListener(v -> attemptRegister());
        findViewById(R.id.tvSignIn).setOnClickListener(v -> finish());
    }

    private void attemptRegister() {
        String  name            = text(etFullName);
        String  email           = text(etEmail);
        String  password        = text(etPassword);
        String  confirmPassword = text(etConfirmPassword);
        boolean valid           = true;

        if (TextUtils.isEmpty(name)) {
            tilFullName.setError("Full name is required");
            valid = false;
        } else {
            tilFullName.setError(null);
        }

        if (TextUtils.isEmpty(email)) {
            tilEmail.setError("Email is required");
            valid = false;
        } else if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            tilEmail.setError("Enter a valid email address");
            valid = false;
        } else {
            tilEmail.setError(null);
        }

        if (TextUtils.isEmpty(password)) {
            tilPassword.setError("Password is required");
            valid = false;
        } else if (password.length() < 6) {
            tilPassword.setError("Password must be at least 6 characters");
            valid = false;
        } else {
            tilPassword.setError(null);
        }

        if (TextUtils.isEmpty(confirmPassword)) {
            tilConfirmPassword.setError("Please confirm your password");
            valid = false;
        } else if (!password.equals(confirmPassword)) {
            tilConfirmPassword.setError("Passwords do not match");
            valid = false;
        } else {
            tilConfirmPassword.setError(null);
        }

        if (!valid) return;

        // TODO: Replace with real sign-up API call once backend is connected.
        // On success, forward to InterestsActivity with the new student's data.
        Intent intent = new Intent(this, InterestsActivity.class);
        intent.putExtra(EXTRA_FULL_NAME, name);
        intent.putExtra(EXTRA_EMAIL, email);
        startActivity(intent);
        finish();
    }

    private String text(TextInputEditText et) {
        return et.getText() != null ? et.getText().toString().trim() : "";
    }
}
