package com.softly.eventify.model;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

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
    private long   bookingDateEpoch;
    private int    startTimeMinutes;
    private int    endTimeMinutes;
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
    private String department;      // CCA | CES | CSO
    private String organiserUid;
    private String organiserEmail;
    private String organiserName;
    private long   createdAt;
    private String delegateStudentUid;
    private String delegateStudentName;

    // Required no-arg constructor for Firestore deserialization
    public FirestoreVenueBooking() {}

    // ── Getters ───────────────────────────────────────────────────────────────

    public String getId()                { return id; }
    public String getTitle()             { return title; }
    public String getDescription()       { return description; }
    public long   getBookingDateEpoch()  { return bookingDateEpoch; }
    public int    getStartTimeMinutes()  { return startTimeMinutes; }
    public int    getEndTimeMinutes()    { return endTimeMinutes; }
    public String getRequestedVenue()    { return requestedVenue; }
    public int    getRequestedCapacity() { return requestedCapacity; }
    public String getAlternateVenue()    { return alternateVenue; }
    public int    getAlternateCapacity() { return alternateCapacity; }
    public String  getLinkedEventId()       { return linkedEventId; }
    public String  getLinkedEventTitle()    { return linkedEventTitle; }
    public boolean isMultimediaRequired()   { return multimediaRequired; }
    public String  getStatus()              { return status; }
    public String  getDepartment()          { return department; }
    public String  getOrganiserUid()        { return organiserUid; }
    public String getOrganiserEmail()    { return organiserEmail; }
    public String getOrganiserName()     { return organiserName; }
    public long   getCreatedAt()            { return createdAt; }
    public String getDelegateStudentUid()   { return delegateStudentUid; }
    public String getDelegateStudentName()  { return delegateStudentName; }

    // ── Setters ───────────────────────────────────────────────────────────────

    public void setId(String id)                              { this.id = id; }
    public void setTitle(String title)                        { this.title = title; }
    public void setDescription(String description)            { this.description = description; }
    public void setBookingDateEpoch(long bookingDateEpoch)    { this.bookingDateEpoch = bookingDateEpoch; }
    public void setStartTimeMinutes(int startTimeMinutes)     { this.startTimeMinutes = startTimeMinutes; }
    public void setEndTimeMinutes(int endTimeMinutes)         { this.endTimeMinutes = endTimeMinutes; }
    public void setRequestedVenue(String v)                   { this.requestedVenue = v; }
    public void setRequestedCapacity(int c)                   { this.requestedCapacity = c; }
    public void setAlternateVenue(String v)                   { this.alternateVenue = v; }
    public void setAlternateCapacity(int c)                   { this.alternateCapacity = c; }
    public void setLinkedEventId(String id)                   { this.linkedEventId = id; }
    public void setLinkedEventTitle(String t)                 { this.linkedEventTitle = t; }
    public void setMultimediaRequired(boolean v)              { this.multimediaRequired = v; }
    public void setStatus(String status)                      { this.status = status; }
    public void setDepartment(String department)              { this.department = department; }
    public void setOrganiserUid(String uid)                   { this.organiserUid = uid; }
    public void setOrganiserEmail(String email)               { this.organiserEmail = email; }
    public void setOrganiserName(String name)                 { this.organiserName = name; }
    public void setCreatedAt(long createdAt)                  { this.createdAt = createdAt; }
    public void setDelegateStudentUid(String v)               { this.delegateStudentUid = v; }
    public void setDelegateStudentName(String v)              { this.delegateStudentName = v; }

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

    /** True if the booking's end time has passed. */
    public boolean isDatePassed() {
        if (bookingDateEpoch <= 0) return false;
        long endMillis = bookingDateEpoch + (endTimeMinutes > 0 ? endTimeMinutes * 60L * 1000L : 24L * 60L * 60L * 1000L);
        return endMillis < System.currentTimeMillis();
    }

    public String getFormattedBookingDate() {
        if (bookingDateEpoch <= 0) return "";
        LocalDateTime dt = Instant.ofEpochMilli(bookingDateEpoch)
                .atZone(ZoneId.systemDefault())
                .toLocalDateTime();
        return dt.format(DateTimeFormatter.ofPattern("MMM d, yyyy"));
    }

    public String getFormattedTimeRange() {
        if (startTimeMinutes < 0 || endTimeMinutes < 0) return "";
        if (startTimeMinutes == 0 && endTimeMinutes == 0) return "";
        return formatMinutes(startTimeMinutes) + " - " + formatMinutes(endTimeMinutes);
    }

    public String getFormattedSchedule() {
        String date = getFormattedBookingDate();
        String time = getFormattedTimeRange();
        if (date.isEmpty()) return time;
        if (time.isEmpty()) return date;
        return date + " - " + time;
    }

    /** Converts to the lightweight RequestItem used by the organiser dashboard. */
    public RequestItem toRequestItem() {
        RequestItem.Status itemStatus;
        try {
            itemStatus = RequestItem.Status.valueOf(status != null ? status : "PENDING");
        } catch (IllegalArgumentException e) {
            itemStatus = RequestItem.Status.PENDING;
        }

        // date row   → booking date and time
        // venue row  → alternate venue (if any) — drives "Alt. Venue" display in adapter
        // rsvp/extra → capacity
        return new RequestItem(
                id,
                RequestItem.Type.VENUE,
                itemStatus,
                title != null ? title : "",
                getFormattedSchedule(),
                getApprovedVenue() != null ? getApprovedVenue() : "",
                getApprovedCapacity(), -1,
                null,
                null,
                hasAlternateVenue() ? alternateVenue : null,
                null
        );
    }

    private String formatMinutes(int totalMinutes) {
        int normalized = ((totalMinutes % (24 * 60)) + (24 * 60)) % (24 * 60);
        int hour = normalized / 60;
        int minute = normalized % 60;
        int displayHour = hour % 12 == 0 ? 12 : hour % 12;
        String amPm = hour < 12 ? "AM" : "PM";
        return String.format(java.util.Locale.getDefault(), "%d:%02d %s", displayHour, minute, amPm);
    }
}
