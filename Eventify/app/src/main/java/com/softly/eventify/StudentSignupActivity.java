package com.softly.eventify;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.softly.eventify.student.InterestsActivity;
import com.softly.eventify.student.SessionManager;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

public class StudentSignupActivity extends AppCompatActivity {

    private TextInputEditText etName, etEmail, etPassword;
    private MaterialButton btnSignUp;
    private TextView tvGoToLogin;

    // Firebase Instances
    private FirebaseAuth mAuth;
    private FirebaseFirestore db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_student_signup);

        // Initialize Firebase
        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        etName = findViewById(R.id.etName);
        etEmail = findViewById(R.id.etEmail);
        etPassword = findViewById(R.id.etPassword);
        btnSignUp = findViewById(R.id.btnSignUp);
        tvGoToLogin = findViewById(R.id.tvGoToLogin);

        btnSignUp.setOnClickListener(v -> handleSignup());

        tvGoToLogin.setOnClickListener(v ->
                startActivity(new Intent(StudentSignupActivity.this, StudentLoginActivity.class)));
    }

    private void handleSignup() {
        String name = etName.getText().toString().trim();
        String email = etEmail.getText().toString().trim();
        String password = etPassword.getText().toString().trim();

        if (name.isEmpty() || email.isEmpty() || password.isEmpty()) {
            Toast.makeText(this, "Please fill all fields", Toast.LENGTH_SHORT).show();
            return;
        }

        if (!email.endsWith("@lums.edu.pk")) {
            Toast.makeText(this, "Please use a valid LUMS email", Toast.LENGTH_SHORT).show();
            return;
        }

        // 1. Create User in Firebase Auth
        mAuth.createUserWithEmailAndPassword(email, password)
                .addOnCompleteListener(this, task -> {
                    if (task.isSuccessful()) {
                        String userId = mAuth.getCurrentUser().getUid();
                        saveUserToFirestore(userId, name, email);
                    } else {
                        Log.e("AUTH_ERROR", task.getException().getMessage());
                        Toast.makeText(this, "Signup Failed: " + task.getException().getMessage(), Toast.LENGTH_LONG).show();
                    }
                });
    }

    private void saveUserToFirestore(String userId, String name, String email) {
        Map<String, Object> user = new HashMap<>();
        user.put("name",  name);    // lowercase key (canonical)
        user.put("Name",  name);    // capitalised key (for legacy compatibility)
        user.put("email", email);
        user.put("role",  "student");
        user.put("interests",      new ArrayList<>());
        user.put("Interests",      new ArrayList<>());   // legacy key
        user.put("rsvpedEventIds", new ArrayList<>());
        user.put("likedEventIds",  new ArrayList<>());

        db.collection("users").document(userId)
                .set(user)
                .addOnSuccessListener(aVoid -> {
                    // Seed the session so InterestsActivity can save interests with the uid
                    SessionManager.init(userId, name, email, null, null);

                    Intent intent = new Intent(this, InterestsActivity.class);
                    intent.putExtra(InterestsActivity.EXTRA_FULL_NAME, name);
                    intent.putExtra(InterestsActivity.EXTRA_EMAIL, email);
                    startActivity(intent);
                    finish();
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this, "Firestore Error: " + e.getMessage(),
                                Toast.LENGTH_SHORT).show());
    }
}