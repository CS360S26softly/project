package com.softly.eventify.model;

import java.util.UUID;

/**
 * Domain model for a student's post-event review.
 * Enforces a 1–5 star rating at construction time and on update.
 */
public class Review {

    private final UUID id;
    private final Student student;
    private String review;
    private int rating; // 1–5

    /**
     * @param student the student submitting the review
     * @param review  text body of the review
     * @param rating  star rating, must be between 1 and 5 inclusive
     * @throws IllegalArgumentException if rating is out of range
     */
    public Review(Student student, String review, int rating) {
        if (rating < 1 || rating > 5) {
            throw new IllegalArgumentException("Rating must be between 1 and 5.");
        }
        this.id = UUID.randomUUID();
        this.student = student;
        this.review = review;
        this.rating = rating;
    }

    /** @return unique review id. */
    public UUID getId() { return id; }
    /** @return student who authored this review. */
    public Student getStudent() { return student; }

    /** @return textual review body. */
    public String getReview() { return review; }
    /** @param review textual review body. */
    public void setReview(String review) { this.review = review; }

    /** @return star rating in the range 1..5. */
    public int getRating() { return rating; }
    /** @throws IllegalArgumentException if rating is out of the 1–5 range */
    public void setRating(int rating) {
        if (rating < 1 || rating > 5) {
            throw new IllegalArgumentException("Rating must be between 1 and 5.");
        }
        this.rating = rating;
    }
}
