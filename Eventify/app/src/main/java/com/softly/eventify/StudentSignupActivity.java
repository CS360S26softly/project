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
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.auth.FirebaseUser;
import com.softly.eventify.service.AuthRoleRepository;
import com.softly.eventify.student.SessionManager;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

/**
 * Student registration screen using Firebase Auth and Firestore.
 * Creates the user account, sends a verification email, saves the profile document,
 * then redirects the user back to login.
 */
public class StudentSignupActivity extends AppCompatActivity {

    private TextInputLayout   tilName, tilEmail, tilPassword, tilConfirmPassword;
    private TextInputEditText etName, etEmail, etPassword, etConfirmPassword;
    private MaterialButton    btnSignUp;

    // Firebase Instances
    private FirebaseAuth      mAuth;
    private FirebaseFirestore db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.student_activity_register);

        // Initialize Firebase
        mAuth = FirebaseAuth.getInstance();
        db    = FirebaseFirestore.getInstance();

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
                            // Send Verification Email
                            user.sendEmailVerification()
                                    .addOnCompleteListener(verifyTask -> {
                                        if (verifyTask.isSuccessful()) {
                                            Toast.makeText(StudentSignupActivity.this,
                                                    "Verification email sent to " + email,
                                                    Toast.LENGTH_LONG).show();
                                            saveUserToFirestore(user.getUid(), name, email);
                                        } else {
                                            Toast.makeText(StudentSignupActivity.this,
                                                    "Failed to send verification email.",
                                                    Toast.LENGTH_SHORT).show();
                                        }
                                    });
                        }
                    } else {
                        Log.e("AUTH_ERROR", task.getException().getMessage());
                        Toast.makeText(this, "Signup Failed: " + task.getException().getMessage(),
                                Toast.LENGTH_LONG).show();
                    }
                });
    }

    private void saveUserToFirestore(String userId, String name, String email) {
        Map<String, Object> user = new HashMap<>();
        user.put("name",  name);
        user.put("email", email);
        user.put("role",  "student");
        user.put("interests",      new ArrayList<>());
        user.put("Interests",      new ArrayList<>());   // legacy key
        user.put("rsvpedEventIds", new ArrayList<>());
        user.put("likedEventIds",  new ArrayList<>());

        db.collection("users").document(userId)
                .set(user)
                .addOnSuccessListener(aVoid -> {
                    AuthRoleRepository.getInstance()
                            .saveRole(userId, AuthRoleRepository.ROLE_STUDENT);
                    // Sign out immediately so they must login after verifying
                    mAuth.signOut();

                    // Redirect to Login
                    Intent intent = new Intent(this, StudentLoginActivity.class);
                    intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    startActivity(intent);
                    finish();
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this, "Firestore Error: " + e.getMessage(),
                                Toast.LENGTH_SHORT).show());
    }

    private String text(TextInputEditText et) {
        return et.getText() != null ? et.getText().toString().trim() : "";
    }
}
