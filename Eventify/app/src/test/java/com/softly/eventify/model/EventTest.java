package com.softly.eventify.model;

import org.junit.Before;
import org.junit.Test;
import static org.junit.Assert.*;

import com.softly.eventify.model.enums.Category;
import com.softly.eventify.model.enums.EventStatus;

import org.mockito.Mockito;

import java.time.LocalDateTime;

public class EventTest {

    private Event event;
    private Organiser mockOrganiser;
    private Student mockStudent;

    @Before
    public void setUp() {
        // Use Mockito to create dummy objects so we don't have to worry about their setups
        mockOrganiser = Mockito.mock(Organiser.class);
        mockStudent = Mockito.mock(Student.class);

        // Build a realistic test event with a capacity of 2
        event = new Event.Builder("Tech Symposium 2026", LocalDateTime.now().plusDays(5), mockOrganiser)
                .capacity(2)
                .category(Category.TECHNOLOGY)
                .build();
    }

    @Test
    public void testAddSignup_SuccessWhenApprovedAndUnderCapacity() {
        // Arrange: Make sure the event is approved by an admin
        event.setStatus(EventStatus.APPROVED);

        // Act: The student RSVPs
        event.addSignup(mockStudent);

        // Assert: Verify the student is on the list and spots decreased
        assertTrue("Student should be added to the signup list", event.isSignedUp(mockStudent));
        assertEquals("Available spots should decrease to 1", 1, event.getAvailableSpots());
    }

    @Test(expected = IllegalStateException.class)
    public void testAddSignup_ThrowsExceptionWhenEventNotApproved() {
        // Arrange: Event is still PENDING (not approved)
        event.setStatus(EventStatus.PENDING);

        // Act: Try to RSVP. This MUST throw an error according to our model logic
        event.addSignup(mockStudent);
    }

    @Test(expected = IllegalStateException.class)
    public void testAddSignup_ThrowsExceptionWhenAtCapacity() {
        // Arrange: Event is approved, but we need more students
        event.setStatus(EventStatus.APPROVED);
        Student student2 = Mockito.mock(Student.class);
        Student student3 = Mockito.mock(Student.class);

        // Act: Fill up the capacity (Limit is 2)
        event.addSignup(mockStudent); // Spot 1 taken
        event.addSignup(student2);    // Spot 2 taken

        assertTrue(event.isAtCapacity());

        // This 3rd RSVP must throw an error because the event is full
        event.addSignup(student3);
    }

    @Test
    public void testRemoveSignup_RestoresCapacity() {
        // Arrange: Student RSVPs successfully
        event.setStatus(EventStatus.APPROVED);
        event.addSignup(mockStudent);
        assertTrue(event.isSignedUp(mockStudent));

        // Act: Student cancels RSVP
        event.removeSignup(mockStudent);

        // Assert: Student is gone, spots are back to normal
        assertFalse("Student should be removed from the list", event.isSignedUp(mockStudent));
        assertEquals("Available spots should be restored to 2", 2, event.getAvailableSpots());
    }
}