package com.softly.eventify.student;

import android.content.Intent;
import android.os.Bundle;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.TextUtils;
import android.text.method.LinkMovementMethod;
import android.text.style.ClickableSpan;
import android.text.style.ForegroundColorSpan;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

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

    private TextInputLayout   tilFullName, tilEmail, tilPassword;
    private TextInputEditText etFullName, etEmail, etPassword;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.student_activity_register);

        tilFullName = findViewById(R.id.tilFullName);
        tilEmail    = findViewById(R.id.tilEmail);
        tilPassword = findViewById(R.id.tilPassword);
        etFullName  = findViewById(R.id.etFullName);
        etEmail     = findViewById(R.id.etEmail);
        etPassword  = findViewById(R.id.etPassword);

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        findViewById(R.id.btnSignUp).setOnClickListener(v -> attemptRegister());

        setupSignInLink();
    }

    /** Makes "Sign in" inside the footer prompt clickable and tinted. */
    private void setupSignInLink() {
        android.widget.TextView tvSignIn = findViewById(R.id.tvSignIn);
        String full = getString(R.string.register_sign_in_prompt);
        String link = getString(R.string.register_sign_in_link);

        SpannableString span = new SpannableString(full);
        int start = full.indexOf(link);
        int end   = start + link.length();

        span.setSpan(new ForegroundColorSpan(
                ContextCompat.getColor(this, R.color.secondary_color)),
                start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);

        span.setSpan(new ClickableSpan() {
            @Override
            public void onClick(@NonNull View widget) {
                finish(); // return to LoginActivity
            }
        }, start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);

        tvSignIn.setText(span);
        tvSignIn.setMovementMethod(LinkMovementMethod.getInstance());
        tvSignIn.setHighlightColor(android.graphics.Color.TRANSPARENT);
    }

    private void attemptRegister() {
        String  name     = text(etFullName);
        String  email    = text(etEmail);
        String  password = text(etPassword);
        boolean valid    = true;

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
