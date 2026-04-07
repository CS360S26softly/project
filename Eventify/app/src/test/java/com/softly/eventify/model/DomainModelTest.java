package com.softly.eventify.model;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import com.softly.eventify.model.enums.Category;
import com.softly.eventify.model.enums.Department;
import com.softly.eventify.model.enums.EventStatus;

import org.junit.Before;
import org.junit.Test;

import java.time.LocalDateTime;

public class DomainModelTest {

    private Organiser organiser;
    private Student student;
    private Event campusEvent;

    @Before
    public void setUp() {
        organiser = new Organiser("test@lums.edu.pk", "SPADES", "hashed-password", Department.CCA);
        student = new Student("27100046@lums.edu.pk", "Muhammad Usman", "student-password");
        campusEvent = new Event.Builder(
                "Startup Weekend Lahore",
                LocalDateTime.now().plusDays(7),
                organiser
        )
                .description("Students build startups from scratch over 54 hours.")
                .venue("SDSB Auditorium")
                .capacity(160)
                .category(Category.BUSINESS)
                .department(Department.CCA)
                .pointOfContactEmail("test@lums.edu.pk")
                .build();
    }

    @Test
    public void student_interestAndLikedEventState_updatesCorrectly() {
        student.setImageUrl("https://eventify.lums.edu.pk/avatars/usman.jpg");
        student.setUsername("Usman");
        student.setEmail("usman@lums.edu.pk");
        student.setPassword("secure-password");
        student.addInterest(Category.TECHNOLOGY);
        student.likeEvent(campusEvent);

        assertNotNull(student.getId());
        assertEquals("https://eventify.lums.edu.pk/avatars/usman.jpg", student.getImageUrl());
        assertEquals("Usman", student.getUsername());
        assertEquals("usman@lums.edu.pk", student.getEmail());
        assertEquals("secure-password", student.getPassword());
        assertTrue(student.hasInterest(Category.TECHNOLOGY));
        assertTrue(student.hasLiked(campusEvent));

        student.removeInterest(Category.TECHNOLOGY);
        student.unlikeEvent(campusEvent);

        assertFalse(student.hasInterest(Category.TECHNOLOGY));
        assertFalse(student.hasLiked(campusEvent));
    }

    @Test
    public void organiserGettersAndSetters_updateFields() {
        organiser.setEmail("spades@lums.edu.pk");
        organiser.setUsername("SPADES Society");
        organiser.setPassword("new-hash");
        organiser.setImageUrl("https://eventify.lums.edu.pk/org/spades.png");
        organiser.setDepartment(Department.CSO);

        assertNotNull(organiser.getId());
        assertEquals("spades@lums.edu.pk", organiser.getEmail());
        assertEquals("SPADES Society", organiser.getUsername());
        assertEquals("new-hash", organiser.getPassword());
        assertEquals("https://eventify.lums.edu.pk/org/spades.png", organiser.getImageUrl());
        assertEquals(Department.CSO, organiser.getDepartment());
    }

    @Test
    public void adminModerationTransitions_updateEventStatus() {
        Admin admin = new Admin("admin@lums.edu.pk", "Campus Admin", "admin-pass", Department.CCA);

        admin.approveEvent(campusEvent);
        assertEquals(EventStatus.APPROVED, campusEvent.getStatus());

        admin.finishEvent(campusEvent);
        assertEquals(EventStatus.COMPLETED, campusEvent.getStatus());
    }

    @Test(expected = IllegalStateException.class)
    public void adminRejectEvent_requiresPendingStatus() {
        Admin admin = new Admin("admin@lums.edu.pk", "Campus Admin", "admin-pass", Department.CCA);
        campusEvent.setStatus(EventStatus.APPROVED);

        admin.rejectEvent(campusEvent);
    }

    @Test
    public void reviewNotificationAndStallHelpers_workWithRealisticData() {
        Review review = new Review(student, "Excellent event with strong mentors.", 5);
        review.setReview("Excellent event with practical mentoring.");
        review.setRating(4);

        Notification notification = new Notification(
                "Reminder: Startup Weekend Lahore begins tomorrow.",
                campusEvent,
                LocalDateTime.of(2026, 3, 7, 10, 0)
        );

        Stall stall = new Stall(
                "SPADES Merch Booth",
                organiser,
                "Society merchandise and registrations.",
                LocalDateTime.of(2026, 3, 8, 0, 0),
                LocalDateTime.of(2026, 3, 8, 10, 0),
                LocalDateTime.of(2026, 3, 8, 16, 0),
                "Academic Block Entrance",
                "test@lums.edu.pk"
        );

        RequestItem requestItem = new RequestItem(
                "req-101",
                RequestItem.Type.EVENT,
                RequestItem.Status.PENDING,
                "Startup Weekend Lahore",
                "Mar 8, 2026",
                "SDSB Auditorium",
                150,
                160
        );

        assertNotNull(review.getId());
        assertEquals(student, review.getStudent());
        assertEquals("Excellent event with practical mentoring.", review.getReview());
        assertEquals(4, review.getRating());

        assertTrue(notification.isUnread());
        notification.markRead();
        assertFalse(notification.isUnread());
        assertEquals(Notification.Status.READ, notification.getStatus());
        assertEquals(campusEvent, notification.getEvent());

        assertTrue(stall.isOngoing(LocalDateTime.of(2026, 3, 8, 12, 30)));
        assertEquals(360, stall.getDurationMinutes());
        stall.setVenue("SSE Courtyard");
        assertEquals("SSE Courtyard", stall.getVenue());

        assertEquals("req-101", requestItem.getId());
        assertEquals(RequestItem.Type.EVENT, requestItem.getType());
        assertEquals(RequestItem.Status.PENDING, requestItem.getStatus());
        assertEquals("Startup Weekend Lahore", requestItem.getTitle());
    }

    @Test(expected = IllegalArgumentException.class)
    public void reviewRejectsInvalidRating() {
        new Review(student, "Bad input", 6);
    }
}
