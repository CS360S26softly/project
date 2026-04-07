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

    public UUID getId() { return id; }
    public Organiser getOrganiser() { return organiser; }

    public String getStallName() { return stallName; }
    public void setStallName(String stallName) { this.stallName = stallName; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public LocalDateTime getDate() { return date; }
    public void setDate(LocalDateTime date) { this.date = date; }

    public LocalDateTime getStartTime() { return startTime; }
    public void setStartTime(LocalDateTime startTime) { this.startTime = startTime; }

    public LocalDateTime getEndTime() { return endTime; }
    public void setEndTime(LocalDateTime endTime) { this.endTime = endTime; }

    public String getVenue() { return venue; }
    public void setVenue(String venue) { this.venue = venue; }

    public String getPointOfContactEmail() { return pointOfContactEmail; }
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
