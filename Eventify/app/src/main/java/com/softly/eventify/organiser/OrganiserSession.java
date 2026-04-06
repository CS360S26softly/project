package com.softly.eventify.organiser;

/**
 * Singleton that holds the current organiser's profile for the duration of the session.
 * Populated after a successful Firebase Auth login + Firestore profile fetch.
 * Cleared on logout.
 */
public class OrganiserSession {

    private static OrganiserSession instance;

    private String uid;
    private String email;
    private String username;
    private String department;

    private OrganiserSession() {}

    public static OrganiserSession getInstance() {
        if (instance == null) {
            instance = new OrganiserSession();
        }
        return instance;
    }

    public void set(String uid, String email, String username, String department) {
        this.uid = uid;
        this.email = email;
        this.username = username;
        this.department = department;
    }

    public void clear() {
        uid = null;
        email = null;
        username = null;
        department = null;
    }

    public String getUid()        { return uid; }
    public String getEmail()      { return email; }
    public String getUsername()   { return username; }
    public String getDepartment() { return department; }

    public boolean isLoggedIn() { return uid != null; }

    /** Returns a human-readable department label. */
    public String getDepartmentLabel() {
        if (department == null) return "Unknown Department";
        switch (department) {
            case "CCA": return "CCA Student Societies";
            case "CES": return "CES Student Societies";
            case "CSO": return "CSO Student Societies";
            default:    return department;
        }
    }
}
