package com.softly.eventify;

import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.TextView;
import android.widget.Toast;
import android.app.Dialog;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.google.firebase.FirebaseTooManyRequestsException;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException;
import com.google.firebase.auth.FirebaseAuthInvalidUserException;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.softly.eventify.service.AuthRoleRepository;
import com.softly.eventify.service.FirestoreEventRepository;
import com.softly.eventify.student.SessionManager;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Student login screen backed by Firebase Auth.
 * On success, fetches the Firestore profile, initialises {@link com.softly.eventify.student.SessionManager},
 * and routes first-time users to {@link com.softly.eventify.student.InterestsActivity}.
 */
public class StudentLoginActivity extends AppCompatActivity {

    private static final String LUMS_EMAIL_DOMAIN = "@lums.edu.pk";

    private TextInputEditText etEmail, etPassword;
    private TextInputLayout tilEmail, tilPassword;
    private FirebaseAuth mAuth;
    private FirebaseFirestore db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_student_login);
        createNotificationChannel();
        askNotificationPermission();

        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        tilEmail = findViewById(R.id.tilEmail);
        tilPassword = findViewById(R.id.tilPassword);
        etEmail = findViewById(R.id.etEmail);
        etPassword = findViewById(R.id.etPassword);
        MaterialButton btnSignIn = findViewById(R.id.btnSignIn);
        android.widget.TextView tvGoToSignup = findViewById(R.id.tvGoToSignup);
        TextView tvForgotPassword = findViewById(R.id.tvForgotPassword);

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        btnSignIn.setOnClickListener(v -> loginStudent());

        tvGoToSignup.setOnClickListener(v ->
                startActivity(new Intent(StudentLoginActivity.this, StudentSignupActivity.class)));

        tvForgotPassword.setOnClickListener(v -> handleForgotPassword());
    }

    private void handleForgotPassword() {
        String email = etEmail.getText() != null ? etEmail.getText().toString().trim() : "";
        if (TextUtils.isEmpty(email)) {
            tilEmail.setError("Please enter your registered email address to reset your password");
            return;
        } else if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            tilEmail.setError("Enter a valid email address");
            return;
        }

        tilEmail.setError(null);
        mAuth.sendPasswordResetEmail(email)
                .addOnSuccessListener(v -> Toast.makeText(StudentLoginActivity.this, "If an account exists, a password reset email was sent.", Toast.LENGTH_LONG).show())
                .addOnFailureListener(e -> tilEmail.setError("Failed to send reset email: " + e.getMessage()));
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
        } else if (!isValidLumsEmail(email)) {
            tilEmail.setError("Please use a valid LUMS email");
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

                        if (user == null) {
                            tilPassword.setError("Authentication failed. Please try again.");
                            return;
                        }

                        user.reload().addOnCompleteListener(reloadTask -> {
                            FirebaseUser refreshedUser = mAuth.getCurrentUser();
                            if (!reloadTask.isSuccessful() || refreshedUser == null) {
                                tilPassword.setError("Could not refresh account status. Please try again.");
                                mAuth.signOut();
                                return;
                            }

                            if (!refreshedUser.isEmailVerified()) {
                                tilPassword.setError(
                                        "Please verify your email before logging in.");
                                showResendVerificationDialog(refreshedUser);
                                mAuth.signOut();
                                return;
                            }

                            String uid = refreshedUser.getUid();
                            ensureStudentProfile(refreshedUser, uid, email);
                        });
                    } else {
                        Exception ex = task.getException();
                        if (ex instanceof FirebaseTooManyRequestsException) {
                            tilPassword.setError("Too many attempts from this device/network. Wait 15-30 minutes and try again, or switch network.");
                        } else if (ex instanceof FirebaseAuthInvalidUserException) {
                            tilEmail.setError("User not found. Sign up to create an account.");
                        } else if (ex instanceof FirebaseAuthInvalidCredentialsException) {
                            tilPassword.setError("Invalid email or password.");
                        } else {
                            String message = ex != null
                                    ? ex.getMessage()
                                    : "Authentication failed. Please try again.";
                            tilPassword.setError("Login failed: " + message);
                        }
                    }
                });
    }

    private boolean isValidLumsEmail(String email) {
        return !TextUtils.isEmpty(email)
                && !email.contains(" ")
                && email.endsWith(LUMS_EMAIL_DOMAIN)
                && email.indexOf('@') > 0;
    }

    private void showResendVerificationDialog(FirebaseUser user) {
        View dialogView = LayoutInflater.from(this)
                .inflate(R.layout.student_dialog_resend_verification, null);

        TextView message = dialogView.findViewById(R.id.tvVerificationMessage);
        message.setText("Your email address has not been verified yet. Would you like us to send a new verification link?");

        Dialog dialog = new Dialog(this);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        }
        dialog.setContentView(dialogView);

        if (dialog.getWindow() != null) {
            int width = (int) (getResources().getDisplayMetrics().widthPixels * 0.9f);
            dialog.getWindow().setLayout(width, ViewGroup.LayoutParams.WRAP_CONTENT);
        }

        dialogView.findViewById(R.id.btnVerificationCancel).setOnClickListener(v -> dialog.dismiss());
        dialogView.findViewById(R.id.btnResendEmail).setOnClickListener(v -> {
            user.sendEmailVerification()
                    .addOnSuccessListener(v2 -> {
                        Toast.makeText(this,
                                "Verification email sent. Check inbox/spam.",
                                Toast.LENGTH_LONG).show();
                        dialog.dismiss();
                    })
                    .addOnFailureListener(e -> Toast.makeText(this,
                            "Failed to send verification email: " + e.getMessage(),
                            Toast.LENGTH_LONG).show());
        });

        dialog.show();
    }

    private void ensureStudentProfile(FirebaseUser user, String uid, String email) {
        String displayName = user.getDisplayName();
        String fallbackName = (displayName != null && !displayName.trim().isEmpty())
                ? displayName.trim()
                : email.split("@")[0];

        Map<String, Object> student = new HashMap<>();
        student.put("name", fallbackName);
        student.put("email", email);
        student.put("role", "student");

        db.collection("users").document(uid)
                .set(student, com.google.firebase.firestore.SetOptions.merge())
                .addOnSuccessListener(v -> {
                    AuthRoleRepository.getInstance()
                            .saveRole(uid, AuthRoleRepository.ROLE_STUDENT);
                    loadProfileThenNavigate(uid, email);
                })
                .addOnFailureListener(e -> tilPassword.setError("Profile setup failed: " + e.getMessage()));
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
