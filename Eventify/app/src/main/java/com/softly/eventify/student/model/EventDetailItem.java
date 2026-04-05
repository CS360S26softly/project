package com.softly.eventify.student.model;

import com.softly.eventify.model.enums.Category;

/**
 * Full display model for the Event Detail screen.
 * Includes all fields from EventCardItem plus detail-only fields.
 */
public class EventDetailItem {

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

    public EventDetailItem(
            String title, String organizer, String organizerDept,
            String dateTime, String date, String time, String venue,
            int attendeeCount, int capacity,
            String categoryLabel, Category category,
            String statusLabel, String description, float rating
    ) {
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
    }

    public boolean isCompleted() { return "Completed".equals(statusLabel); }
    public boolean isFull()      { return attendeeCount >= capacity; }

    /** Convert to a lightweight card-display item. */
    public EventCardItem toCardItem() {
        return new EventCardItem(
                title, "by " + organizer, dateTime, venue,
                attendeeCount, categoryLabel, category, statusLabel);
    }
}
