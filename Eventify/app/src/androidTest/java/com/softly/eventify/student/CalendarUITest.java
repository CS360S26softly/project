package com.softly.eventify.student;

import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.ViewMatchers.isDisplayed;
import static androidx.test.espresso.matcher.ViewMatchers.withId;
import static androidx.test.espresso.matcher.ViewMatchers.withText;

import androidx.fragment.app.testing.FragmentScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import com.softly.eventify.R;

import org.junit.After;
import org.junit.Test;
import org.junit.runner.RunWith;

@RunWith(AndroidJUnit4.class)
public class CalendarUITest {

    private static final String EXTRA_RSVP_EVENT = "Startup Weekend Lahore";

    @After
    public void tearDown() {
        if (SessionManager.isRsvped(EXTRA_RSVP_EVENT)) {
            SessionManager.toggleRsvp(EXTRA_RSVP_EVENT);
        }
        if (!SessionManager.isRsvped("Observatory Session")) {
            SessionManager.toggleRsvp("Observatory Session");
        }
    }

    @Test
    public void calendarFragment_displaysUpcomingEventsByDefault() {
        FragmentScenario<CalendarFragment> scenario =
                FragmentScenario.launchInContainer(CalendarFragment.class, null, R.style.Theme_Eventify);

        onView(withId(R.id.rvCalendar)).check(matches(isDisplayed()));
        onView(withText("Observatory Session")).check(matches(isDisplayed()));

        scenario.close();
    }

    @Test
    public void calendarFragment_switchesToFinishedTab() {
        FragmentScenario<CalendarFragment> scenario =
                FragmentScenario.launchInContainer(CalendarFragment.class, null, R.style.Theme_Eventify);

        onView(withId(R.id.tabFinished)).perform(click());

        onView(withText("PaFi")).check(matches(isDisplayed()));
        onView(withId(R.id.btnReview)).check(matches(isDisplayed()));

        scenario.close();
    }
}
