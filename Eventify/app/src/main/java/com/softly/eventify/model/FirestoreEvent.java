package com.softly.eventify.model;

import com.softly.eventify.model.RequestItem.Status;
import com.softly.eventify.model.RequestItem.Type;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

/**
 * Flat data class used for Firestore serialisation and deserialisation.
 * The no-arg constructor is required by the Firestore SDK.
 *
 * Dates are stored as epoch milliseconds (long) to avoid Timestamp import complexity
 * and to remain compatible with the existing LocalDateTime usage elsewhere.
 */
public class FirestoreEvent implements java.io.Serializable {

    private String  id;
    private String  title;
    private String  description;
    private String  venue;
    private long    dateEpoch;           // ms since epoch
    private long    endDateEpoch;        // ms since epoch
    private int     capacity;
    private String  category;            // enum name, e.g. "TECHNOLOGY"
    private String  department;          // enum name, e.g. "CCA"
    private String  status;             // enum name, e.g. "PENDING"
    private String  imageUrl;
    private String  pointOfContactEmail;
    private double  rating;
    private int     signupsCount;
    private int     attendeeCount;
    private String  organiserUid;
    private String  organiserEmail;
    private String  organiserName;
    private long    firstReminderEpoch;
    private long    secondReminderEpoch;
    private int     remindersSent;
    private long    createdAt;
    private String  delegateStudentUid;
    private String  delegateStudentName;

    /** Required no-arg constructor for Firestore SDK. */
    public FirestoreEvent() {}

    // ── Getters ──────────────────────────────────────────────────────────────

    public String getId()                   { return id; }
    public String getTitle()                { return title; }
    public String getDescription()          { return description; }
    public String getVenue()                { return venue; }
    public long   getDateEpoch()            { return dateEpoch; }
    public long   getEndDateEpoch()         { return endDateEpoch; }
    public int    getCapacity()             { return capacity; }
    public String getCategory()             { return category; }
    public String getDepartment()           { return department; }
    public String getStatus()               { return status; }
    public String getImageUrl()             { return imageUrl; }
    public String getPointOfContactEmail()  { return pointOfContactEmail; }
    public double getRating()               { return rating; }
    public int    getSignupsCount()         { return signupsCount; }
    public int    getAttendeeCount()        { return attendeeCount; }
    public String getOrganiserUid()         { return organiserUid; }
    public String getOrganiserEmail()       { return organiserEmail; }
    public String getOrganiserName()        { return organiserName; }
    public long   getFirstReminderEpoch()   { return firstReminderEpoch; }
    public long   getSecondReminderEpoch()  { return secondReminderEpoch; }
    public int    getRemindersSent()        { return remindersSent; }
    public long   getCreatedAt()              { return createdAt; }
    public String getDelegateStudentUid()   { return delegateStudentUid; }
    public String getDelegateStudentName()  { return delegateStudentName; }

    // ── Setters ──────────────────────────────────────────────────────────────

    public void setId(String id)                                   { this.id = id; }
    public void setTitle(String title)                             { this.title = title; }
    public void setDescription(String description)                 { this.description = description; }
    public void setVenue(String venue)                             { this.venue = venue; }
    public void setDateEpoch(long dateEpoch)                       { this.dateEpoch = dateEpoch; }
    public void setEndDateEpoch(long endDateEpoch)                 { this.endDateEpoch = endDateEpoch; }
    public void setCapacity(int capacity)                          { this.capacity = capacity; }
    public void setCategory(String category)                       { this.category = category; }
    public void setDepartment(String department)                   { this.department = department; }
    public void setStatus(String status)                           { this.status = status; }
    public void setImageUrl(String imageUrl)                       { this.imageUrl = imageUrl; }
    public void setPointOfContactEmail(String pointOfContactEmail) { this.pointOfContactEmail = pointOfContactEmail; }
    public void setRating(double rating)                           { this.rating = rating; }
    public void setSignupsCount(int signupsCount)                  { this.signupsCount = signupsCount; }
    public void setAttendeeCount(int attendeeCount)                { this.attendeeCount = attendeeCount; }
    public void setOrganiserUid(String organiserUid)               { this.organiserUid = organiserUid; }
    public void setOrganiserEmail(String organiserEmail)           { this.organiserEmail = organiserEmail; }
    public void setOrganiserName(String organiserName)             { this.organiserName = organiserName; }
    public void setFirstReminderEpoch(long firstReminderEpoch)     { this.firstReminderEpoch = firstReminderEpoch; }
    public void setSecondReminderEpoch(long secondReminderEpoch)   { this.secondReminderEpoch = secondReminderEpoch; }
    public void setRemindersSent(int remindersSent)                { this.remindersSent = remindersSent; }
    public void setCreatedAt(long createdAt)                       { this.createdAt = createdAt; }
    public void setDelegateStudentUid(String v)                    { this.delegateStudentUid = v; }
    public void setDelegateStudentName(String v)                   { this.delegateStudentName = v; }

