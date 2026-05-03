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

    // Delegate mode: set when a student switches into this organiser's portal
    private String  delegateStudentUid;
    private String  delegateStudentName;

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

    public void setDelegate(String studentUid, String studentName) {
        this.delegateStudentUid  = studentUid;
        this.delegateStudentName = studentName;
    }

    public void clear() {
        uid = null;
        email = null;
        username = null;
        department = null;
        delegateStudentUid  = null;
        delegateStudentName = null;
    }

    public void clearDelegate() {
        delegateStudentUid  = null;
        delegateStudentName = null;
    }

    public String  getUid()                { return uid; }
    public String  getEmail()              { return email; }
    public String  getUsername()           { return username; }
    public String  getDepartment()         { return department; }
    public String  getDelegateStudentUid() { return delegateStudentUid; }
    public String  getDelegateStudentName(){ return delegateStudentName; }
    public boolean isDelegateMode()        { return delegateStudentUid != null; }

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
