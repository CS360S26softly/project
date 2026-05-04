package com.softly.eventify.model;

/** Firestore POJO for a review stored under events/{eventId}/reviews/{reviewId}. */
public class FirestoreReview {

    private String id;
    private String studentId;
    private String studentName;
    private String studentEmail;
    private int rating;
    private String comment;
    private long timestamp;

    /** Required no-arg constructor for Firestore deserialization. */
    public FirestoreReview() {}

    /** @return review document id (Firestore id). */
    public String getId() { return id; }
    /** @param id review document id (Firestore id). */
    public void setId(String id) { this.id = id; }

    /** @return Firebase uid of the student who submitted this review. */
    public String getStudentId() { return studentId; }
    /** @param studentId Firebase uid of the student who submitted this review. */
    public void setStudentId(String studentId) { this.studentId = studentId; }

    /** @return display name of the reviewing student. */
    public String getStudentName() { return studentName; }
    /** @param studentName display name of the reviewing student. */
    public void setStudentName(String studentName) { this.studentName = studentName; }

    /** @return email of the reviewing student. */
    public String getStudentEmail() { return studentEmail; }
    /** @param studentEmail email of the reviewing student. */
    public void setStudentEmail(String studentEmail) { this.studentEmail = studentEmail; }

    /** @return rating value, typically in the 1..5 range. */
    public int getRating() { return rating; }
    /** @param rating rating value, typically in the 1..5 range. */
    public void setRating(int rating) { this.rating = rating; }

    /** @return textual review comment. */
    public String getComment() { return comment; }
    /** @param comment textual review comment. */
    public void setComment(String comment) { this.comment = comment; }

    /** @return epoch timestamp when the review was created. */
    public long getTimestamp() { return timestamp; }
    /** @param timestamp epoch timestamp when the review was created. */
    public void setTimestamp(long timestamp) { this.timestamp = timestamp; }

    /** Returns the roll number derived from the email prefix (e.g. "27100046" from "27100046@lums.edu.pk"). */
    public String getRollNumber() {
        if (studentEmail == null || studentEmail.isEmpty()) return "";
        return studentEmail.contains("@") ? studentEmail.split("@")[0] : studentEmail;
    }

    /** Returns the first character of the student name as the avatar initial. */
    public String getInitial() {
        if (studentName == null || studentName.isEmpty()) return "?";
        return String.valueOf(studentName.charAt(0)).toUpperCase();
    }
}
