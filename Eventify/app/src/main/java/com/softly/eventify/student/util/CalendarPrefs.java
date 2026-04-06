package com.softly.eventify.student.util;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * Stores the mapping from Firestore event ID → device calendar event ID so that
 * we can remove the calendar entry when the student cancels their RSVP.
 */
public class CalendarPrefs {

    private static final String PREFS = "calendar_prefs";

    public static void save(Context context, String firestoreEventId, long calEventId) {
        prefs(context).edit().putLong(firestoreEventId, calEventId).apply();
    }

    public static long get(Context context, String firestoreEventId) {
        return prefs(context).getLong(firestoreEventId, -1);
    }

    public static void remove(Context context, String firestoreEventId) {
        prefs(context).edit().remove(firestoreEventId).apply();
    }

    private static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }
}
