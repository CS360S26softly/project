package com.softly.eventify.student;

import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.ViewMatchers.isDisplayed;
import static androidx.test.espresso.matcher.ViewMatchers.withId;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.content.Intent;

import androidx.test.core.app.ActivityScenario;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import com.softly.eventify.R;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

@RunWith(AndroidJUnit4.class)
public class EventDetailActivityLikeTest {

    private static final String EVENT_TITLE = "Startup Weekend Lahore";

    private ActivityScenario<EventDetailActivity> scenario;

    @Before
    public void setUp() {
        clearLikedState();

        Context context = ApplicationProvider.getApplicationContext();
        Intent intent = new Intent(context, EventDetailActivity.class);
        intent.putExtra(EventDetailActivity.EXTRA_EVENT_TITLE, EVENT_TITLE);
        scenario = ActivityScenario.launch(intent);
    }

    @After
    public void tearDown() {
        if (scenario != null) {
            scenario.close();
        }
        clearLikedState();
    }

    @Test
    public void likeButton_clickTogglesSessionLikeState() {
        onView(withId(R.id.ibLike)).check(matches(isDisplayed()));
        assertFalse(SessionManager.isLiked(EVENT_TITLE));

        onView(withId(R.id.ibLike)).perform(click());
        assertTrue(SessionManager.isLiked(EVENT_TITLE));

        onView(withId(R.id.ibLike)).perform(click());
        assertFalse(SessionManager.isLiked(EVENT_TITLE));
    }

    private void clearLikedState() {
        if (SessionManager.isLiked(EVENT_TITLE)) {
            SessionManager.toggleLike(EVENT_TITLE);
        }
    }
}
