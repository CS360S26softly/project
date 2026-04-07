package com.softly.eventify.model;

import com.softly.eventify.model.enums.Category;
import com.softly.eventify.model.enums.Department;
import com.softly.eventify.model.enums.EventStatus;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

/**
 * Core domain model for a campus event, constructed via the Builder pattern.
 * Manages sign-ups, attendance marking, reviews, and recalculates the average rating in-memory.
 * Outstanding issue: this model is not persisted directly — use {@link FirestoreEvent} for Firestore I/O.
 */
public class Event {

    private final UUID id;
    private String title;
    private String description;
    private String venue;
    private LocalDateTime date;
    private int capacity;
    private Category category;
    private Department department;
    private String imageUrl;
    private String pointOfContactEmail;
    private LocalDateTime firstNotificationReminder;
    private LocalDateTime secondNotificationReminder;
    private EventStatus status;
    private float rating;

    private final Organiser organiser;
    private final List<Student> signups          = new ArrayList<>();
    private final List<Student> presentAttendees = new ArrayList<>();
    private final List<Review>  reviews          = new ArrayList<>();

    private Event(Builder builder) {
        this.id = UUID.randomUUID();
        this.title = builder.title;
        this.description = builder.description;
        this.venue = builder.venue;
        this.date = builder.date;
        this.capacity = builder.capacity;
        this.category = builder.category;
        this.department = builder.department;
        this.imageUrl = builder.imageUrl;
        this.pointOfContactEmail = builder.pointOfContactEmail;
        this.firstNotificationReminder = builder.firstNotificationReminder;
        this.secondNotificationReminder = builder.secondNotificationReminder;
        this.organiser = builder.organiser;
        this.status = EventStatus.PENDING;
        this.rating = 0f;
    }

    // ── Getters ──────────────────────────────────────────────────────────────

    public UUID getId() { return id; }
    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public String getVenue() { return venue; }
    public LocalDateTime getDate() { return date; }
    public int getCapacity() { return capacity; }
    public Category getCategory() { return category; }
    public Department getDepartment() { return department; }
    public String getImageUrl() { return imageUrl; }
    public String getPointOfContactEmail() { return pointOfContactEmail; }
    public LocalDateTime getFirstNotificationReminder() { return firstNotificationReminder; }
    public LocalDateTime getSecondNotificationReminder() { return secondNotificationReminder; }
    public EventStatus getStatus() { return status; }
    public float getRating() { return rating; }
    public Organiser getOrganiser() { return organiser; }
    public List<Student> getSignups()          { return Collections.unmodifiableList(signups); }
    public List<Student> getPresentAttendees() { return Collections.unmodifiableList(presentAttendees); }
    public List<Review>  getReviews()          { return Collections.unmodifiableList(reviews); }

    // ── Setters ──────────────────────────────────────────────────────────────

    public void setTitle(String title) { this.title = title; }
    public void setDescription(String description) { this.description = description; }
    public void setVenue(String venue) { this.venue = venue; }
    public void setDate(LocalDateTime date) { this.date = date; }
    public void setCapacity(int capacity) { this.capacity = capacity; }
    public void setCategory(Category category) { this.category = category; }
    public void setDepartment(Department department) { this.department = department; }
    public void setImageUrl(String imageUrl) { this.imageUrl = imageUrl; }
    public void setPointOfContactEmail(String email) { this.pointOfContactEmail = email; }
    public void setFirstNotificationReminder(LocalDateTime dt) { this.firstNotificationReminder = dt; }
    public void setSecondNotificationReminder(LocalDateTime dt) { this.secondNotificationReminder = dt; }
    public void setStatus(EventStatus status) { this.status = status; }

    // ── Capacity helpers ─────────────────────────────────────────────────────

    public int getAvailableSpots() {
        return capacity - signups.size();
    }

    public boolean isAtCapacity() {
        return signups.size() >= capacity;
    }

    // ── Sign-up management ───────────────────────────────────────────────────

    /**
     * Registers a student for this event.
     *
     * @throws IllegalStateException if the event is at capacity or not ACTIVE.
     */
    public void addSignup(Student student) {
        if (status != EventStatus.APPROVED) {
            throw new IllegalStateException("Sign-ups are only open for approved events.");
        }
        if (isAtCapacity()) {
            throw new IllegalStateException("Event is at full capacity.");
        }
        if (!signups.contains(student)) {
            signups.add(student);
        }
    }

    public void removeSignup(Student student) {
        signups.remove(student);
    }

    public boolean isSignedUp(Student student) {
        return signups.contains(student);
    }

    // ── Attendance ───────────────────────────────────────────────────────────

    /**
     * Marks a signed-up student as physically present.
     *
     * @throws IllegalArgumentException if the student is not signed up.
     */
    public void markAttendance(Student student) {
        if (!signups.contains(student)) {
            throw new IllegalArgumentException("Student is not signed up for this event.");
        }
        if (!presentAttendees.contains(student)) {
            presentAttendees.add(student);
        }
    }

    // ── Reviews ──────────────────────────────────────────────────────────────

    /**
     * Adds a review from an attendee and recalculates the average rating.
     *
     * @throws IllegalArgumentException if the student did not attend.
     */
    public void addReview(Review review) {
        if (!presentAttendees.contains(review.getStudent())) {
            throw new IllegalArgumentException("Only attendees may leave a review.");
        }
        reviews.add(review);
        recalculateRating();
    }

    private void recalculateRating() {
        if (reviews.isEmpty()) { rating = 0f; return; }
        float sum = 0f;
        for (Review r : reviews) sum += r.getRating();
        rating = sum / reviews.size();
    }

    // ── Builder ──────────────────────────────────────────────────────────────

    public static class Builder {
        private final String title;
        private final LocalDateTime date;
        private final Organiser organiser;

        private String description;
        private String venue;
        private int capacity;
        private Category category;
        private Department department;
        private String imageUrl;
        private String pointOfContactEmail;
        private LocalDateTime firstNotificationReminder;
        private LocalDateTime secondNotificationReminder;

        public Builder(String title, LocalDateTime date, Organiser organiser) {
            this.title = title;
            this.date = date;
            this.organiser = organiser;
        }

        public Builder description(String val)               { this.description = val; return this; }
        public Builder venue(String val)                     { this.venue = val; return this; }
        public Builder capacity(int val)                     { this.capacity = val; return this; }
        public Builder category(Category val)                { this.category = val; return this; }
        public Builder department(Department val)            { this.department = val; return this; }
        public Builder imageUrl(String val)                  { this.imageUrl = val; return this; }
        public Builder pointOfContactEmail(String val)       { this.pointOfContactEmail = val; return this; }
        public Builder firstNotificationReminder(LocalDateTime val)  { this.firstNotificationReminder = val; return this; }
        public Builder secondNotificationReminder(LocalDateTime val) { this.secondNotificationReminder = val; return this; }

        public Event build() { return new Event(this); }
    }
}
