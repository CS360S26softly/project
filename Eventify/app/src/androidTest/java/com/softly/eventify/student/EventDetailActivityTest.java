package com.softly.eventify.student;

import android.content.Context;
import android.content.Intent;

import androidx.test.core.app.ActivityScenario;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.espresso.Espresso;
import androidx.test.espresso.action.ViewActions;
import androidx.test.espresso.assertion.ViewAssertions;
import androidx.test.espresso.matcher.ViewMatchers;

import com.softly.eventify.R;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

@RunWith(AndroidJUnit4.class)
public class EventDetailActivityTest {

    private ActivityScenario<EventDetailActivity> scenario;

    @Before
    public void setUp() {
        // 1. Create a fake Intent to launch the Activity, exactly like a real user clicking a card
        Context context = ApplicationProvider.getApplicationContext();
        Intent intent = new Intent(context, EventDetailActivity.class);

        // 2. Pass in a valid event from your StudentEventRepository
        intent.putExtra(EventDetailActivity.EXTRA_EVENT_TITLE, "PaFi");

        // 3. Launch the activity
        scenario = ActivityScenario.launch(intent);
    }

    @Test
    public void testEventDetailsAreDisplayed() {
        // Assert: Verify the UI loaded the correct event title "PaFi"
        Espresso.onView(ViewMatchers.withId(R.id.tvTitle))
                .check(ViewAssertions.matches(ViewMatchers.withText("PaFi")));

        // Assert: Verify the RSVP button is visible on screen
        Espresso.onView(ViewMatchers.withId(R.id.btnRsvp))
                .check(ViewAssertions.matches(ViewMatchers.isDisplayed()));
    }

    @Test
    public void testRsvpButtonIsClickable() {
        // Act: Simulate a real user physically tapping the RSVP button
        Espresso.onView(ViewMatchers.withId(R.id.btnRsvp))
                .perform(ViewActions.click());

        // Assert: Ensure the app did not crash and the button is still there
        // (Text toggles to "Cancel RSVP" based on SessionManager)
        Espresso.onView(ViewMatchers.withId(R.id.btnRsvp))
                .check(ViewAssertions.matches(ViewMatchers.isDisplayed()));
    }

    @After
    public void tearDown() {
        // Clean up after the test finishes
        if (scenario != null) {
            scenario.close();
        }
    }
}