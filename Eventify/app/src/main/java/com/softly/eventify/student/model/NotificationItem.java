package com.softly.eventify.student.model;

/** Display model for a single notification row. */
public class NotificationItem {
    /** Icon type constants — drives which icon is shown in the row. */
    public static final int ICON_LOCATION = 0;
    public static final int ICON_CALENDAR = 1;
    public static final int ICON_EVENT    = 2;

    public final int    iconType;
    public final String title;
    public final String subtitle;
    public final String date;
    /** If non-null, tapping this notification opens the EventDetailActivity for this event. */
    public final String eventTitle;

    public NotificationItem(int iconType, String title, String subtitle, String date) {
        this(iconType, title, subtitle, date, null);
    }

    public NotificationItem(int iconType, String title, String subtitle,
                            String date, String eventTitle) {
        this.iconType   = iconType;
        this.title      = title;
        this.subtitle   = subtitle;
        this.date       = date;
        this.eventTitle = eventTitle;
    }
}
