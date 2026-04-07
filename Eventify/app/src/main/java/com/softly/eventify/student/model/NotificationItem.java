package com.softly.eventify.student.model;

/** Display model for a single notification row. */
public class NotificationItem {
    /** Icon type constants — drives which icon is shown in the row. */
    public static final int ICON_LOCATION = 0;
    public static final int ICON_CALENDAR = 1;
    public static final int ICON_EVENT    = 2;

    public final String firestoreId; // Firestore document ID; null for mock data
    public final int    iconType;
    public final String title;
    public final String subtitle;
    public final String date;
    public final boolean isRead;
    /** If non-null, tapping this notification opens the EventDetailActivity for this event. */
    public final String eventTitle;
    /** Firestore event ID; used to navigate when available. */
    public final String eventId;

    /** Legacy constructor for mock data. */
    public NotificationItem(int iconType, String title, String subtitle, String date) {
        this(null, iconType, title, subtitle, date, null, null, true);
    }

    /** Legacy constructor for mock data with eventTitle. */
    public NotificationItem(int iconType, String title, String subtitle,
                            String date, String eventTitle) {
        this(null, iconType, title, subtitle, date, eventTitle, null, true);
    }

    /** Full constructor used when building from Firestore data. */
    public NotificationItem(String firestoreId, int iconType, String title, String subtitle,
                            String date, String eventTitle, String eventId, boolean isRead) {
        this.firestoreId = firestoreId;
        this.iconType    = iconType;
        this.title       = title;
        this.subtitle    = subtitle;
        this.date        = date;
        this.eventTitle  = eventTitle;
        this.eventId     = eventId;
        this.isRead      = isRead;
    }
}
