// File: softly-engg-project/Eventify/app/src/test/java/com/softly/eventify/model/ReviewTest.java
package com.softly.eventify.model;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;

import org.junit.Before;
import org.junit.Test;

public class ReviewTest {

    private Student student;

    @Before
    public void setUp() {
        student = new Student("test@lums.edu.pk", "Ayesha Khan", "student-password");
    }

    @Test
    public void reviewStoresAuthorCommentAndRating() {
        Review review = new Review(student, "Great event and strong mentoring.", 5);
        review.setReview("Great event with practical takeaways.");
        review.setRating(4);

        assertNotNull(review.getId());
        assertEquals(student, review.getStudent());
        assertEquals("Great event with practical takeaways.", review.getReview());
        assertEquals(4, review.getRating());
    }

    @Test(expected = IllegalArgumentException.class)
    public void setRating_rejectsValuesOutsideAllowedRange() {
        Review review = new Review(student, "Helpful session.", 5);
        review.setRating(0);
    }
}
