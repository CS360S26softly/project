package com.softly.eventify.student;

import com.softly.eventify.model.enums.Category;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Singleton that holds the current student's profile for the duration of the session.
 * Populated after a successful Firebase Auth login + Firestore profile fetch,
 * or from the local registration flow (uid will be null in that case).
 */
public class StudentSession {

    private static StudentSession instance;

    private String uid;
    private String name;
    private String email;
    private String profileImageUrl;
    private List<Category> interests   = new ArrayList<>();
    private Set<String>    rsvpedEventIds = new HashSet<>();

    private StudentSession() {}

    public static StudentSession getInstance() {
        if (instance == null) instance = new StudentSession();
        return instance;
    }

    // ── Init / clear ──────────────────────────────────────────────────────────

    /**
     * Populate session from Firestore data after login.
     *
     * @param uid           Firebase Auth UID
     * @param name          display name from users/{uid}
     * @param email         email from users/{uid}
     * @param interestNames list of Category enum names (may be null)
     * @param rsvpIds       list of Firestore event IDs (may be null)
     */
    public void init(String uid, String name, String email,
                     List<String> interestNames, List<String> rsvpIds) {
        this.uid   = uid;
        this.name  = name;
        this.email = email;

        interests = new ArrayList<>();
        if (interestNames != null) {
            for (String n : interestNames) {
                try { interests.add(Category.valueOf(n)); }
                catch (IllegalArgumentException ignored) {}
            }
        }

        rsvpedEventIds = rsvpIds != null ? new HashSet<>(rsvpIds) : new HashSet<>();
    }

    /**
     * Populate session from the local registration flow (no Firebase uid yet).
     */
    public void initLocal(String name, String email, List<Category> selectedInterests) {
        this.uid   = null;
        this.name  = name;
        this.email = email;
        this.interests = selectedInterests != null ? new ArrayList<>(selectedInterests) : new ArrayList<>();
        this.rsvpedEventIds = new HashSet<>();
    }

    public void clear() {
        uid = null;
        name  = null;
        email = null;
        profileImageUrl = null;
        interests      = new ArrayList<>();
        rsvpedEventIds = new HashSet<>();
    }

    // ── Getters ───────────────────────────────────────────────────────────────

    public String getUid()            { return uid; }
    public String getName()           { return name  != null ? name  : ""; }
    public String getEmail()          { return email != null ? email : ""; }
    public String getProfileImageUrl(){ return profileImageUrl; }
    public void   setProfileImageUrl(String url) { this.profileImageUrl = url; }

    public String getInitial() {
        String n = getName();
        return n.isEmpty() ? "?" : String.valueOf(n.charAt(0)).toUpperCase();
    }

    public List<Category> getInterests() { return new ArrayList<>(interests); }

    public boolean isInitialized() { return uid != null; }

    // ── Profile setters (local update — also call Firestore separately) ──────

    public void setName(String newName) { this.name = newName; }

    public void setInterests(List<Category> updated) {
        interests = new ArrayList<>(updated);
    }

    // ── RSVP (Firestore event IDs) ────────────────────────────────────────────

    public boolean isRsvped(String eventId) { return rsvpedEventIds.contains(eventId); }
    public void addRsvp(String eventId)     { rsvpedEventIds.add(eventId); }
    public void removeRsvp(String eventId)  { rsvpedEventIds.remove(eventId); }
}
