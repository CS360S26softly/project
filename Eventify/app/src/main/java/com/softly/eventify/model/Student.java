package com.softly.eventify.model;

import com.softly.eventify.model.enums.Category;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

public class Student {

    private final UUID id;
    private String email;
    private String imageUrl;
    private String username;
    private String password; // stored as hash
    private final List<Category> interests = new ArrayList<>();
    private final List<Event> likedEvents = new ArrayList<>();

    public Student(String email, String username, String password) {
        this.id = UUID.randomUUID();
        this.email = email;
        this.username = username;
        this.password = password;
    }

    // ── Getters / Setters ────────────────────────────────────────────────────

    public UUID getId() { return id; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getImageUrl() { return imageUrl; }
    public void setImageUrl(String imageUrl) { this.imageUrl = imageUrl; }

    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }

    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }

    public List<Category> getInterests() { return Collections.unmodifiableList(interests); }
    public List<Event> getLikedEvents()  { return Collections.unmodifiableList(likedEvents); }

    // ── Interests ────────────────────────────────────────────────────────────

    public void addInterest(Category category) {
        if (!interests.contains(category)) {
            interests.add(category);
        }
    }

    public void removeInterest(Category category) {
        interests.remove(category);
    }

    public boolean hasInterest(Category category) {
        return interests.contains(category);
    }

    // ── Liked events ─────────────────────────────────────────────────────────

    public void likeEvent(Event event) {
        if (!likedEvents.contains(event)) {
            likedEvents.add(event);
        }
    }

    public void unlikeEvent(Event event) {
        likedEvents.remove(event);
    }

    public boolean hasLiked(Event event) {
        return likedEvents.contains(event);
    }
}
