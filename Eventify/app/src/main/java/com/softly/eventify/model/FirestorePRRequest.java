package com.softly.eventify.model;

import java.util.ArrayList;
import java.util.List;

/**
 * Firestore serialization model for a PR (Purchase Request) document in the "pr_requests" collection.
 */
public class FirestorePRRequest {

    // ── Nested item model ─────────────────────────────────────────────────────

    /**
     * A single line-item in a PR request — an item/service description and its cost.
     * Must have a no-arg constructor for Firestore deserialization.
     */
    public static class PRItem {
        private String name;
        private double amount;

        public PRItem() {}

        public PRItem(String name, double amount) {
            this.name   = name;
            this.amount = amount;
        }

        public String getName()           { return name; }
        public double getAmount()         { return amount; }
        public void setName(String name)  { this.name = name; }
        public void setAmount(double amt) { this.amount = amt; }

        /** Formatted amount string for display. */
        public String getFormattedAmount() {
            return amount == (long) amount
                    ? "PKR " + (long) amount
                    : String.format("PKR %.2f", amount);
        }
    }

    // ── Document fields ───────────────────────────────────────────────────────

    private String       id;                  // Firestore document ID (set after fetch)
    private String       purpose;             // "For" field — what the PR is for
    private List<PRItem> requestedItems;      // Ordered list of {name, amount} items
    private double       amount;              // Computed total of all item amounts (for card display)
    private String       vendorName;          // Vendor / supplier name
    private String       pointOfContactEmail;
    private String       linkedEventId;       // Firestore event doc ID, or "" for General
    private String       linkedEventTitle;    // Human-readable event title, or "General"
    private String       status;              // PENDING | APPROVED | REJECTED
    private String       prNumber;            // Admin-assigned PR number (set on approval)
    private String       department;          // CCA | CES | CSO
    private String       organiserUid;
    private String       organiserEmail;
    private String       organiserName;
    private long         createdAt;           // epoch ms
    private String       delegateStudentUid;
    private String       delegateStudentName;

    // Required no-arg constructor for Firestore deserialization
    public FirestorePRRequest() {}

    // ── Getters ───────────────────────────────────────────────────────────────

    public String       getId()                  { return id; }
    public String       getPurpose()             { return purpose; }
    public List<PRItem> getRequestedItems()      { return requestedItems; }
    public double       getAmount()              { return amount; }
    public String       getVendorName()          { return vendorName; }
    public String       getPointOfContactEmail() { return pointOfContactEmail; }
    public String       getLinkedEventId()       { return linkedEventId; }
    public String       getLinkedEventTitle()    { return linkedEventTitle; }
    public String       getStatus()              { return status; }
    public String       getPrNumber()            { return prNumber; }
    public String       getDepartment()          { return department; }
    public String       getOrganiserUid()        { return organiserUid; }
    public String       getOrganiserEmail()      { return organiserEmail; }
    public String       getOrganiserName()       { return organiserName; }
    public long         getCreatedAt()           { return createdAt; }
    public String       getDelegateStudentUid()  { return delegateStudentUid; }
    public String       getDelegateStudentName() { return delegateStudentName; }

    // ── Setters ───────────────────────────────────────────────────────────────

    public void setId(String id)                              { this.id = id; }
    public void setPurpose(String purpose)                    { this.purpose = purpose; }
    public void setRequestedItems(List<PRItem> items)         { this.requestedItems = items; }
    public void setAmount(double amount)                      { this.amount = amount; }
    public void setVendorName(String vendorName)              { this.vendorName = vendorName; }
    public void setPointOfContactEmail(String email)          { this.pointOfContactEmail = email; }
    public void setLinkedEventId(String linkedEventId)        { this.linkedEventId = linkedEventId; }
    public void setLinkedEventTitle(String linkedEventTitle)  { this.linkedEventTitle = linkedEventTitle; }
    public void setStatus(String status)                      { this.status = status; }
    public void setPrNumber(String prNumber)                  { this.prNumber = prNumber; }
    public void setDepartment(String department)              { this.department = department; }
    public void setOrganiserUid(String organiserUid)          { this.organiserUid = organiserUid; }
    public void setOrganiserEmail(String organiserEmail)      { this.organiserEmail = organiserEmail; }
    public void setOrganiserName(String organiserName)        { this.organiserName = organiserName; }
    public void setCreatedAt(long createdAt)                  { this.createdAt = createdAt; }
    public void setDelegateStudentUid(String v)               { this.delegateStudentUid = v; }
    public void setDelegateStudentName(String v)              { this.delegateStudentName = v; }

    // ── Helpers ───────────────────────────────────────────────────────────────

    /** Formatted total amount string for card display. */
    public String getFormattedAmount() {
        return amount == (long) amount
                ? "PKR " + (long) amount
                : String.format("PKR %.2f", amount);
    }

    /**
     * Returns requested items formatted as a bulleted list with per-item amounts,
     * e.g. "• Projector rental — PKR 5000\n• Cables — PKR 500"
     */
    public String getRequestedItemsForDisplay() {
        if (requestedItems == null || requestedItems.isEmpty()) return "—";
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < requestedItems.size(); i++) {
            if (i > 0) sb.append("\n");
            PRItem item = requestedItems.get(i);
            sb.append("• ").append(item.getName() != null ? item.getName() : "");
            if (item.getAmount() > 0) {
                sb.append("  —  ").append(item.getFormattedAmount());
            }
        }
        return sb.toString();
    }

    /** Converts this PR request to the lightweight RequestItem used by the organiser dashboard. */
    public RequestItem toRequestItem() {
        RequestItem.Status itemStatus;
        try {
            itemStatus = RequestItem.Status.valueOf(status != null ? status : "PENDING");
        } catch (IllegalArgumentException e) {
            itemStatus = RequestItem.Status.PENDING;
        }
        return new RequestItem(
                id,
                RequestItem.Type.PR,
                itemStatus,
                purpose != null ? purpose : "",
                getFormattedAmount(),            // shown as "date" row — displays total amount
                getLinkedEventDisplayTitle(),    // shown as "venue" row — displays linked event
                -1, -1,                          // signups/capacity unused for PRs
                null,                            // no image for PR cards
                prNumber,                        // shown as PR# row when approved
                null,
                null
        );
    }

    /** Returns true if this PR is linked to a specific event (not General). */
    public boolean hasLinkedEvent() {
        return linkedEventId != null && !linkedEventId.isEmpty();
    }

    /** Returns the display label for the linked event, defaulting to "General". */
    public String getLinkedEventDisplayTitle() {
        return (linkedEventTitle != null && !linkedEventTitle.isEmpty()) ? linkedEventTitle : "General";
    }
}
