package com.softly.eventify.student;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.After;
import org.junit.Test;

public class SessionManagerTest {

    private static final String EVENT_TITLE = "Startup Weekend Lahore";

    @After
    public void tearDown() {
        if (SessionManager.isLiked(EVENT_TITLE)) {
            SessionManager.toggleLike(EVENT_TITLE);
        }
    }

    @Test
    public void toggleLike_updatesLikedState() {
        if (SessionManager.isLiked(EVENT_TITLE)) {
            SessionManager.toggleLike(EVENT_TITLE);
        }

        assertFalse(SessionManager.isLiked(EVENT_TITLE));

        SessionManager.toggleLike(EVENT_TITLE);
        assertTrue(SessionManager.isLiked(EVENT_TITLE));

        SessionManager.toggleLike(EVENT_TITLE);
        assertFalse(SessionManager.isLiked(EVENT_TITLE));
    }
}
