package com.softly.eventify.model;

import java.util.UUID;

public class Review {

    private final UUID id;
    private final Student student;
    private String review;
    private int rating; // 1–5

    public Review(Student student, String review, int rating) {
        if (rating < 1 || rating > 5) {
            throw new IllegalArgumentException("Rating must be between 1 and 5.");
        }
        this.id = UUID.randomUUID();
        this.student = student;
        this.review = review;
        this.rating = rating;
    }

    public UUID getId() { return id; }
    public Student getStudent() { return student; }

    public String getReview() { return review; }
    public void setReview(String review) { this.review = review; }

    public int getRating() { return rating; }
    public void setRating(int rating) {
        if (rating < 1 || rating > 5) {
            throw new IllegalArgumentException("Rating must be between 1 and 5.");
        }
        this.rating = rating;
    }
}
