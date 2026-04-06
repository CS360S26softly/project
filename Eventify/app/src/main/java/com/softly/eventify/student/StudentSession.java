package com.softly.eventify.student;

import com.softly.eventify.model.enums.Category;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * @deprecated Use {@link SessionManager} directly. This class now delegates all calls to
 * SessionManager and will be removed in a future cleanup.
 */
@Deprecated
public class StudentSession {

    private static final StudentSession INSTANCE = new StudentSession();

    private StudentSession() {}

    public static StudentSession getInstance() { return INSTANCE; }

    // ── Init / clear ──────────────────────────────────────────────────────────

    public void init(String uid, String name, String email,
                     List<String> interestNames, List<String> rsvpIds, List<String> likedIds) {
        SessionManager.init(uid, name, email, interestNames, rsvpIds, likedIds);
    }

    public void init(String uid, String name, String email,
                     List<String> interestNames, List<String> rsvpIds) {
        SessionManager.init(uid, name, email, interestNames, rsvpIds);
    }

    public void initLocal(String name, String email, List<Category> selectedInterests) {
        SessionManager.initLocal(name, email, selectedInterests);
    }

    public void clear() { SessionManager.clear(); }

    // ── Getters ───────────────────────────────────────────────────────────────

    public String getUid()          { return SessionManager.getUid(); }
    public String getName()         { return SessionManager.getStudentName(); }
    public String getEmail()        { return SessionManager.getStudentEmail(); }
    public String getInitial()      { return SessionManager.getInitial(); }
    public List<Category> getInterests() { return SessionManager.getInterests(); }
    public boolean isInitialized()  { return SessionManager.isInitialized(); }

    public String getProfileImageUrl()           { return SessionManager.getProfileImageUrl(); }
    public void   setProfileImageUrl(String url) { SessionManager.setProfileImageUrl(url); }

    // ── Setters ───────────────────────────────────────────────────────────────

    public void setName(String name)               { SessionManager.setName(name); }
    public void setInterests(List<Category> cats)  { SessionManager.setInterests(cats); }

    // ── RSVP ──────────────────────────────────────────────────────────────────

    public boolean isRsvped(String eventId)    { return SessionManager.isRsvped(eventId); }
    public void addRsvp(String eventId)        { SessionManager.addRsvp(eventId); }
    public void removeRsvp(String eventId)     { SessionManager.removeRsvp(eventId); }
    public Set<String> getRsvpedEventIds()     { return SessionManager.getRsvpedEventIds(); }

    // ── Likes ──────────────────────────────────────────────────────────────────

    public boolean isLiked(String eventId)    { return SessionManager.isLiked(eventId); }
    public void addLike(String eventId)       { SessionManager.addLike(eventId); }
    public void removeLike(String eventId)    { SessionManager.removeLike(eventId); }
    public Set<String> getLikedEventIds()     { return SessionManager.getLikedEventIds(); }
}
