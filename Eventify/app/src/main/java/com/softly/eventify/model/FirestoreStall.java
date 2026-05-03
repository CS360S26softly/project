package com.softly.eventify.model;

import com.softly.eventify.model.RequestItem.Status;
import com.softly.eventify.model.RequestItem.Type;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

/**
 * Flat data class used for Firestore serialisation and deserialisation of stall bookings.
 * The no-arg constructor is required by the Firestore SDK.
 *
 * Date is stored as epoch milliseconds at midnight (local time) so client-side
 * "is this stall today?" checks work without a composite index.
 * Start/end times are stored as "HH:mm" strings (24-hour).
 */
public class FirestoreStall {

    private String id;
    private String stallName;
    private String description;
    private String organizationName;
    private long   dateEpoch;           // midnight of stall date, ms since epoch
    private String startTime;           // "HH:mm" 24-hour
    private String endTime;             // "HH:mm" 24-hour
    private String venue;
    private String pointOfContactEmail;
    private String organiserUid;
    private String organiserEmail;
    private String organiserName;
    private String status;             // PENDING | APPROVED | REJECTED | CANCELLED
    private String department;         // CCA | CES | CSO
    private long   createdAt;
    private String delegateStudentUid;
    private String delegateStudentName;

    /** Required no-arg constructor for Firestore SDK. */
    public FirestoreStall() {}

    // ── Getters ───────────────────────────────────────────────────────────────

    public String getId()                   { return id; }
    public String getStallName()            { return stallName; }
    public String getDescription()          { return description; }
    public String getOrganizationName()     { return organizationName; }
    public long   getDateEpoch()            { return dateEpoch; }
    public String getStartTime()            { return startTime; }
    public String getEndTime()              { return endTime; }
    public String getVenue()                { return venue; }
    public String getPointOfContactEmail()  { return pointOfContactEmail; }
    public String getOrganiserUid()         { return organiserUid; }
    public String getOrganiserEmail()       { return organiserEmail; }
    public String getOrganiserName()        { return organiserName; }
    public String getStatus()               { return status; }
    public String getDepartment()           { return department; }
    public long   getCreatedAt()            { return createdAt; }
    public String getDelegateStudentUid()   { return delegateStudentUid; }
    public String getDelegateStudentName()  { return delegateStudentName; }

    // ── Setters ───────────────────────────────────────────────────────────────

    public void setId(String id)                                   { this.id = id; }
    public void setStallName(String stallName)                     { this.stallName = stallName; }
    public void setDescription(String description)                 { this.description = description; }
    public void setOrganizationName(String organizationName)       { this.organizationName = organizationName; }
    public void setDateEpoch(long dateEpoch)                       { this.dateEpoch = dateEpoch; }
    public void setStartTime(String startTime)                     { this.startTime = startTime; }
    public void setEndTime(String endTime)                         { this.endTime = endTime; }
    public void setVenue(String venue)                             { this.venue = venue; }
    public void setPointOfContactEmail(String pointOfContactEmail) { this.pointOfContactEmail = pointOfContactEmail; }
    public void setOrganiserUid(String organiserUid)               { this.organiserUid = organiserUid; }
    public void setOrganiserEmail(String organiserEmail)           { this.organiserEmail = organiserEmail; }
    public void setOrganiserName(String organiserName)             { this.organiserName = organiserName; }
    public void setStatus(String status)                           { this.status = status; }
    public void setDepartment(String department)                   { this.department = department; }
    public void setCreatedAt(long createdAt)                       { this.createdAt = createdAt; }
    public void setDelegateStudentUid(String v)                    { this.delegateStudentUid = v; }
    public void setDelegateStudentName(String v)                   { this.delegateStudentName = v; }

    // ── Helpers ───────────────────────────────────────────────────────────────

    /** True if the stall's date has passed. */
    public boolean isDatePassed() {
        if (dateEpoch <= 0) return false;
        long endOfStallDay = dateEpoch + (24L * 60L * 60L * 1000L);
        return endOfStallDay < System.currentTimeMillis();
    }

    /** True if this stall's date is today in the device's local timezone. */
    public boolean isTodayStall() {
        if (dateEpoch <= 0) return false;
        LocalDate stallDate = Instant.ofEpochMilli(dateEpoch)
                .atZone(ZoneId.systemDefault()).toLocalDate();
        return stallDate.equals(LocalDate.now(ZoneId.systemDefault()));
    }

    /** Formatted date string, e.g. "Apr 15, 2026". */
    public String getFormattedDate() {
        if (dateEpoch <= 0) return "";
        LocalDateTime dt = Instant.ofEpochMilli(dateEpoch)
                .atZone(ZoneId.systemDefault()).toLocalDateTime();
        return dt.format(DateTimeFormatter.ofPattern("MMM d, yyyy"));
    }

    /**
     * Formats a "HH:mm" 24-hour time string to "hh:mm AM/PM".
     * Returns the original string if parsing fails.
     */
    public static String formatTime(String time24) {
        if (time24 == null || !time24.contains(":")) return time24 != null ? time24 : "";
        try {
            String[] parts = time24.split(":");
            int hour   = Integer.parseInt(parts[0]);
            int minute = Integer.parseInt(parts[1]);
            String amPm = hour >= 12 ? "PM" : "AM";
            int h12 = hour % 12 == 0 ? 12 : hour % 12;
            return String.format("%02d:%02d %s", h12, minute, amPm);
        } catch (NumberFormatException e) {
            return time24;
        }
    }

    /** Returns formatted hours range, e.g. "10:00 AM - 04:00 PM". */
    public String getFormattedHours() {
        return formatTime(startTime) + " - " + formatTime(endTime);
    }

    /** True if this stall belongs in the "current" tab (PENDING or APPROVED). */
    public boolean isCurrentStall() {
        if (status == null) return true;
        switch (status) {
            case "REJECTED":
            case "CANCELLED":
                return false;
            default:
                return true;
        }
    }

    /** Converts this stall to the lightweight RequestItem used by the organiser dashboard adapter. */
    public RequestItem toRequestItem() {
        Status itemStatus;
        try {
            itemStatus = Status.valueOf(status != null ? status : "PENDING");
        } catch (IllegalArgumentException e) {
            itemStatus = Status.PENDING;
        }
        String displayDate = getFormattedDate();
        if (startTime != null && !startTime.isEmpty()) {
            displayDate += "  " + formatTime(startTime);
        }
        return new RequestItem(
                id,
                Type.STALL,
                itemStatus,
                stallName   != null ? stallName : "",
                displayDate,
                venue       != null ? venue     : "",
                0,
                0,
                null,
                null,
                null,
                null
        );
    }

    /** Converts a LocalDateTime to epoch milliseconds using the system default timezone. */
    public static long toEpochMillis(LocalDateTime ldt) {
        return ldt.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli();
    }
}
