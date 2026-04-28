package com.softly.eventify.model;

/**
 * Firestore POJO for a venue booking request in the "venue_bookings" collection.
 *
 * Statuses: PENDING | APPROVED | REJECTED
 * On approval, admin may optionally supply an alternateVenue + alternateCapacity.
 */
public class FirestoreVenueBooking {

    // ── Document fields ───────────────────────────────────────────────────────

    private String id;
    private String title;
    private String description;
    private String requestedVenue;
    private int    requestedCapacity;

    /** Set by admin on approval — null/empty means the original venue was approved. */
    private String alternateVenue;
    /** Set by admin only when an alternate venue is provided; 0 means unchanged. */
    private int    alternateCapacity;

    private String  linkedEventId;    // empty/null = General booking
    private String  linkedEventTitle; // display label
    private boolean multimediaRequired;

    private String status;          // PENDING | APPROVED | REJECTED
    private String organiserUid;
    private String organiserEmail;
    private String organiserName;
    private long   createdAt;

    // Required no-arg constructor for Firestore deserialization
    public FirestoreVenueBooking() {}

    // ── Getters ───────────────────────────────────────────────────────────────

    public String getId()                { return id; }
    public String getTitle()             { return title; }
    public String getDescription()       { return description; }
    public String getRequestedVenue()    { return requestedVenue; }
    public int    getRequestedCapacity() { return requestedCapacity; }
    public String getAlternateVenue()    { return alternateVenue; }
    public int    getAlternateCapacity() { return alternateCapacity; }
    public String  getLinkedEventId()       { return linkedEventId; }
    public String  getLinkedEventTitle()    { return linkedEventTitle; }
    public boolean isMultimediaRequired()   { return multimediaRequired; }
    public String  getStatus()              { return status; }
    public String  getOrganiserUid()        { return organiserUid; }
    public String getOrganiserEmail()    { return organiserEmail; }
    public String getOrganiserName()     { return organiserName; }
    public long   getCreatedAt()         { return createdAt; }

    // ── Setters ───────────────────────────────────────────────────────────────

    public void setId(String id)                              { this.id = id; }
    public void setTitle(String title)                        { this.title = title; }
    public void setDescription(String description)            { this.description = description; }
    public void setRequestedVenue(String v)                   { this.requestedVenue = v; }
    public void setRequestedCapacity(int c)                   { this.requestedCapacity = c; }
    public void setAlternateVenue(String v)                   { this.alternateVenue = v; }
    public void setAlternateCapacity(int c)                   { this.alternateCapacity = c; }
    public void setLinkedEventId(String id)                   { this.linkedEventId = id; }
    public void setLinkedEventTitle(String t)                 { this.linkedEventTitle = t; }
    public void setMultimediaRequired(boolean v)              { this.multimediaRequired = v; }
    public void setStatus(String status)                      { this.status = status; }
    public void setOrganiserUid(String uid)                   { this.organiserUid = uid; }
    public void setOrganiserEmail(String email)               { this.organiserEmail = email; }
    public void setOrganiserName(String name)                 { this.organiserName = name; }
    public void setCreatedAt(long createdAt)                  { this.createdAt = createdAt; }

    // ── Helpers ───────────────────────────────────────────────────────────────

    /** True when this booking is linked to a specific event (not a general booking). */
    public boolean hasLinkedEvent() {
        return linkedEventId != null && !linkedEventId.trim().isEmpty();
    }

    /** Human-readable linked event label — "General" when no event is linked. */
    public String getLinkedEventDisplayTitle() {
        if (hasLinkedEvent()) {
            return linkedEventTitle != null && !linkedEventTitle.isEmpty() ? linkedEventTitle : linkedEventId;
        }
        return "General";
    }

    /** True when admin assigned a different venue on approval. */
    public boolean hasAlternateVenue() {
        return alternateVenue != null && !alternateVenue.trim().isEmpty();
    }

    /** The venue the organiser will actually use — alternate if provided, else requested. */
    public String getApprovedVenue() {
        return hasAlternateVenue() ? alternateVenue : requestedVenue;
    }

    /** The capacity confirmed — alternate if provided, else requested. */
    public int getApprovedCapacity() {
        return (alternateCapacity > 0) ? alternateCapacity : requestedCapacity;
    }

    /** Converts to the lightweight RequestItem used by the organiser dashboard. */
    public RequestItem toRequestItem() {
        RequestItem.Status itemStatus;
        try {
            itemStatus = RequestItem.Status.valueOf(status != null ? status : "PENDING");
        } catch (IllegalArgumentException e) {
            itemStatus = RequestItem.Status.PENDING;
        }

        // date row   → requested venue
        // venue row  → alternate venue (if any) — drives "Alt. Venue" display in adapter
        // rsvp/extra → capacity
        return new RequestItem(
                id,
                RequestItem.Type.VENUE,
                itemStatus,
                title != null ? title : "",
                requestedVenue != null ? requestedVenue : "",
                hasAlternateVenue() ? alternateVenue : "",
                getApprovedCapacity(), -1,
                null,
                null,
                hasAlternateVenue() ? alternateVenue : null
        );
    }
}
