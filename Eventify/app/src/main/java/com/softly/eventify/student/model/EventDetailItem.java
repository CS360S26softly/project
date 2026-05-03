package com.softly.eventify.student.model;

import com.softly.eventify.model.enums.Category;

/**
 * Full display model for the Event Detail screen.
 * Includes all fields from EventCardItem plus detail-only fields.
 */
public class EventDetailItem {

    public final String   eventId;        // Firestore document ID, null for mock events
    public final String   title;
    public final String   organizer;
    public final String   organizerDept;
    public final String   dateTime;       // combined, for card display
    public final String   date;           // detail card: "March 15, 2026"
    public final String   time;           // detail card: "07:00 PM"
    public final String   venue;
    public final int      attendeeCount;
    public final int      capacity;
    public final String   categoryLabel;
    public final Category category;
    public final String   statusLabel;    // null | "Completed" | "Almost Full"
    public final String   description;
    public final float    rating;         // 0 = no rating yet
    public final String   imageUrl;       // Firebase Storage URL, or null
    public final long     startEpoch;     // event start time in ms; 0 if unknown

    /** Full constructor — eventId + all fields + imageUrl + startEpoch. */
    public EventDetailItem(
            String eventId,
            String title, String organizer, String organizerDept,
            String dateTime, String date, String time, String venue,
            int attendeeCount, int capacity,
            String categoryLabel, Category category,
            String statusLabel, String description, float rating, String imageUrl,
            long startEpoch
    ) {
        this.eventId       = eventId;
        this.title         = title;
        this.organizer     = organizer;
        this.organizerDept = organizerDept;
        this.dateTime      = dateTime;
        this.date          = date;
        this.time          = time;
        this.venue         = venue;
        this.attendeeCount = attendeeCount;
        this.capacity      = capacity;
        this.categoryLabel = categoryLabel;
        this.category      = category;
        this.statusLabel   = statusLabel;
        this.description   = description;
        this.rating        = rating;
        this.imageUrl      = imageUrl;
        this.startEpoch    = startEpoch;
    }

    /** Backwards-compat — startEpoch defaults to 0. */
    public EventDetailItem(
            String eventId,
            String title, String organizer, String organizerDept,
            String dateTime, String date, String time, String venue,
            int attendeeCount, int capacity,
            String categoryLabel, Category category,
            String statusLabel, String description, float rating, String imageUrl
    ) {
        this(eventId, title, organizer, organizerDept, dateTime, date, time, venue,
                attendeeCount, capacity, categoryLabel, category, statusLabel, description, rating, imageUrl, 0L);
    }

    /** Backwards-compat — imageUrl defaults to null, startEpoch defaults to 0. */
    public EventDetailItem(
            String eventId,
            String title, String organizer, String organizerDept,
            String dateTime, String date, String time, String venue,
            int attendeeCount, int capacity,
            String categoryLabel, Category category,
            String statusLabel, String description, float rating
    ) {
        this(eventId, title, organizer, organizerDept, dateTime, date, time, venue,
                attendeeCount, capacity, categoryLabel, category, statusLabel, description, rating, null, 0L);
    }

    /** Backwards-compat — eventId defaults to null. */
    public EventDetailItem(
            String title, String organizer, String organizerDept,
            String dateTime, String date, String time, String venue,
            int attendeeCount, int capacity,
            String categoryLabel, Category category,
            String statusLabel, String description, float rating
    ) {
        this(null, title, organizer, organizerDept, dateTime, date, time, venue,
                attendeeCount, capacity, categoryLabel, category, statusLabel, description, rating, null, 0L);
    }

    public boolean isCompleted() { return "Completed".equals(statusLabel); }
    public boolean isFull()      { return capacity > 0 && attendeeCount >= capacity; }
    /** True once the event's start time has passed — unlocks review posting. */
    public boolean isStarted()   { return startEpoch > 0 && startEpoch < System.currentTimeMillis(); }

    /** Returns a copy with attendeeCount + 1 (used for optimistic RSVP UI update). */
    public EventDetailItem withIncrementedAttendees() {
        return new EventDetailItem(eventId, title, organizer, organizerDept, dateTime, date, time, venue,
                attendeeCount + 1, capacity, categoryLabel, category, statusLabel, description, rating, imageUrl, startEpoch);
    }

    /** Returns a copy with attendeeCount - 1 (used for optimistic cancel-RSVP UI update). */
    public EventDetailItem withDecrementedAttendees() {
        return new EventDetailItem(eventId, title, organizer, organizerDept, dateTime, date, time, venue,
                Math.max(0, attendeeCount - 1), capacity, categoryLabel, category,
                statusLabel, description, rating, imageUrl, startEpoch);
    }

    /** Convert to a lightweight card-display item. */
    public EventCardItem toCardItem() {
        return new EventCardItem(
                null, title, "by " + organizer, dateTime, venue,
                attendeeCount, categoryLabel, category, statusLabel, imageUrl);
    }
}
