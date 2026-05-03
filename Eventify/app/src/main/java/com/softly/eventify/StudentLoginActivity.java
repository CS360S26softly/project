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
import com.google.firebase.auth.FirebaseUser;
import com.softly.eventify.service.AuthRoleRepository;
import com.softly.eventify.service.FirestoreEventRepository;
import com.softly.eventify.student.SessionManager;

import java.util.ArrayList;
import java.util.List;

/**
 * Student login screen backed by Firebase Auth.
 * On success, fetches the Firestore profile, initialises {@link com.softly.eventify.student.SessionManager},
 * and routes first-time users to {@link com.softly.eventify.student.InterestsActivity}.
 */
public class StudentLoginActivity extends AppCompatActivity {

    private TextInputEditText etEmail, etPassword;
    private TextInputLayout tilEmail, tilPassword;
    private FirebaseAuth mAuth;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_student_login);
        createNotificationChannel();
        askNotificationPermission();

        mAuth = FirebaseAuth.getInstance();

        tilEmail = findViewById(R.id.tilEmail);
        tilPassword = findViewById(R.id.tilPassword);
        etEmail = findViewById(R.id.etEmail);
        etPassword = findViewById(R.id.etPassword);
        MaterialButton btnSignIn = findViewById(R.id.btnSignIn);
        android.widget.TextView tvGoToSignup = findViewById(R.id.tvGoToSignup);

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        btnSignIn.setOnClickListener(v -> loginStudent());

        tvGoToSignup.setOnClickListener(v ->
                startActivity(new Intent(StudentLoginActivity.this, StudentSignupActivity.class)));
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

        if (!valid) {
            return;
        }

        mAuth.signInWithEmailAndPassword(email, password)
                .addOnCompleteListener(this, task -> {
                    if (task.isSuccessful()) {
                        FirebaseUser user = mAuth.getCurrentUser();
                        tilPassword.setError(null);

                        if (user != null && user.isEmailVerified()) {
                            String uid = user.getUid();
                            loadProfileThenNavigate(uid, email);
                        } else {
                            tilPassword.setError(
                                    "Please verify your email before logging in. Check your inbox or spam folder.");
                            mAuth.signOut();
                        }
                    } else {
                        String message = task.getException() != null
                                ? task.getException().getMessage()
                                : "Authentication failed. Please try again.";
                        tilPassword.setError("Login failed: " + message);
                    }
                });
    }

    private void loadProfileThenNavigate(String uid, String email) {
        FirestoreEventRepository.getInstance().fetchStudentProfile(uid, email,
                new FirestoreEventRepository.OnStudentProfileLoadedCallback() {
                    @Override
                    public void onSuccess(String name, String fetchedEmail,
                                          List<String> interestNames, List<String> rsvpedEventIds,
                                          List<String> likedEventIds, List<String> attendedEventIds,
                                          List<String> reviewedEventIds) {
                        SessionManager.init(uid, name, fetchedEmail,
                                interestNames, rsvpedEventIds, likedEventIds,
                                attendedEventIds, reviewedEventIds);
                        AuthRoleRepository.getInstance()
                                .saveRole(uid, AuthRoleRepository.ROLE_STUDENT);
                        Toast.makeText(StudentLoginActivity.this,
                                "Welcome back, " + name + "!", Toast.LENGTH_SHORT).show();
                        goToMain(new ArrayList<>(interestNames != null ? interestNames : new ArrayList<>()));
                    }

                    @Override
                    public void onFailure(String message) {
                        SessionManager.init(uid, email, email, null, null, null, null, null);
                        AuthRoleRepository.getInstance()
                                .saveRole(uid, AuthRoleRepository.ROLE_STUDENT);
                        goToMain(new ArrayList<>());
                    }
                });
    }

    private void goToMain(ArrayList<String> interestNames) {
        com.google.firebase.messaging.FirebaseMessaging.getInstance().subscribeToTopic("all_events")
                .addOnSuccessListener(aVoid -> android.util.Log.d("FCM",
                        "Successfully subscribed to all_events topic!"));

        String uid = com.softly.eventify.student.SessionManager.getUid();
        boolean onboardingDone = getSharedPreferences("eventify_prefs", MODE_PRIVATE)
                .getBoolean("onboarding_done_" + uid, false);

        if ((interestNames == null || interestNames.isEmpty()) && !onboardingDone) {
            // First login — send them to the interests screen
            Intent intent = new Intent(this, com.softly.eventify.student.InterestsActivity.class);
            startActivity(intent);
            finish();
            return;
        }

        Intent intent = new Intent(this, com.softly.eventify.student.MainActivity.class);
        intent.putStringArrayListExtra(
                com.softly.eventify.student.MainActivity.EXTRA_INTERESTS, interestNames);
        startActivity(intent);
        finish();
    }

    private void createNotificationChannel() {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
            CharSequence name = "Event Updates";
            String description = "Notifications for new events and campus updates";
            int importance = android.app.NotificationManager.IMPORTANCE_HIGH;

            android.app.NotificationChannel channel =
                    new android.app.NotificationChannel("eventify_alerts", name, importance);
            channel.setDescription(description);

            android.app.NotificationManager notificationManager =
                    getSystemService(android.app.NotificationManager.class);
            if (notificationManager != null) {
                notificationManager.createNotificationChannel(channel);
            }
        }
    }

    private void askNotificationPermission() {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            if (androidx.core.content.ContextCompat.checkSelfPermission(this,
                    android.Manifest.permission.POST_NOTIFICATIONS)
                    != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                androidx.core.app.ActivityCompat.requestPermissions(
                        this,
                        new String[]{android.Manifest.permission.POST_NOTIFICATIONS},
                        101
                );
            }
        }
    }
}
