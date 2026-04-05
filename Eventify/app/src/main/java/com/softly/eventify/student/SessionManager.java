package com.softly.eventify.student;

import com.softly.eventify.model.enums.Category;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Simple in-memory session state for the student portal.
 * Replace with real auth / persistence once the backend is connected.
 */
public class SessionManager {

    private static String         studentName  = "Muhammad Usman";
    private static String         studentEmail = "27100046@lums.edu.pk";
    private static List<Category> interests    = new ArrayList<>(
            Arrays.asList(Category.SOCIAL_IMPACT));

    private static final Set<String> rsvpedEvents = new HashSet<>(
            Arrays.asList("Observatory Session"));   // pre-seeded for demo

    private static final Set<String> likedEvents  = new HashSet<>(
            Arrays.asList("Observatory Session"));   // pre-seeded for demo

    // ── Registration init ──────────────────────────────────────────────────

    public static void initFromRegistration(String name, String email,
                                            List<Category> selectedInterests) {
        studentName  = name;
        studentEmail = email;
        interests    = new ArrayList<>(selectedInterests);
    }

    // ── Student info ───────────────────────────────────────────────────────

    public static String getStudentName()  { return studentName;  }
    public static String getStudentEmail() { return studentEmail; }

    public static String getInitial() {
        return studentName.isEmpty() ? "?" : String.valueOf(studentName.charAt(0)).toUpperCase();
    }

    public static List<Category> getInterests() { return new ArrayList<>(interests); }

    public static void setInterests(List<Category> updated) {
        interests = new ArrayList<>(updated);
    }

    // ── RSVP ──────────────────────────────────────────────────────────────

    public static boolean isRsvped(String eventTitle) {
        return rsvpedEvents.contains(eventTitle);
    }

    public static void toggleRsvp(String eventTitle) {
        if (rsvpedEvents.contains(eventTitle)) rsvpedEvents.remove(eventTitle);
        else rsvpedEvents.add(eventTitle);
    }

    public static List<String> getRsvpedEventTitles() {
        return new ArrayList<>(rsvpedEvents);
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