    // ── Helpers ───────────────────────────────────────────────────────────────

    /** True if the event's date is in the past. */
    public boolean isDatePassed() {
        long checkEpoch = endDateEpoch > 0 ? endDateEpoch : dateEpoch;
        return checkEpoch > 0 && checkEpoch < System.currentTimeMillis();
    }

    /** True if this event belongs in the "current" tab (still active/pending). */
    public boolean isCurrentEvent() {
        if (status == null) return true;
        switch (status) {
            case "COMPLETED":
            case "REJECTED":
            case "CANCELLED":
                return false;
            default:
                return true;
        }
    }

    /** Formatted date string for display, e.g. "Apr 15, 2026". */
    public String getFormattedDate() {
        if (dateEpoch <= 0) return "";
        LocalDateTime startDt = Instant.ofEpochMilli(dateEpoch)
                .atZone(ZoneId.systemDefault())
                .toLocalDateTime();
        String startStr = startDt.format(DateTimeFormatter.ofPattern("MMM d, yyyy  hh:mm a"));
        
        if (endDateEpoch > dateEpoch) {
            LocalDateTime endDt = Instant.ofEpochMilli(endDateEpoch)
                    .atZone(ZoneId.systemDefault())
                    .toLocalDateTime();
            if (startDt.toLocalDate().isEqual(endDt.toLocalDate())) {
                return startDt.format(DateTimeFormatter.ofPattern("MMM d, yyyy  hh:mm a")) + " - " + endDt.format(DateTimeFormatter.ofPattern("hh:mm a"));
            } else {
                return startStr + " - " + endDt.format(DateTimeFormatter.ofPattern("MMM d, yyyy  hh:mm a"));
            }
        }
        return startStr;
    }

    /** Formatted short date string for display, e.g. "Apr 15, 2026". */
    public String getFormattedDateShort() {
        if (dateEpoch <= 0) return "";
        LocalDateTime startDt = Instant.ofEpochMilli(dateEpoch)
                .atZone(ZoneId.systemDefault())
                .toLocalDateTime();
        String startStr = startDt.format(DateTimeFormatter.ofPattern("MMM d, yyyy"));

        if (endDateEpoch > dateEpoch) {
            LocalDateTime endDt = Instant.ofEpochMilli(endDateEpoch)
                    .atZone(ZoneId.systemDefault())
                    .toLocalDateTime();
            if (!startDt.toLocalDate().isEqual(endDt.toLocalDate())) {
                return startStr + " - " + endDt.format(DateTimeFormatter.ofPattern("MMM d, yyyy"));
            }
        }
        return startStr;
    }

    /** Converts this Firestore event to the lightweight RequestItem used by the dashboard adapter. */
    public RequestItem toRequestItem() {
        Status itemStatus;
        try {
            itemStatus = Status.valueOf(status != null ? status : "PENDING");
        } catch (IllegalArgumentException e) {
            itemStatus = Status.PENDING;
        }
        return new RequestItem(
                id,
                Type.EVENT,
                itemStatus,
                title != null ? title : "",
                getFormattedDateShort(),
                venue != null ? venue : "",
                signupsCount,
                capacity,
                imageUrl,
                null,
                null,
                category != null ? formatEnum(category) : null
        );
    }

    private String formatEnum(String e) {
        if (e == null) return "";
        String s = e.toLowerCase().replace('_', ' ');
        return s.substring(0, 1).toUpperCase() + s.substring(1);
    }

    /** Converts a LocalDateTime to epoch milliseconds using the system default timezone. */
    public static long toEpochMillis(LocalDateTime ldt) {
        return ldt.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli();
    }

    /** Converts epoch milliseconds back to a LocalDateTime using the system default timezone. */
    public static LocalDateTime fromEpochMillis(long epochMillis) {
        return Instant.ofEpochMilli(epochMillis)
                .atZone(ZoneId.systemDefault())
                .toLocalDateTime();
    }
}
