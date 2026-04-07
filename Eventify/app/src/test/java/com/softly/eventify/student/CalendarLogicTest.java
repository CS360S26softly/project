package com.softly.eventify.student;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.softly.eventify.student.model.EventDetailItem;

import org.junit.After;
import org.junit.Test;

import java.util.List;

public class CalendarLogicTest {

    private static final String SEEDED_RSVP_EVENT = "Observatory Session";
    private static final String EXTRA_RSVP_EVENT = "Startup Weekend Lahore";

    @After
    public void tearDown() {
        if (!SessionManager.isRsvped(SEEDED_RSVP_EVENT)) {
            SessionManager.toggleRsvp(SEEDED_RSVP_EVENT);
        }
        if (SessionManager.isRsvped(EXTRA_RSVP_EVENT)) {
            SessionManager.toggleRsvp(EXTRA_RSVP_EVENT);
        }
    }

    @Test
    public void getUpcomingEvents_returnsSeededRsvpEvent() {
        List<EventDetailItem> upcomingEvents = StudentEventRepository.getUpcomingEvents();

        assertFalse(upcomingEvents.isEmpty());
        assertEquals("Observatory Session", upcomingEvents.get(0).title);
        assertTrue(SessionManager.isRsvped("Observatory Session"));
    }

    @Test
    public void getUpcomingEvents_reflectsRsvpToggles() {
        assertFalse(SessionManager.isRsvped(EXTRA_RSVP_EVENT));

        SessionManager.toggleRsvp(EXTRA_RSVP_EVENT);

        List<EventDetailItem> upcomingEvents = StudentEventRepository.getUpcomingEvents();
        boolean found = false;
        for (EventDetailItem item : upcomingEvents) {
            if (EXTRA_RSVP_EVENT.equals(item.title)) {
                found = true;
                break;
            }
        }

        assertTrue(found);
    }

    @Test
    public void getFinishedEvents_returnsCompletedEventsOnly() {
        List<EventDetailItem> finishedEvents = StudentEventRepository.getFinishedEvents();

        assertEquals(1, finishedEvents.size());
        assertEquals("PaFi", finishedEvents.get(0).title);
        assertTrue(finishedEvents.get(0).isCompleted());
    }
}
