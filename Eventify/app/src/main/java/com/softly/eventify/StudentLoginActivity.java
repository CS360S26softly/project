package com.softly.eventify;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.google.firebase.auth.FirebaseAuth;

public class StudentLoginActivity extends AppCompatActivity {

    private TextInputEditText etEmail, etPassword;
    private TextInputLayout tilEmail, tilPassword;
    private FirebaseAuth mAuth;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_student_login);

        // 1. Initialize Firebase Auth
        mAuth = FirebaseAuth.getInstance();

        // 2. Map UI elements
        tilEmail = findViewById(R.id.tilEmail);
        tilPassword = findViewById(R.id.tilPassword);
        etEmail = findViewById(R.id.etEmail);
        etPassword = findViewById(R.id.etPassword);
        MaterialButton btnSignIn = findViewById(R.id.btnSignIn);
        android.widget.TextView tvGoToSignup = findViewById(R.id.tvGoToSignup);

        // 3. Back button
        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        // 4. Login Button Logic
        btnSignIn.setOnClickListener(v -> loginStudent());

        // 5. Navigation to Signup
        tvGoToSignup.setOnClickListener(v -> {
            startActivity(new Intent(StudentLoginActivity.this, StudentSignupActivity.class));
        });
    }

    private void loginStudent() {
        String email = etEmail.getText().toString().trim();
        String password = etPassword.getText().toString().trim();
        boolean valid = true;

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
        } else {
            tilPassword.setError(null);
        }

        if (!valid) return;

        mAuth.signInWithEmailAndPassword(email, password)
                .addOnCompleteListener(this, task -> {
                    if (task.isSuccessful()) {
                        tilPassword.setError(null);
                        Toast.makeText(this, "Welcome to Eventify!", Toast.LENGTH_SHORT).show();
                        startActivity(new Intent(this, com.softly.eventify.student.MainActivity.class));
                        finish();
                    } else {
                        String message = task.getException() != null
                                ? task.getException().getMessage()
                                : "Authentication failed. Please try again.";
                        tilPassword.setError(message);
                    }
                });
    }
}
