package com.softly.eventify.service;

import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;
import java.util.Map;

/**
 * Resolves the signed-in Firebase user's app role.
 *
 * Firestore security rules must protect user_roles/{uid}; client storage is never
 * a security boundary.
 */
public class AuthRoleRepository {

    public interface RoleCallback {
        void onSuccess(String role);
        void onFailure(String message);
    }

    public static final String ROLE_STUDENT = "student";
    public static final String ROLE_ORGANISER = "organiser";
    public static final String ROLE_ADMIN = "admin";

    private static final String COL_USER_ROLES = "user_roles";
    private static AuthRoleRepository instance;

    private final FirebaseFirestore db;

    private AuthRoleRepository() {
        db = FirebaseFirestore.getInstance();
    }

    public static AuthRoleRepository getInstance() {
        if (instance == null) {
            instance = new AuthRoleRepository();
        }
        return instance;
    }

    public void saveRole(String uid, String role) {
        if (uid == null || role == null) return;

        Map<String, Object> data = new HashMap<>();
        data.put("uid", uid);
        data.put("role", role);
        db.collection(COL_USER_ROLES).document(uid).set(data);
    }

    public void resolveRole(String uid, RoleCallback callback) {
        if (uid == null || uid.isEmpty()) {
            callback.onFailure("No signed-in user.");
            return;
        }

        db.collection(COL_USER_ROLES).document(uid)
                .get()
                .addOnSuccessListener(snapshot -> {
                    if (snapshot.exists()) {
                        String role = snapshot.getString("role");
                        if (isKnownRole(role)) {
                            callback.onSuccess(role);
                            return;
                        }
                    }
                    resolveLegacyRole(uid, callback);
                })
                .addOnFailureListener(e -> resolveLegacyRole(uid, callback));
    }

    private void resolveLegacyRole(String uid, RoleCallback callback) {
        db.collection("users").document(uid)
                .get()
                .addOnSuccessListener(studentSnapshot -> {
                    if (studentSnapshot.exists()) {
                        saveRole(uid, ROLE_STUDENT);
                        callback.onSuccess(ROLE_STUDENT);
                    } else {
                        resolveLegacyOrganiserRole(uid, callback);
                    }
                })
                .addOnFailureListener(e -> resolveLegacyOrganiserRole(uid, callback));
    }

    private void resolveLegacyOrganiserRole(String uid, RoleCallback callback) {
        db.collection("organisers").document(uid)
                .get()
                .addOnSuccessListener(organiserSnapshot -> {
                    if (organiserSnapshot.exists()) {
                        saveRole(uid, ROLE_ORGANISER);
                        callback.onSuccess(ROLE_ORGANISER);
                    } else {
                        resolveLegacyAdminRole(uid, callback);
                    }
                })
                .addOnFailureListener(e -> resolveLegacyAdminRole(uid, callback));
    }

    private void resolveLegacyAdminRole(String uid, RoleCallback callback) {
        db.collection("admins").document(uid)
                .get()
                .addOnSuccessListener(adminSnapshot -> {
                    if (adminSnapshot.exists()) {
                        saveRole(uid, ROLE_ADMIN);
                        callback.onSuccess(ROLE_ADMIN);
                    } else {
                        callback.onFailure("No role profile found for this account.");
                    }
                })
                .addOnFailureListener(e -> callback.onFailure(e.getMessage()));
    }

    private boolean isKnownRole(String role) {
        return ROLE_STUDENT.equals(role)
                || ROLE_ORGANISER.equals(role)
                || ROLE_ADMIN.equals(role);
    }
}
