package com.softly.eventify.student;

import com.softly.eventify.model.enums.Category;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Single source of truth for all student session state.
 * Populated from Firestore after Firebase Auth login, or locally for the demo flow.
 */
public class SessionManager {

    // ── Firebase-backed fields ─────────────────────────────────────────────
    private static String         uid;
    private static String         studentName;
    private static String         studentEmail;
    private static String         profileImageUrl;
    private static List<Category> interests      = new ArrayList<>();
    private static Set<String>    rsvpedEventIds   = new HashSet<>();
    private static Set<String>    likedEventIds    = new HashSet<>();
    private static Set<String>    attendedEventIds = new HashSet<>();
    private static Set<String>    reviewedEventIds = new HashSet<>();

    // ── Mock-only sets (title-keyed, for local demo data) ──────────────────
    private static final Set<String> mockRsvped = new HashSet<>();
    private static final Set<String> mockLiked  = new HashSet<>();

    // ── Init ───────────────────────────────────────────────────────────────

    /** Called after a successful Firebase Auth login + Firestore profile fetch (full version). */
    public static void init(String firebaseUid, String name, String email,
                            List<String> interestNames,
                            List<String> rsvpIds,
                            List<String> likedIds,
                            List<String> attendedIds,
                            List<String> reviewedIds) {
        uid          = firebaseUid;
        studentName  = name  != null ? name  : "";
        studentEmail = email != null ? email : "";

        interests = new ArrayList<>();
        if (interestNames != null) {
            for (String n : interestNames) {
                try { interests.add(Category.valueOf(n)); }
                catch (IllegalArgumentException ignored) {}
            }
        }

        rsvpedEventIds   = rsvpIds      != null ? new HashSet<>(rsvpIds)      : new HashSet<>();
        likedEventIds    = likedIds     != null ? new HashSet<>(likedIds)     : new HashSet<>();
        attendedEventIds = attendedIds  != null ? new HashSet<>(attendedIds)  : new HashSet<>();
        reviewedEventIds = reviewedIds  != null ? new HashSet<>(reviewedIds)  : new HashSet<>();
    }

    /** Called after a successful Firebase Auth login + Firestore profile fetch. */
    public static void init(String firebaseUid, String name, String email,
                            List<String> interestNames,
                            List<String> rsvpIds,
                            List<String> likedIds) {
        init(firebaseUid, name, email, interestNames, rsvpIds, likedIds, null, null);
    }

    /** Convenience overload without liked IDs (backwards compat). */
    public static void init(String firebaseUid, String name, String email,
                            List<String> interestNames, List<String> rsvpIds) {
        init(firebaseUid, name, email, interestNames, rsvpIds, null, null, null);
    }

    /** Called from the local registration flow (no Firebase UID yet). */
    public static void initLocal(String name, String email, List<Category> selectedInterests) {
        uid          = null;
        studentName  = name  != null ? name  : "";
        studentEmail = email != null ? email : "";
        interests    = selectedInterests != null ? new ArrayList<>(selectedInterests) : new ArrayList<>();
        rsvpedEventIds   = new HashSet<>();
        likedEventIds    = new HashSet<>();
        attendedEventIds = new HashSet<>();
        reviewedEventIds = new HashSet<>();
    }

    public static void clear() {
        uid = null;
        studentName = null; studentEmail = null;
        profileImageUrl = null;
        interests        = new ArrayList<>();
        rsvpedEventIds   = new HashSet<>();
        likedEventIds    = new HashSet<>();
        attendedEventIds = new HashSet<>();
        reviewedEventIds = new HashSet<>();
        mockRsvped.clear();
        mockLiked.clear();
    }

    public static boolean isInitialized() { return uid != null; }

    // ── Student info ───────────────────────────────────────────────────────

    public static String getUid()             { return uid; }
    public static String getStudentName()     { return studentName  != null ? studentName  : ""; }
    public static String getStudentEmail()    { return studentEmail != null ? studentEmail : ""; }
    public static String getProfileImageUrl() { return profileImageUrl; }
    public static void   setProfileImageUrl(String url) { profileImageUrl = url; }

    public static String getInitial() {
        String n = getStudentName();
        return n.isEmpty() ? "?" : String.valueOf(n.charAt(0)).toUpperCase();
    }

    public static List<Category> getInterests() { return new ArrayList<>(interests); }

    public static void setName(String name)               { studentName = name; }
    public static void setInterests(List<Category> cats)  { interests   = new ArrayList<>(cats); }

    // ── RSVP ──────────────────────────────────────────────────────────────
    // Firestore events are identified by ID; mock events by title.

    public static boolean isRsvped(String key) {
        return rsvpedEventIds.contains(key) || mockRsvped.contains(key);
    }

    /** Use for Firestore events only. */
    public static void addRsvp(String eventId)    { rsvpedEventIds.add(eventId); }
    public static void removeRsvp(String eventId) { rsvpedEventIds.remove(eventId); }
    public static Set<String> getRsvpedEventIds() { return new HashSet<>(rsvpedEventIds); }

    /** Use for mock / local events (keyed by title). */
    public static void toggleRsvp(String titleOrId) {
        if (rsvpedEventIds.contains(titleOrId)) rsvpedEventIds.remove(titleOrId);
        else if (mockRsvped.contains(titleOrId)) mockRsvped.remove(titleOrId);
        else mockRsvped.add(titleOrId);
    }

    public static List<String> getRsvpedEventTitles() { return new ArrayList<>(mockRsvped); }

    // ── Likes ──────────────────────────────────────────────────────────────

    public static boolean isLiked(String key) {
        return likedEventIds.contains(key) || mockLiked.contains(key);
    }

    /** Use for Firestore events only. */
    public static void addLike(String eventId)    { likedEventIds.add(eventId); }
    public static void removeLike(String eventId) { likedEventIds.remove(eventId); }
    public static Set<String> getLikedEventIds()  { return new HashSet<>(likedEventIds); }

    /** Use for mock / local events (keyed by title). */
    public static void toggleLike(String titleOrId) {
        if (likedEventIds.contains(titleOrId)) likedEventIds.remove(titleOrId);
        else if (mockLiked.contains(titleOrId)) mockLiked.remove(titleOrId);
        else mockLiked.add(titleOrId);
    }

    public static Set<String> getLikedEventTitles() { return new HashSet<>(mockLiked); }

    // ── Attendance ─────────────────────────────────────────────────────────

    public static boolean hasAttended(String eventId) {
        return eventId != null && attendedEventIds.contains(eventId);
    }

    public static Set<String> getAttendedEventIds() { return new HashSet<>(attendedEventIds); }

    // ── Reviews ────────────────────────────────────────────────────────────

    public static boolean hasReviewed(String eventId) {
        return eventId != null && reviewedEventIds.contains(eventId);
    }

    public static void addReviewed(String eventId) {
        if (eventId != null) reviewedEventIds.add(eventId);
    }

    public static void removeReviewed(String eventId) {
        if (eventId != null) reviewedEventIds.remove(eventId);
    }

    public static Set<String> getReviewedEventIds() { return new HashSet<>(reviewedEventIds); }
}
