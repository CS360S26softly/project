package com.softly.eventify.admin;

/**
 * Singleton holding the current admin's profile for the duration of the session.
 * Populated after Firebase Auth login + Firestore profile fetch. Cleared on logout.
 */
public class AdminSession {

    private static AdminSession instance;

    private String uid;
    private String email;
    private String name;
    private String department;
    private String profileImageUrl;

    private AdminSession() {}

    public static AdminSession getInstance() {
        if (instance == null) instance = new AdminSession();
        return instance;
    }

    public void set(String uid, String email, String name, String department) {
        this.uid        = uid;
        this.email      = email;
        this.name       = name;
        this.department = department;
    }

    public void clear() {
        uid             = null;
        email           = null;
        name            = null;
        department      = null;
        profileImageUrl = null;
    }

    public String  getUid()             { return uid; }
    public String  getEmail()           { return email; }
    public String  getName()            { return name; }
    public String  getDepartment()      { return department; }
    public String  getProfileImageUrl() { return profileImageUrl; }
    public void    setProfileImageUrl(String url) { this.profileImageUrl = url; }
    public boolean isLoggedIn()         { return uid != null; }

    public String getInitial() {
        if (name == null || name.isEmpty()) return "A";
        return String.valueOf(Character.toUpperCase(name.charAt(0)));
    }
}
