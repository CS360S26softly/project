package com.softly.eventify.model;

import com.softly.eventify.model.enums.Category;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

/**
 * Domain model representing a student user account.
 * Manages the student's event interests and liked events in-memory.
 * Outstanding issue: password field is not hashed; hashing must be applied before any persistence.
 */
public class Student {

    private final UUID id;
    private String email;
    private String imageUrl;
    private String username;
    private String password; // stored as hash
    private final List<Category> interests = new ArrayList<>();
    private final List<Event> likedEvents = new ArrayList<>();

    /**
     * Creates a student domain object.
     *
     * @param email student email
     * @param username student display name
     * @param password credential payload (hashed in production)
     */
    public Student(String email, String username, String password) {
        this.id = UUID.randomUUID();
        this.email = email;
        this.username = username;
        this.password = password;
    }

    // ── Getters / Setters ────────────────────────────────────────────────────

    /** @return unique domain id. */
    public UUID getId() { return id; }

    /** @return student email. */
    public String getEmail() { return email; }
    /** @param email student email. */
    public void setEmail(String email) { this.email = email; }

    /** @return profile image URL or null. */
    public String getImageUrl() { return imageUrl; }
    /** @param imageUrl profile image URL or null. */
    public void setImageUrl(String imageUrl) { this.imageUrl = imageUrl; }

    /** @return student username. */
    public String getUsername() { return username; }
    /** @param username student username. */
    public void setUsername(String username) { this.username = username; }

    /** @return password payload for this student object. */
    public String getPassword() { return password; }
    /** @param password password payload for this student object. */
    public void setPassword(String password) { this.password = password; }

    /** @return unmodifiable view of selected interest categories. */
    public List<Category> getInterests() { return Collections.unmodifiableList(interests); }
    /** @return unmodifiable view of events liked by the student. */
    public List<Event> getLikedEvents()  { return Collections.unmodifiableList(likedEvents); }

    // ── Interests ────────────────────────────────────────────────────────────

    /** Adds {@code category} to this student's interests if not already present. */
    public void addInterest(Category category) {
        if (!interests.contains(category)) {
            interests.add(category);
        }
    }

    /** Removes {@code category} from this student's interests; no-op if absent. */
    public void removeInterest(Category category) {
        interests.remove(category);
    }

    /** Returns {@code true} if the student has selected {@code category} as an interest. */
    public boolean hasInterest(Category category) {
        return interests.contains(category);
    }

    // ── Liked events ─────────────────────────────────────────────────────────

    /** Adds {@code event} to the liked list if not already present. */
    public void likeEvent(Event event) {
        if (!likedEvents.contains(event)) {
            likedEvents.add(event);
        }
    }

    /** Removes {@code event} from the liked list; no-op if absent. */
    public void unlikeEvent(Event event) {
        likedEvents.remove(event);
    }

    /** Returns {@code true} if the student has liked {@code event}. */
    public boolean hasLiked(Event event) {
        return likedEvents.contains(event);
    }
}
