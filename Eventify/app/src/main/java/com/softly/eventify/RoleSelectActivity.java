package com.softly.eventify;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.softly.eventify.admin.AdminSession;
import com.softly.eventify.organiser.OrganiserSession;
import com.softly.eventify.service.AuthRoleRepository;
import com.softly.eventify.service.FirestoreEventRepository;
import com.softly.eventify.student.SessionManager;

import java.util.ArrayList;
import java.util.List;


/**
 * App entry point — displays three role cards (Student, Organiser, Admin).
 * Tapping a card opens LoginActivity pre-configured for that role.
 *
 * This is the LAUNCHER activity declared in AndroidManifest.xml.
 * LoginActivity is no longer the launcher; it receives a role extra from here.
 */
public class RoleSelectActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user != null) {
            restoreSessionAndOpenPortal(user);
            return;
        }

        showRoleSelection();
    }

    private void showRoleSelection() {
        setContentView(R.layout.activity_role_select);

        // 1. Send Students to YOUR new activity
        findViewById(R.id.cardStudent).setOnClickListener(v -> {
            startActivity(new Intent(this, StudentLoginActivity.class));
        });

        // 2. Keep Organisers going to Qasim's activity
        findViewById(R.id.cardOrganiser).setOnClickListener(v ->
                openLogin(LoginActivity.ROLE_ORGANISER));

        // 3. Keep Admins going to Qasim's activity
        findViewById(R.id.cardAdmin).setOnClickListener(v ->
                openLogin(LoginActivity.ROLE_ADMIN));

    }

    private void openLogin(String role) {
        Intent intent = new Intent(this, LoginActivity.class);
        intent.putExtra(LoginActivity.EXTRA_ROLE, role);
        startActivity(intent);
    }

    private void restoreSessionAndOpenPortal(FirebaseUser user) {
        AuthRoleRepository.getInstance().resolveRole(user.getUid(), new AuthRoleRepository.RoleCallback() {
            @Override
            public void onSuccess(String role) {
                if (AuthRoleRepository.ROLE_STUDENT.equals(role)) {
                    restoreStudentSession(user);
                } else if (AuthRoleRepository.ROLE_ADMIN.equals(role)) {
                    restoreAdminSession(user);
                } else if (AuthRoleRepository.ROLE_ORGANISER.equals(role)) {
                    restoreOrganiserSession(user);
                } else {
                    FirebaseAuth.getInstance().signOut();
                    showRoleSelection();
                }
            }

            @Override
            public void onFailure(String message) {
                FirebaseAuth.getInstance().signOut();
                Toast.makeText(RoleSelectActivity.this,
                        "Please sign in again.", Toast.LENGTH_SHORT).show();
                showRoleSelection();
            }
        });
    }

    private void restoreStudentSession(FirebaseUser user) {
        if (!user.isEmailVerified()) {
            FirebaseAuth.getInstance().signOut();
            Toast.makeText(this,
                    "Please verify your email before logging in.", Toast.LENGTH_SHORT).show();
            showRoleSelection();
            return;
        }

        String email = user.getEmail() != null ? user.getEmail() : "";
        FirestoreEventRepository.getInstance().fetchStudentProfile(user.getUid(), email,
                new FirestoreEventRepository.OnStudentProfileLoadedCallback() {
                    @Override
                    public void onSuccess(String name, String fetchedEmail,
                                          List<String> interestNames, List<String> rsvpedEventIds,
                                          List<String> likedEventIds, List<String> attendedEventIds,
                                          List<String> reviewedEventIds) {
                        SessionManager.init(user.getUid(), name, fetchedEmail,
                                interestNames, rsvpedEventIds, likedEventIds,
                                attendedEventIds, reviewedEventIds);
                        openStudentPortal(new ArrayList<>(interestNames != null
                                ? interestNames : new ArrayList<>()));
                    }

                    @Override
                    public void onFailure(String message) {
                        SessionManager.init(user.getUid(), email, email,
                                null, null, null, null, null);
                        openStudentPortal(new ArrayList<>());
                    }
                });
    }

    private void openStudentPortal(ArrayList<String> interestNames) {
        String uid = SessionManager.getUid();
        boolean onboardingDone = getSharedPreferences("eventify_prefs", MODE_PRIVATE)
                .getBoolean("onboarding_done_" + uid, false);

        Intent intent;
        if ((interestNames == null || interestNames.isEmpty()) && !onboardingDone) {
            intent = new Intent(this, com.softly.eventify.student.InterestsActivity.class);
        } else {
            intent = new Intent(this, com.softly.eventify.student.MainActivity.class);
            intent.putStringArrayListExtra(
                    com.softly.eventify.student.MainActivity.EXTRA_INTERESTS, interestNames);
        }
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    private void restoreOrganiserSession(FirebaseUser user) {
        String email = user.getEmail() != null ? user.getEmail() : "";
        FirestoreEventRepository.getInstance()
                .fetchOrCreateOrganiserProfile(user.getUid(), email,
                        new FirestoreEventRepository.OnProfileLoadedCallback() {
                            @Override
                            public void onSuccess(String username, String department) {
                                OrganiserSession.getInstance()
                                        .set(user.getUid(), email, username, department);
                                openPortal(com.softly.eventify.organiser.MainActivity.class);
                            }

                            @Override
                            public void onFailure(String message) {
                                OrganiserSession.getInstance()
                                        .set(user.getUid(), email, fallbackName(email), "CCA");
                                openPortal(com.softly.eventify.organiser.MainActivity.class);
                            }
                        });
    }

    private void restoreAdminSession(FirebaseUser user) {
        String email = user.getEmail() != null ? user.getEmail() : "";
        FirestoreEventRepository.getInstance()
                .fetchOrCreateAdminProfile(user.getUid(), email,
                        new FirestoreEventRepository.OnProfileLoadedCallback() {
                            @Override
                            public void onSuccess(String name, String department) {
                                AdminSession.getInstance().set(user.getUid(), email, name, department);
                                openPortal(com.softly.eventify.admin.MainActivity.class);
                            }

                            @Override
                            public void onFailure(String message) {
                                AdminSession.getInstance()
                                        .set(user.getUid(), email, fallbackName(email), "CCA");
                                openPortal(com.softly.eventify.admin.MainActivity.class);
                            }
                        });
    }

    private void openPortal(Class<?> destination) {
        Intent intent = new Intent(this, destination);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    private String fallbackName(String email) {
        if (email == null || email.isEmpty()) return "User";
        int at = email.indexOf("@");
        return at > 0 ? email.substring(0, at) : email;
    }
}
