package com.softly.eventify.model;

import com.softly.eventify.model.enums.Department;

import java.util.UUID;

/**
 * Domain model representing an event organiser account.
 * Stores credentials and profile data; Firebase Auth handles authentication at runtime.
 */
public class Organiser {

    private final UUID id;
    private String email;
    private String imageUrl;
    private String password;
    private String username;
    private Department department;

    /**
     * Creates an organiser domain object.
     *
     * @param email organiser email address
     * @param username organiser display name
     * @param password credential payload (hashed in production)
     * @param department organiser department
     */
    public Organiser(String email, String username, String password, Department department) {
        this.id = UUID.randomUUID();
        this.email = email;
        this.username = username;
        this.password = password;
        this.department = department;
    }

    /** @return unique domain id. */
    public UUID getId() { return id; }

    /** @return organiser email. */
    public String getEmail() { return email; }
    /** @param email organiser email. */
    public void setEmail(String email) { this.email = email; }

    /** @return profile image URL or null. */
    public String getImageUrl() { return imageUrl; }
    /** @param imageUrl profile image URL or null. */
    public void setImageUrl(String imageUrl) { this.imageUrl = imageUrl; }

    /** @return organiser password payload. */
    public String getPassword() { return password; }
    /** @param password organiser password payload. */
    public void setPassword(String password) { this.password = password; }

    /** @return organiser username. */
    public String getUsername() { return username; }
    /** @param username organiser username. */
    public void setUsername(String username) { this.username = username; }

    /** @return organiser department. */
    public Department getDepartment() { return department; }
    /** @param department organiser department. */
    public void setDepartment(Department department) { this.department = department; }
}
