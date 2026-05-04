package com.softly.eventify.model;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Domain model for an in-app notification linked to a specific event.
 * Tracks read/unread state; transitions are one-way (unread → read).
 */
public class Notification {

    public enum Status { READ, UNREAD }

    private final UUID id;
    private String notificationText;
    private final Event event;
    private final LocalDateTime time;
    private Status status;

    /**
     * Creates a new unread notification.
     *
     * @param notificationText body text shown to the student
     * @param event            the event this notification relates to
     * @param time             when the notification was generated
     */
    public Notification(String notificationText, Event event, LocalDateTime time) {
        this.id = UUID.randomUUID();
        this.notificationText = notificationText;
        this.event = event;
        this.time = time;
        this.status = Status.UNREAD;
    }

    // ── Getters / Setters ────────────────────────────────────────────────────

    /** @return unique notification id. */
    public UUID getId() { return id; }

    /** @return notification message text. */
    public String getNotificationText() { return notificationText; }
    /** @param text notification message text. */
    public void setNotificationText(String text) { this.notificationText = text; }

    /** @return event associated with this notification. */
    public Event getEvent() { return event; }
    /** @return timestamp when the notification was generated. */
    public LocalDateTime getTime() { return time; }

    /** @return current read state. */
    public Status getStatus() { return status; }

    // ── State transitions ────────────────────────────────────────────────────

    /** Marks this notification as read. */
    public void markRead() {
        this.status = Status.READ;
    }

    /** @return true if notification is currently unread. */
    public boolean isUnread() {
        return status == Status.UNREAD;
    }
}
