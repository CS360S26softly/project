package com.softly.eventify;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.FirebaseAuth;
import com.softly.eventify.service.FirestoreEventRepository;
import com.softly.eventify.student.StudentSession;

import java.util.ArrayList;
import java.util.List;

public class StudentLoginActivity extends AppCompatActivity {

    private TextInputEditText etEmail, etPassword;
    private FirebaseAuth mAuth;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_student_login);

        mAuth = FirebaseAuth.getInstance();

        etEmail    = findViewById(R.id.etEmail);
        etPassword = findViewById(R.id.etPassword);
        MaterialButton btnSignIn = findViewById(R.id.btnSignIn);
        android.widget.TextView tvGoToSignup = findViewById(R.id.tvGoToSignup);

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        btnSignIn.setOnClickListener(v -> loginStudent());

        tvGoToSignup.setOnClickListener(v ->
                startActivity(new Intent(StudentLoginActivity.this, StudentSignupActivity.class)));
    }

    private void loginStudent() {
        String email    = etEmail.getText().toString().trim();
        String password = etPassword.getText().toString().trim();

        if (TextUtils.isEmpty(email)) {
            etEmail.setError("Email is required");
            return;
        }
        if (TextUtils.isEmpty(password)) {
            etPassword.setError("Password is required");
            return;
        }

        mAuth.signInWithEmailAndPassword(email, password)
                .addOnCompleteListener(this, task -> {
                    if (task.isSuccessful()) {
                        String uid = mAuth.getCurrentUser().getUid();
                        loadProfileThenNavigate(uid, email);
                    } else {
                        Toast.makeText(this,
                                "Login Failed: " + task.getException().getMessage(),
                                Toast.LENGTH_LONG).show();
                    }
                });
    }

    private void loadProfileThenNavigate(String uid, String email) {
        FirestoreEventRepository.getInstance().fetchStudentProfile(uid, email,
                new FirestoreEventRepository.OnStudentProfileLoadedCallback() {
                    @Override
                    public void onSuccess(String name, String fetchedEmail,
                                         List<String> interestNames, List<String> rsvpedEventIds) {
                        StudentSession.getInstance().init(uid, name, fetchedEmail,
                                interestNames, rsvpedEventIds);
                        Toast.makeText(StudentLoginActivity.this,
                                "Welcome back, " + name + "!", Toast.LENGTH_SHORT).show();
                        goToMain(new ArrayList<>(interestNames));
                    }

                    @Override
                    public void onFailure(String message) {
                        // Profile load failed — still let the user in with a stub session
                        StudentSession.getInstance().init(uid, email, email, null, null);
                        goToMain(new ArrayList<>());
                    }
                });
    }

    private void goToMain(ArrayList<String> interestNames) {
        Intent intent = new Intent(this, com.softly.eventify.student.MainActivity.class);
        intent.putStringArrayListExtra(
                com.softly.eventify.student.MainActivity.EXTRA_INTERESTS, interestNames);
        startActivity(intent);
        finish();
    }
}