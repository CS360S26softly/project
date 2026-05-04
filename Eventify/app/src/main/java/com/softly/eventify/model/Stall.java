package com.softly.eventify.model;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Domain model for a vendor/club stall associated with an event day.
 * Provides helpers to check active hours and compute duration.
 */
public class Stall {

    private final UUID id;
    private String stallName;
    private final Organiser organiser;
    private String description;
    private LocalDateTime date;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private String venue;
    private String pointOfContactEmail;

    /**
     * Creates a stall domain object.
     *
     * @param stallName display name of the stall
     * @param organiser organiser that owns this stall
     * @param description short stall description
     * @param date date of the stall
     * @param startTime start date-time
     * @param endTime end date-time
     * @param venue venue name
     * @param pointOfContactEmail contact email
     */
    public Stall(String stallName, Organiser organiser, String description,
                 LocalDateTime date, LocalDateTime startTime, LocalDateTime endTime,
                 String venue, String pointOfContactEmail) {
        this.id = UUID.randomUUID();
        this.stallName = stallName;
        this.organiser = organiser;
        this.description = description;
        this.date = date;
        this.startTime = startTime;
        this.endTime = endTime;
        this.venue = venue;
        this.pointOfContactEmail = pointOfContactEmail;
    }

    // ── Getters / Setters ────────────────────────────────────────────────────

    /** @return unique stall id. */
    public UUID getId() { return id; }
    /** @return organiser that owns this stall. */
    public Organiser getOrganiser() { return organiser; }

    /** @return stall name. */
    public String getStallName() { return stallName; }
    /** @param stallName stall name. */
    public void setStallName(String stallName) { this.stallName = stallName; }

    /** @return stall description. */
    public String getDescription() { return description; }
    /** @param description stall description. */
    public void setDescription(String description) { this.description = description; }

    /** @return stall date. */
    public LocalDateTime getDate() { return date; }
    /** @param date stall date. */
    public void setDate(LocalDateTime date) { this.date = date; }

    /** @return start date-time. */
    public LocalDateTime getStartTime() { return startTime; }
    /** @param startTime start date-time. */
    public void setStartTime(LocalDateTime startTime) { this.startTime = startTime; }

    /** @return end date-time. */
    public LocalDateTime getEndTime() { return endTime; }
    /** @param endTime end date-time. */
    public void setEndTime(LocalDateTime endTime) { this.endTime = endTime; }

    /** @return venue name. */
    public String getVenue() { return venue; }
    /** @param venue venue name. */
    public void setVenue(String venue) { this.venue = venue; }

    /** @return contact email for this stall. */
    public String getPointOfContactEmail() { return pointOfContactEmail; }
    /** @param email contact email for this stall. */
    public void setPointOfContactEmail(String email) { this.pointOfContactEmail = email; }

    // ── Helpers ──────────────────────────────────────────────────────────────

    /** Returns true if the stall is currently active at the given time. */
    public boolean isOngoing(LocalDateTime now) {
        return !now.isBefore(startTime) && !now.isAfter(endTime);
    }

    /** Returns the duration in minutes between start and end time. */
    public long getDurationMinutes() {
        return java.time.Duration.between(startTime, endTime).toMinutes();
    }
}
