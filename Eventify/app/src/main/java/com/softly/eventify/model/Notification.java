package com.softly.eventify.model;

import java.time.LocalDateTime;
import java.util.UUID;

public class Notification {

    public enum Status { READ, UNREAD }

    private final UUID id;
    private String notificationText;
    private final Event event;
    private final LocalDateTime time;
    private Status status;

    public Notification(String notificationText, Event event, LocalDateTime time) {
        this.id = UUID.randomUUID();
        this.notificationText = notificationText;
        this.event = event;
        this.time = time;
        this.status = Status.UNREAD;
    }

    // ── Getters / Setters ────────────────────────────────────────────────────

    public UUID getId() { return id; }

    public String getNotificationText() { return notificationText; }
    public void setNotificationText(String text) { this.notificationText = text; }

    public Event getEvent() { return event; }
    public LocalDateTime getTime() { return time; }

    public Status getStatus() { return status; }

    // ── State transitions ────────────────────────────────────────────────────

    public void markRead() {
        this.status = Status.READ;
    }

    public boolean isUnread() {
        return status == Status.UNREAD;
    }
}
