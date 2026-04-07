package com.softly.eventify.student;

import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.ViewMatchers.isDisplayed;
import static androidx.test.espresso.matcher.ViewMatchers.withId;

import androidx.fragment.app.testing.FragmentScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import com.softly.eventify.R;

import org.junit.Test;
import org.junit.runner.RunWith;

@RunWith(AndroidJUnit4.class)
public class CalendarUITest {

    @Test
    public void calendarFragment_displaysGridAndExportControls() {
        FragmentScenario<CalendarFragment> scenario =
                FragmentScenario.launchInContainer(CalendarFragment.class, null, R.style.Theme_Eventify);

        onView(withId(R.id.rvCalendarGrid)).check(matches(isDisplayed()));
        onView(withId(R.id.tvSelectedDayLabel)).check(matches(isDisplayed()));
        onView(withId(R.id.btnExportCalendar)).check(matches(isDisplayed()));

        scenario.close();
    }

    @Test
    public void calendarFragment_monthNavigationKeepsCalendarVisible() {
        FragmentScenario<CalendarFragment> scenario =
                FragmentScenario.launchInContainer(CalendarFragment.class, null, R.style.Theme_Eventify);

        onView(withId(R.id.btnNextMonth)).perform(click());
        onView(withId(R.id.rvCalendarGrid)).check(matches(isDisplayed()));
        onView(withId(R.id.btnPrevMonth)).perform(click());

        onView(withId(R.id.tvMonthYear)).check(matches(isDisplayed()));
        onView(withId(R.id.rvDayEvents)).check(matches(isDisplayed()));

        scenario.close();
    }
}
