package com.softly.eventify;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.FirebaseAuth;

public class StudentLoginActivity extends AppCompatActivity {

    private TextInputEditText etEmail, etPassword;
    private FirebaseAuth mAuth;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_student_login);

        // 1. Initialize Firebase Auth
        mAuth = FirebaseAuth.getInstance();

        // 2. Map UI elements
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

        // Basic validation
        if (TextUtils.isEmpty(email)) {
            etEmail.setError("Email is required");
            return;
        }
        if (TextUtils.isEmpty(password)) {
            etPassword.setError("Password is required");
            return;
        }

        // The Firebase "Magic"
        mAuth.signInWithEmailAndPassword(email, password)
                .addOnCompleteListener(this, task -> {
                    if (task.isSuccessful()) {
                        Toast.makeText(this, "Welcome to Eventify!", Toast.LENGTH_SHORT).show();
                        startActivity(new Intent(this, com.softly.eventify.student.MainActivity.class));
                        finish();
                    } else {
                        // Fail! Usually bad password or no internet
                        Toast.makeText(this, "Login Failed: " + task.getException().getMessage(),
                                Toast.LENGTH_LONG).show();
                    }
                });
    }
}