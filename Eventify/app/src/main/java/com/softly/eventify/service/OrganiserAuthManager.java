package com.softly.eventify.service;

import com.google.firebase.auth.AuthCredential;
import com.google.firebase.auth.EmailAuthProvider;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

/**
 * Thin wrapper around FirebaseAuth for the organiser portal.
 * All callbacks are delivered on the main thread by Firebase.
 */
public class OrganiserAuthManager {

    public interface AuthCallback {
        void onSuccess();
        void onFailure(String message);
    }

    private static OrganiserAuthManager instance;
    private final FirebaseAuth auth;

    private OrganiserAuthManager() {
        auth = FirebaseAuth.getInstance();
    }

    public static OrganiserAuthManager getInstance() {
        if (instance == null) {
            instance = new OrganiserAuthManager();
        }
        return instance;
    }

    public FirebaseUser getCurrentUser() {
        return auth.getCurrentUser();
    }

    public boolean isSignedIn() {
        return auth.getCurrentUser() != null;
    }

    public void signIn(String email, String password, AuthCallback callback) {
        auth.signInWithEmailAndPassword(email, password)
                .addOnSuccessListener(result -> callback.onSuccess())
                .addOnFailureListener(e -> callback.onFailure(friendlyMessage(e.getMessage())));
    }

    public void signOut() {
        auth.signOut();
    }

    /**
     * Changes the password for the currently signed-in user.
     * Requires re-authentication with the current password first (Firebase security requirement).
     */
    public void changePassword(String currentPassword, String newPassword, AuthCallback callback) {
        FirebaseUser user = auth.getCurrentUser();
        if (user == null || user.getEmail() == null) {
            callback.onFailure("No user is currently signed in.");
            return;
        }
        AuthCredential credential = EmailAuthProvider.getCredential(user.getEmail(), currentPassword);
        user.reauthenticate(credential)
                .addOnSuccessListener(v ->
                        user.updatePassword(newPassword)
                                .addOnSuccessListener(v2 -> callback.onSuccess())
                                .addOnFailureListener(e -> callback.onFailure(friendlyMessage(e.getMessage())))
                )
                .addOnFailureListener(e -> callback.onFailure("Current password is incorrect."));
    }

    public void sendPasswordReset(String email, AuthCallback callback) {
        auth.sendPasswordResetEmail(email)
                .addOnSuccessListener(v -> callback.onSuccess())
                .addOnFailureListener(e -> callback.onFailure(friendlyMessage(e.getMessage())));
    }

    private String friendlyMessage(String raw) {
        if (raw == null) return "Authentication failed. Please try again.";
        if (raw.contains("user-not-found") || raw.contains("USER_NOT_FOUND")) {
            return "No account found with this email.";
        }
        if (raw.contains("INVALID_LOGIN_CREDENTIALS") || raw.contains("wrong-password")) {
            return "Invalid email or password.";
        }
        if (raw.contains("network")) {
            return "Network error. Check your connection.";
        }
        return "Authentication failed. Please try again.";
    }
}
