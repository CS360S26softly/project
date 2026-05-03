package com.softly.eventify.student.model;

import com.softly.eventify.model.enums.Category;

/**
 * Lightweight display-only model used by the student event feed.
 * All fields are pre-formatted strings so the adapter stays simple.
 */
public class EventCardItem {

    public final String   eventId;       // Firestore doc ID; null for mock/local data
    public final String   title;
    public final String   organizer;    // e.g. "by SPACES"
    public final String   dateTime;     // e.g. "Dec 26, 2025 - 10:00 AM"
    public final long     dateEpoch;    // start epoch ms; 0 if unknown
    public final long     endDateEpoch; // end epoch ms; 0 if unknown — used for past/upcoming boundary
    public final String   venue;
    public final int      signupCount;
    public final String   categoryLabel; // display label e.g. "Technology"
    public final Category category;      // enum for filtering
    public final String   statusLabel;   // null, "Completed", or "Almost Full"
    public final String   imageUrl;      // Firebase Storage URL, or null

    /** Constructor used by mock/local data (no Firestore ID, no image, no epoch). */
    public EventCardItem(
            String title,
            String organizer,
            String dateTime,
            String venue,
            int signupCount,
            String categoryLabel,
            Category category,
            String statusLabel
    ) {
        this(null, title, organizer, dateTime, 0L, 0L, venue, signupCount, categoryLabel, category, statusLabel, null);
    }

    /** Constructor used when the item originates from Firestore (no image). */
    public EventCardItem(
            String eventId,
            String title,
            String organizer,
            String dateTime,
            String venue,
            int signupCount,
            String categoryLabel,
            Category category,
            String statusLabel
    ) {
        this(eventId, title, organizer, dateTime, 0L, 0L, venue, signupCount, categoryLabel, category, statusLabel, null);
    }

    /** Constructor with imageUrl but no epochs. */
    public EventCardItem(
            String eventId,
            String title,
            String organizer,
            String dateTime,
            String venue,
            int signupCount,
            String categoryLabel,
            Category category,
            String statusLabel,
            String imageUrl
    ) {
        this(eventId, title, organizer, dateTime, 0L, 0L, venue, signupCount, categoryLabel, category, statusLabel, imageUrl);
    }

    /** Full constructor with both epochs and imageUrl. */
    public EventCardItem(
            String eventId,
            String title,
            String organizer,
            String dateTime,
            long dateEpoch,
            long endDateEpoch,
            String venue,
            int signupCount,
            String categoryLabel,
            Category category,
            String statusLabel,
            String imageUrl
    ) {
        this.eventId       = eventId;
        this.title         = title;
        this.organizer     = organizer;
        this.dateTime      = dateTime;
        this.dateEpoch     = dateEpoch;
        this.endDateEpoch  = endDateEpoch;
        this.venue         = venue;
        this.signupCount   = signupCount;
        this.categoryLabel = categoryLabel;
        this.category      = category;
        this.statusLabel   = statusLabel;
        this.imageUrl      = imageUrl;
    }
}
