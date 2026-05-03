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

    public FirestoreReview() {}

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getStudentId() { return studentId; }
    public void setStudentId(String studentId) { this.studentId = studentId; }

    public String getStudentName() { return studentName; }
    public void setStudentName(String studentName) { this.studentName = studentName; }

    public String getStudentEmail() { return studentEmail; }
    public void setStudentEmail(String studentEmail) { this.studentEmail = studentEmail; }

    public int getRating() { return rating; }
    public void setRating(int rating) { this.rating = rating; }

    public String getComment() { return comment; }
    public void setComment(String comment) { this.comment = comment; }

    public long getTimestamp() { return timestamp; }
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
