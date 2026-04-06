package com.softly.eventify.student.util;

import android.content.ContentUris;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.provider.CalendarContract;

import java.util.TimeZone;

/**
 * Utility for adding and removing events from the device's Google Calendar
 * via Android's built-in CalendarContract provider.
 *
 * Requires WRITE_CALENDAR + READ_CALENDAR permissions (requested at runtime).
 */
public class CalendarSyncHelper {

    private static final long TWO_HOURS_MS = 2 * 60 * 60 * 1000L;

    /**
     * Inserts an event into the primary device calendar.
     *
     * @param context      application context
     * @param title        event title
     * @param description  event description / organiser info
     * @param location     venue
     * @param startEpochMs epoch-millis for the start time
     * @return the calendar event ID (needed to delete later), or -1 on failure
     */
    public static long addEvent(Context context,
                                String title,
                                String description,
                                String location,
                                long startEpochMs) {
        long calId = getPrimaryCalendarId(context);
        if (calId < 0) return -1;

        long endEpochMs = startEpochMs > 0 ? startEpochMs + TWO_HOURS_MS : 0;

        ContentValues values = new ContentValues();
        values.put(CalendarContract.Events.CALENDAR_ID,    calId);
        values.put(CalendarContract.Events.TITLE,          title);
        values.put(CalendarContract.Events.DESCRIPTION,    description != null ? description : "");
        values.put(CalendarContract.Events.EVENT_LOCATION, location    != null ? location    : "");
        values.put(CalendarContract.Events.DTSTART,        startEpochMs);
        values.put(CalendarContract.Events.DTEND,          endEpochMs);
        values.put(CalendarContract.Events.EVENT_TIMEZONE, TimeZone.getDefault().getID());

        try {
            Uri uri = context.getContentResolver()
                    .insert(CalendarContract.Events.CONTENT_URI, values);
            if (uri == null) return -1;
            return Long.parseLong(uri.getLastPathSegment());
        } catch (Exception e) {
            return -1;
        }
    }

    /**
     * Deletes a previously added calendar event.
     *
     * @param context      application context
     * @param calEventId   the ID returned by {@link #addEvent}
     */
    public static void removeEvent(Context context, long calEventId) {
        if (calEventId < 0) return;
        try {
            Uri deleteUri = ContentUris.withAppendedId(
                    CalendarContract.Events.CONTENT_URI, calEventId);
            context.getContentResolver().delete(deleteUri, null, null);
        } catch (Exception ignored) {}
    }

    /** Returns the _ID of the primary calendar, or the first available one, or -1. */
    private static long getPrimaryCalendarId(Context context) {
        String[] projection = { CalendarContract.Calendars._ID };

        // Try to find the primary (Google) calendar first
        try (Cursor c = context.getContentResolver().query(
                CalendarContract.Calendars.CONTENT_URI,
                projection,
                CalendarContract.Calendars.IS_PRIMARY + " = 1",
                null, null)) {
            if (c != null && c.moveToFirst()) return c.getLong(0);
        } catch (Exception ignored) {}

        // Fall back to the first available calendar
        try (Cursor c = context.getContentResolver().query(
                CalendarContract.Calendars.CONTENT_URI,
                projection, null, null, null)) {
            if (c != null && c.moveToFirst()) return c.getLong(0);
        } catch (Exception ignored) {}

        return -1;
    }
}
