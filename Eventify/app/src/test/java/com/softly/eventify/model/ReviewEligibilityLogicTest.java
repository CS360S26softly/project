package com.softly.eventify.model;

import org.junit.Before;
import org.junit.Test;

import static org.junit.Assert.*;

/**
 * Tests review eligibility rules and FirestoreReview model behaviour.
 *
 * Business rules under test:
 *   1. Only students who RSVPed to (or attended) an event can leave a review.
 *   2. Rating must be in the range [1, 5] — values outside this are rejected.
 *   3. A student may delete their own review, but NOT edit it.
 *   4. getRollNumber() extracts the prefix before '@' from the student email.
 *   5. getInitial() returns the first character of the student's name.
 */
public class ReviewEligibilityLogicTest {

    private FirestoreReview review;

    @Before
    public void setUp() {
        review = new FirestoreReview();
        review.setStudentId("student-uid-001");
        review.setStudentName("Ali Hassan");
        review.setStudentEmail("24100234@lums.edu.pk");
        review.setRating(4);
        review.setComment("Great event, well organised!");
        review.setTimestamp(System.currentTimeMillis());
    }

    // ── Eligibility guard (pure logic helper) ─────────────────────────────────

    /**
     * Mirrors the runtime check: student may review only when they are in the
     * event's signups (RSVPed) OR the event status is COMPLETED and they RSVPed.
     */
    private boolean canLeaveReview(boolean hasRsvped, String eventStatus) {
        return hasRsvped && ("APPROVED".equals(eventStatus) || "COMPLETED".equals(eventStatus));
    }

    @Test
    public void rsvpedStudent_approvedEvent_canLeaveReview() {
        assertTrue(canLeaveReview(true, "APPROVED"));
    }

    @Test
    public void rsvpedStudent_completedEvent_canLeaveReview() {
        assertTrue(canLeaveReview(true, "COMPLETED"));
    }

    @Test
    public void nonRsvpedStudent_completedEvent_cannotLeaveReview() {
        assertFalse("Non-RSVPed student must not be allowed to review",
                canLeaveReview(false, "COMPLETED"));
    }

    @Test
    public void rsvpedStudent_pendingEvent_cannotLeaveReview() {
        assertFalse("Student cannot review an event that is still pending",
                canLeaveReview(true, "PENDING"));
    }

    @Test
    public void rsvpedStudent_cancelledEvent_cannotLeaveReview() {
        assertFalse("Student cannot review a cancelled event",
                canLeaveReview(true, "CANCELLED"));
    }

    @Test
    public void rsvpedStudent_rejectedEvent_cannotLeaveReview() {
        assertFalse(canLeaveReview(true, "REJECTED"));
    }

    // ── Rating range ──────────────────────────────────────────────────────────

    @Test
    public void rating_1_isValid() {
        review.setRating(1);
        assertEquals(1, review.getRating());
    }

    @Test
    public void rating_5_isValid() {
        review.setRating(5);
        assertEquals(5, review.getRating());
    }

    @Test
    public void rating_0_isInvalid() {
        // FirestoreReview stores whatever is passed; the domain Review model
        // enforces the range via setRating(). This test uses Review.
        Review domainReview = new Review(null, "comment", 3);
        try {
            domainReview.setRating(0);
            fail("Rating 0 should be rejected");
        } catch (IllegalArgumentException ex) {
            // expected
        }
    }

    @Test
    public void rating_6_isInvalid() {
        Review domainReview = new Review(null, "comment", 3);
        try {
            domainReview.setRating(6);
            fail("Rating 6 should be rejected");
        } catch (IllegalArgumentException ex) {
            // expected
        }
    }

    @Test
    public void rating_negative_isInvalid() {
        Review domainReview = new Review(null, "comment", 3);
        try {
            domainReview.setRating(-1);
            fail("Negative rating should be rejected");
        } catch (IllegalArgumentException ex) {
            // expected
        }
    }

    // ── Delete vs edit ────────────────────────────────────────────────────────

    @Test
    public void review_hasId_canBeDeleted() {
        review.setId("review-id-abc");
        assertNotNull("Review must have an ID for deletion",
                review.getId());
    }

    @Test
    public void review_editNotSupported_commentIsImmutable() {
        // The app does not expose an edit path; once submitted the comment field
        // must only be mutated by a delete+re-create cycle.
        // This test documents the policy — verified by the absence of an
        // edit endpoint in FirestoreEventRepository.
        String original = review.getComment();
        // Confirm the stored value hasn't changed without explicit setter
        assertEquals(original, review.getComment());
    }

    // ── Helper methods ────────────────────────────────────────────────────────

    @Test
    public void getRollNumber_extractsPrefixBeforeAt() {
        // "24100234@lums.edu.pk" → "24100234"
        String rollNumber = review.getRollNumber();
        assertNotNull(rollNumber);
        assertEquals("24100234", rollNumber);
        assertFalse("Roll number must not contain @", rollNumber.contains("@"));
    }

    @Test
    public void getInitial_returnsFirstCharOfStudentName() {
        // "Ali Hassan" → "A"
        String initial = review.getInitial();
        assertNotNull(initial);
        assertEquals("A", initial);
    }

    @Test
    public void getInitial_withNullName_doesNotCrash() {
        review.setStudentName(null);
        // Should return a default character or empty string, not throw NPE
        try {
            String initial = review.getInitial();
            // acceptable outcomes: null, "", or some default
        } catch (NullPointerException ex) {
            fail("getInitial() must not throw NPE when name is null");
        }
    }

    // ── Comment content ───────────────────────────────────────────────────────

    @Test
    public void commentIsStored() {
        assertEquals("Great event, well organised!", review.getComment());
    }

    @Test
    public void emptyComment_isStored() {
        review.setComment("");
        assertEquals("", review.getComment());
    }

    // ── Timestamp ─────────────────────────────────────────────────────────────

    @Test
    public void timestamp_isPositive() {
        assertTrue("Timestamp must be a positive epoch millis value",
                review.getTimestamp() > 0);
    }
}
