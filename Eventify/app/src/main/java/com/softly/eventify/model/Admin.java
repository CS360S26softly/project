package com.softly.eventify.model;

import com.softly.eventify.model.enums.Department;
import com.softly.eventify.model.enums.EventStatus;

import java.util.UUID;

/**
 * Domain model representing an admin account with event-moderation capabilities.
 * Exposes approve/reject/finish actions, each guarded by EventStatus preconditions.
 */
public class Admin {

    private final UUID id;
    private String email;
    private String imageUrl;
    private String password;
    private String username;
    private Department department;

    public Admin(String email, String username, String password, Department department) {
        this.id = UUID.randomUUID();
        this.email = email;
        this.username = username;
        this.password = password;
        this.department = department;
    }

    // ── Getters / Setters ────────────────────────────────────────────────────

    public UUID getId() { return id; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getImageUrl() { return imageUrl; }
    public void setImageUrl(String imageUrl) { this.imageUrl = imageUrl; }

    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }

    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }

    public Department getDepartment() { return department; }
    public void setDepartment(Department department) { this.department = department; }

    // ── Event moderation ─────────────────────────────────────────────────────

    /**
     * Approves a pending event, making it live for students.
     *
     * @throws IllegalStateException if the event is not in PENDING status.
     */
    public void approveEvent(Event event) {
        if (event.getStatus() != EventStatus.PENDING) {
            throw new IllegalStateException("Only pending events can be approved.");
        }
        event.setStatus(EventStatus.APPROVED);
    }

    /**
     * Rejects a pending event.
     *
     * @throws IllegalStateException if the event is not in PENDING status.
     */
    public void rejectEvent(Event event) {
        if (event.getStatus() != EventStatus.PENDING) {
            throw new IllegalStateException("Only pending events can be rejected.");
        }
        event.setStatus(EventStatus.REJECTED);
    }

    /**
     * Marks an approved event as completed.
     *
     * @throws IllegalStateException if the event is not APPROVED.
     */
    public void finishEvent(Event event) {
        if (event.getStatus() != EventStatus.APPROVED) {
            throw new IllegalStateException("Only approved events can be marked as completed.");
        }
        event.setStatus(EventStatus.COMPLETED);
    }
}
