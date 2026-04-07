package com.softly.eventify.service;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;

import com.softly.eventify.model.Event;
import com.softly.eventify.model.Organiser;
import com.softly.eventify.model.enums.Category;
import com.softly.eventify.model.enums.Department;
import com.softly.eventify.model.enums.EventStatus;

import org.junit.Before;
import org.junit.Test;

import java.time.LocalDateTime;

public class EventServiceTest {

    private EventService eventService;
    private Organiser organiser;

    @Before
    public void setUp() {
        eventService = new EventService();
        organiser = new Organiser("test@lums.edu.pk", "SPADES", "hashed-password", Department.CCA);
    }

    @Test
    public void createEvent_buildsPendingEventWithExpectedFields() {
        LocalDateTime eventDate = LocalDateTime.now().plusDays(10);

        Event event = eventService.createEvent(
                "Tech Symposium",
                "A realistic campus technology showcase with startup demos.",
                eventDate,
                "SDSB Auditorium",
                200,
                Category.TECHNOLOGY,
                Department.CCA,
                organiser,
                "test@lums.edu.pk",
                "https://eventify.lums.edu.pk/posters/tech-symposium.jpg",
                eventDate.minusDays(2),
                eventDate.minusDays(1)
        );

        assertNotNull(event.getId());
        assertEquals("Tech Symposium", event.getTitle());
        assertEquals("SDSB Auditorium", event.getVenue());
        assertEquals(Category.TECHNOLOGY, event.getCategory());
        assertEquals(Department.CCA, event.getDepartment());
        assertEquals("test@lums.edu.pk", event.getPointOfContactEmail());
        assertEquals(EventStatus.PENDING, event.getStatus());
        assertEquals(1, eventService.getAllEvents().size());
    }

    @Test
    public void editEvent_updatesExistingEventForOwningOrganiser() {
        LocalDateTime originalDate = LocalDateTime.now().plusDays(8);
        Event event = eventService.createEvent(
                "Startup Weekend Lahore",
                "Original description",
                originalDate,
                "SDSB Auditorium",
                160,
                Category.BUSINESS,
                Department.CCA,
                organiser,
                "test@lums.edu.pk",
                null,
                originalDate.minusDays(2),
                originalDate.minusDays(1)
        );

        LocalDateTime updatedDate = LocalDateTime.now().plusDays(15);
        Event updated = eventService.editEvent(
                event.getId(),
                organiser,
                "Startup Weekend Lahore 2026",
                "Updated founder sprint for campus teams.",
                updatedDate,
                "Academic Block Courtyard",
                180,
                Category.BUSINESS,
                Department.CSO,
                "events@lums.edu.pk",
                "https://eventify.lums.edu.pk/posters/startup-weekend-2026.jpg",
                updatedDate.minusDays(3),
                updatedDate.minusDays(1)
        );

        assertEquals("Startup Weekend Lahore 2026", updated.getTitle());
        assertEquals("Updated founder sprint for campus teams.", updated.getDescription());
        assertEquals("Academic Block Courtyard", updated.getVenue());
        assertEquals(180, updated.getCapacity());
        assertEquals(Department.CSO, updated.getDepartment());
        assertEquals("events@lums.edu.pk", updated.getPointOfContactEmail());
    }

    @Test(expected = IllegalArgumentException.class)
    public void createEvent_rejectsPastDates() {
        eventService.createEvent(
                "Past Event",
                "This should fail validation.",
                LocalDateTime.now().minusDays(1),
                "SDSB Auditorium",
                100,
                Category.ACADEMIC,
                Department.CCA,
                organiser,
                "test@lums.edu.pk",
                null,
                null,
                null
        );
    }

    @Test(expected = SecurityException.class)
    public void editEvent_rejectsDifferentOrganiser() {
        Event event = eventService.createEvent(
                "Campus Policy Forum",
                "A cross-campus governance discussion.",
                LocalDateTime.now().plusDays(5),
                "SBASSE Seminar Hall",
                80,
                Category.ACADEMIC,
                Department.CCA,
                organiser,
                "test@lums.edu.pk",
                null,
                null,
                null
        );

        Organiser anotherOrganiser =
                new Organiser("other@lums.edu.pk", "Other Society", "secret", Department.CES);

        eventService.editEvent(
                event.getId(),
                anotherOrganiser,
                "Updated Title",
                "Updated Description",
                LocalDateTime.now().plusDays(6),
                "SDSB Auditorium",
                120,
                Category.CAREER_DEVELOPMENT,
                Department.CES,
                "other@lums.edu.pk",
                null,
                null,
                null
        );
    }
}
