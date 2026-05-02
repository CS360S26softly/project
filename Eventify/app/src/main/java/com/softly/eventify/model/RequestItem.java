package com.softly.eventify.model;

/**
 * Lightweight display model for event/stall/PR request items shown in the organiser dashboard.
 * Carries pre-formatted strings for direct adapter use; no business logic.
 */
public class RequestItem {

    public enum Type { EVENT, STALL, PR, VENUE }

    public enum Status { APPROVED, PENDING, REJECTED, COMPLETED, CANCELLED }

    private final String id;
    private final Type type;
    private final Status status;
    private final String title;
    private final String date;
    private final String venue;
    private final int signups;
    private final int capacity;
    private final String imageUrl;
    private final String prNumber;       // non-null only for approved PR cards
    private final String alternateVenue; // non-null only for venue bookings with alternate venue
    private final String category;       // mostly for Events

    /** Legacy constructor — id and imageUrl will be null. */
    public RequestItem(Type type, Status status, String title,
                       String date, String venue, int signups, int capacity) {
        this(null, type, status, title, date, venue, signups, capacity, null, null, null, null);
    }

    public RequestItem(String id, Type type, Status status, String title,
                       String date, String venue, int signups, int capacity) {
        this(id, type, status, title, date, venue, signups, capacity, null, null, null, null);
    }

    public RequestItem(String id, Type type, Status status, String title,
                       String date, String venue, int signups, int capacity, String imageUrl) {
        this(id, type, status, title, date, venue, signups, capacity, imageUrl, null, null, null);
    }

    public RequestItem(String id, Type type, Status status, String title,
                       String date, String venue, int signups, int capacity,
                       String imageUrl, String prNumber) {
        this(id, type, status, title, date, venue, signups, capacity, imageUrl, prNumber, null, null);
    }

    public RequestItem(String id, Type type, Status status, String title,
                       String date, String venue, int signups, int capacity,
                       String imageUrl, String prNumber, String alternateVenue) {
        this(id, type, status, title, date, venue, signups, capacity, imageUrl, prNumber, alternateVenue, null);
    }

    public RequestItem(String id, Type type, Status status, String title,
                       String date, String venue, int signups, int capacity,
                       String imageUrl, String prNumber, String alternateVenue, String category) {
        this.id             = id;
        this.type           = type;
        this.status         = status;
        this.title          = title;
        this.date           = date;
        this.venue          = venue;
        this.signups        = signups;
        this.capacity       = capacity;
        this.imageUrl       = imageUrl;
        this.prNumber       = prNumber;
        this.alternateVenue = alternateVenue;
        this.category       = category;
    }

    public String getId()             { return id; }
    public Type getType()             { return type; }
    public Status getStatus()         { return status; }
    public String getTitle()          { return title; }
    public String getDate()           { return date; }
    public String getVenue()          { return venue; }
    public int getSignups()           { return signups; }
    public int getCapacity()          { return capacity; }
    public String getImageUrl()       { return imageUrl; }
    public String getPrNumber()       { return prNumber; }
    public String getAlternateVenue() { return alternateVenue; }
    public String getCategory()       { return category; }
}
