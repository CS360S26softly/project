package com.softly.eventify;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.softly.eventify.service.FirestoreEventRepository;
import com.softly.eventify.student.StudentSession;
import com.softly.eventify.student.InterestsActivity;

import java.util.ArrayList;
import java.util.List;

public class StudentLoginActivity extends AppCompatActivity {

    private TextInputEditText etEmail, etPassword;
    private FirebaseAuth mAuth;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_student_login);
        createNotificationChannel();
        askNotificationPermission();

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
                        FirebaseUser user = mAuth.getCurrentUser();
                        
                        // Enforce Email Verification Check
                        // TODO: Reintroduce this check when LUMS emails become available
                        // if (user != null && user.isEmailVerified()) {
                        if (user != null) {
                            String uid = user.getUid();
                            loadProfileThenNavigate(uid, email);
                        } else {
                            // Block entry and sign them back out
                            Toast.makeText(this,
                                    "Please verify your email before logging in. Check your inbox or spam folder.",
                                    Toast.LENGTH_LONG).show();
                            mAuth.signOut();
                        }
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
                                
                        // Route based on whether they have selected interests yet
                        if (interestNames == null || interestNames.isEmpty()) {
                            Intent intent = new Intent(StudentLoginActivity.this, InterestsActivity.class);
                            intent.putExtra(InterestsActivity.EXTRA_FULL_NAME, name);
                            intent.putExtra(InterestsActivity.EXTRA_EMAIL, fetchedEmail);
                            startActivity(intent);
                            finish();
                        } else {
                            // Returning verified user, go to Main
                            Toast.makeText(StudentLoginActivity.this,
                                    "Welcome back, " + name + "!", Toast.LENGTH_SHORT).show();
                            goToMain(new ArrayList<>(interestNames));
                        }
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
        // Subscribe to the global events topic
        com.google.firebase.messaging.FirebaseMessaging.getInstance().subscribeToTopic("all_events")
                .addOnSuccessListener(aVoid -> {
                    android.util.Log.d("FCM", "Successfully subscribed to all_events topic!");
                });

        Intent intent = new Intent(this, com.softly.eventify.student.MainActivity.class);
        intent.putStringArrayListExtra(
                com.softly.eventify.student.MainActivity.EXTRA_INTERESTS, interestNames);
        startActivity(intent);
        finish();
    }

    private void createNotificationChannel() {
        // Notification Channels are only needed for Android 8.0 (Oreo) and above
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
            CharSequence name = "Event Updates";
            String description = "Notifications for new events and campus updates";
            int importance = android.app.NotificationManager.IMPORTANCE_HIGH;

            // "eventify_alerts" MUST match the ID we used in MyFirebaseMessagingService
            android.app.NotificationChannel channel = new android.app.NotificationChannel("eventify_alerts", name, importance);
            channel.setDescription(description);

            android.app.NotificationManager notificationManager = getSystemService(android.app.NotificationManager.class);
            if (notificationManager != null) {
                notificationManager.createNotificationChannel(channel);
            }
        }
    }

    private void askNotificationPermission() {
        // Android 13+ requires explicit permission to show notifications
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            if (androidx.core.content.ContextCompat.checkSelfPermission(this, android.Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                androidx.core.app.ActivityCompat.requestPermissions(this, new String[]{android.Manifest.permission.POST_NOTIFICATIONS}, 101);
            }
        }
    }
}