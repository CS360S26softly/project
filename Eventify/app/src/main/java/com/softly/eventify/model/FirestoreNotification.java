package com.softly.eventify.model;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * Flat data class for a notification document in Firestore.
 * Collection: notifications/
 *
 * Fields written by the organiser portal; read by the student portal.
 */
public class FirestoreNotification {

    private String id;           // Firestore document ID (set client-side after fetch)
    private String eventId;      // Firestore event document ID
    private String eventTitle;   // Denormalised title for display
    private String message;      // Notification body text
    private String organiserName;
    private String type;         // "ANNOUNCEMENT" | "REMINDER" | "UPDATE"
    private String sourceType;   // optional domain marker, e.g. "EVENT" | "STALL"
    private long   sentAt;       // epoch ms

    /** Required no-arg constructor for Firestore SDK. */
    public FirestoreNotification() {}

    // ── Getters ──────────────────────────────────────────────────────────────

    public String getId()            { return id; }
    public String getEventId()       { return eventId; }
    public String getEventTitle()    { return eventTitle; }
    public String getMessage()       { return message; }
    public String getOrganiserName() { return organiserName; }
    public String getType()          { return type; }
    public String getSourceType()    { return sourceType; }
    public long   getSentAt()        { return sentAt; }

    // ── Setters ──────────────────────────────────────────────────────────────

    public void setId(String id)                     { this.id = id; }
    public void setEventId(String eventId)           { this.eventId = eventId; }
    public void setEventTitle(String eventTitle)     { this.eventTitle = eventTitle; }
    public void setMessage(String message)           { this.message = message; }
    public void setOrganiserName(String name)        { this.organiserName = name; }
    public void setType(String type)                 { this.type = type; }
    public void setSourceType(String sourceType)     { this.sourceType = sourceType; }
    public void setSentAt(long sentAt)               { this.sentAt = sentAt; }

    // ── Helpers ───────────────────────────────────────────────────────────────

    /** Human-readable date string, e.g. "06/04/2026". */
    public String getFormattedDate() {
        if (sentAt <= 0) return "";
        return new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
                .format(new Date(sentAt));
    }
}
