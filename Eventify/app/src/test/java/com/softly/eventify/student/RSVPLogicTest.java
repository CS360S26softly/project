package com.softly.eventify.student;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import com.softly.eventify.student.model.EventCardItem;
import com.softly.eventify.student.model.EventDetailItem;

import org.junit.After;
import org.junit.Test;

import java.util.List;

public class RSVPLogicTest {

    private static final String RSVP_EVENT = "Startup Weekend Lahore";
    private static final String LIKED_EVENT = "NSTC Session";

    @After
    public void tearDown() {
        if (SessionManager.isRsvped(RSVP_EVENT)) {
            SessionManager.toggleRsvp(RSVP_EVENT);
        }
        if (SessionManager.isLiked(LIKED_EVENT)) {
            SessionManager.toggleLike(LIKED_EVENT);
        }
    }

    @Test
    public void findByTitle_returnsEventDetailsForValidTitle() {
        EventDetailItem item = StudentEventRepository.findByTitle(RSVP_EVENT);

        assertNotNull(item);
        assertTrue(item.title.contains("Startup Weekend"));
        assertFalse(item.isCompleted());
        assertFalse(item.isFull());
    }

    @Test
    public void toggleRsvp_updatesSessionState() {
        assertFalse(SessionManager.isRsvped(RSVP_EVENT));

        SessionManager.toggleRsvp(RSVP_EVENT);
        assertTrue(SessionManager.isRsvped(RSVP_EVENT));

        SessionManager.toggleRsvp(RSVP_EVENT);
        assertFalse(SessionManager.isRsvped(RSVP_EVENT));
    }

    @Test
    public void likedCardItems_includeNewlyLikedEvent() {
        assertFalse(SessionManager.isLiked(LIKED_EVENT));

        SessionManager.toggleLike(LIKED_EVENT);

        List<EventCardItem> likedItems = StudentEventRepository.getLikedCardItems();
        boolean found = false;
        for (EventCardItem item : likedItems) {
            if (LIKED_EVENT.equals(item.title)) {
                found = true;
                break;
            }
        }

        assertTrue(found);
    }
}
