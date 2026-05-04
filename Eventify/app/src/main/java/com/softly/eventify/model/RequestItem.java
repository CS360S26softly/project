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

    /**
     * Creates a request item with baseline card fields.
     */
    public RequestItem(String id, Type type, Status status, String title,
                       String date, String venue, int signups, int capacity) {
        this(id, type, status, title, date, venue, signups, capacity, null, null, null, null);
    }

    /**
     * Creates a request item with optional thumbnail image.
     */
    public RequestItem(String id, Type type, Status status, String title,
                       String date, String venue, int signups, int capacity, String imageUrl) {
        this(id, type, status, title, date, venue, signups, capacity, imageUrl, null, null, null);
    }

    /**
     * Creates a request item with optional PR number.
     */
    public RequestItem(String id, Type type, Status status, String title,
                       String date, String venue, int signups, int capacity,
                       String imageUrl, String prNumber) {
        this(id, type, status, title, date, venue, signups, capacity, imageUrl, prNumber, null, null);
    }

    /**
     * Creates a request item with optional alternate venue text.
     */
    public RequestItem(String id, Type type, Status status, String title,
                       String date, String venue, int signups, int capacity,
                       String imageUrl, String prNumber, String alternateVenue) {
        this(id, type, status, title, date, venue, signups, capacity, imageUrl, prNumber, alternateVenue, null);
    }

    /**
     * Creates a fully populated request item used by organiser/admin list adapters.
     */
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

    /** @return stable id for the backing request document. */
    public String getId()             { return id; }
    /** @return request type (event, stall, PR, venue). */
    public Type getType()             { return type; }
    /** @return current moderation status. */
    public Status getStatus()         { return status; }
    /** @return card title text. */
    public String getTitle()          { return title; }
    /** @return pre-formatted date string. */
    public String getDate()           { return date; }
    /** @return venue text for the card. */
    public String getVenue()          { return venue; }
    /** @return current signup count (where applicable). */
    public int getSignups()           { return signups; }
    /** @return capacity value (where applicable). */
    public int getCapacity()          { return capacity; }
    /** @return thumbnail URL if available. */
    public String getImageUrl()       { return imageUrl; }
    /** @return PR number for approved PR requests, else null. */
    public String getPrNumber()       { return prNumber; }
    /** @return alternate venue text for venue booking cards, else null. */
    public String getAlternateVenue() { return alternateVenue; }
    /** @return category label for event cards, else null. */
    public String getCategory()       { return category; }
}
