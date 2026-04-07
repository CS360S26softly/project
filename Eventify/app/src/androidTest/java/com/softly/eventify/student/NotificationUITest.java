package com.softly.eventify.student;

import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.ViewMatchers.isDisplayed;
import static androidx.test.espresso.matcher.ViewMatchers.withId;
import static androidx.test.espresso.matcher.ViewMatchers.withText;

import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import com.softly.eventify.R;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

@RunWith(AndroidJUnit4.class)
public class NotificationUITest {

    private ActivityScenario<NotificationsActivity> scenario;

    @Before
    public void setUp() {
        scenario = ActivityScenario.launch(NotificationsActivity.class);
    }

    @After
    public void tearDown() {
        if (scenario != null) {
            scenario.close();
        }
    }

    @Test
    public void notificationsScreen_displaysRecyclerView() {
        onView(withId(R.id.rvNotifications)).check(matches(isDisplayed()));
        onView(withText("Observatory Session")).check(matches(isDisplayed()));
    }

    @Test
    public void tappingNotification_opensEventDetails() {
        onView(withText("Startup Weekend Lahore")).perform(click());

        onView(withId(R.id.tvTitle)).check(matches(isDisplayed()));
        onView(withText("Startup Weekend Lahore")).check(matches(isDisplayed()));
    }
}
