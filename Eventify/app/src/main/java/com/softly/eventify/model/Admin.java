package com.softly.eventify.model;

import com.softly.eventify.model.enums.Department;
import com.softly.eventify.model.enums.EventStatus;

import java.util.UUID;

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
        event.setStatus(EventStatus.ACTIVE);
    }

    /**
     * Rejects a pending event, cancelling it.
     *
     * @throws IllegalStateException if the event is not in PENDING status.
     */
    public void rejectEvent(Event event) {
        if (event.getStatus() != EventStatus.PENDING) {
            throw new IllegalStateException("Only pending events can be rejected.");
        }
        event.setStatus(EventStatus.CANCELLED);
    }

    /**
     * Marks an active event as finished.
     *
     * @throws IllegalStateException if the event is not ACTIVE.
     */
    public void finishEvent(Event event) {
        if (event.getStatus() != EventStatus.ACTIVE) {
            throw new IllegalStateException("Only active events can be marked as finished.");
        }
        event.setStatus(EventStatus.FINISHED);
    }
}
