package com.softly.eventify.student;

import com.softly.eventify.model.enums.Category;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Session state for the student portal.
 * Name / email / interests delegate to {@link StudentSession}.
 * Liked and (mock) RSVP state remain in-memory here for the local demo flow.
 */
public class SessionManager {

    // Liked events (in-memory; not persisted to Firestore)
    private static final Set<String> likedEvents = new HashSet<>();

    // ── Student info (delegated to StudentSession) ─────────────────────────

    public static String getStudentName()  { return StudentSession.getInstance().getName();  }
    public static String getStudentEmail() { return StudentSession.getInstance().getEmail(); }
    public static String getInitial()      { return StudentSession.getInstance().getInitial(); }

    public static List<Category> getInterests() {
        return StudentSession.getInstance().getInterests();
    }

    public static void setInterests(List<Category> updated) {
        StudentSession.getInstance().setInterests(updated);
    }

    // ── RSVP (mock events only — Firestore events use StudentSession directly) ─

    private static final Set<String> rsvpedMockEvents = new HashSet<>();

    public static boolean isRsvped(String eventTitle) {
        return rsvpedMockEvents.contains(eventTitle);
    }

    public static void toggleRsvp(String eventTitle) {
        if (rsvpedMockEvents.contains(eventTitle)) rsvpedMockEvents.remove(eventTitle);
        else rsvpedMockEvents.add(eventTitle);
    }

    public static List<String> getRsvpedEventTitles() {
        return new ArrayList<>(rsvpedMockEvents);
    }

    // ── Liked ─────────────────────────────────────────────────────────────

    public static boolean isLiked(String eventTitle) {
        return likedEvents.contains(eventTitle);
    }

    public static void toggleLike(String eventTitle) {
        if (likedEvents.contains(eventTitle)) likedEvents.remove(eventTitle);
        else likedEvents.add(eventTitle);
    }

    public static Set<String> getLikedEventTitles() {
        return new HashSet<>(likedEvents);
    }
}
