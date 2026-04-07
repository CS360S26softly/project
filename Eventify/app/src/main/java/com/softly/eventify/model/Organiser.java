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

    public Organiser(String email, String username, String password, Department department) {
        this.id = UUID.randomUUID();
        this.email = email;
        this.username = username;
        this.password = password;
        this.department = department;
    }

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
}
