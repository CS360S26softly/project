// File: softly-engg-project/Eventify/app/src/androidTest/java/com/softly/eventify/student/NotificationUITest.java
package com.softly.eventify.student;

import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.ViewMatchers.isRoot;
import static androidx.test.espresso.matcher.ViewMatchers.isDisplayed;
import static androidx.test.espresso.matcher.ViewMatchers.withId;
import static androidx.test.espresso.matcher.ViewMatchers.withText;
import static org.hamcrest.Matchers.allOf;

import androidx.test.core.app.ActivityScenario;
import androidx.recyclerview.widget.RecyclerView;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import com.softly.eventify.R;
import com.softly.eventify.student.adapter.NotificationAdapter;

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
        try {
            Thread.sleep(2000);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        scenario.onActivity(activity -> {
            RecyclerView recyclerView = activity.findViewById(R.id.rvNotifications);
            NotificationAdapter adapter = (NotificationAdapter) recyclerView.getAdapter();
            if (adapter != null) {
                adapter.setItems(StudentEventRepository.getNotifications());
                recyclerView.scrollToPosition(0);
            }
        });

        onView(withId(R.id.rvNotifications)).check(matches(isDisplayed()));
        onView(withId(R.id.rvNotifications)).perform(
                RecyclerViewTestUtils.waitForRecyclerViewItems(1, 5_000L)
        );
        onView(withText("Observatory Session")).check(matches(isDisplayed()));
    }

    @Test
    public void tappingNotification_opensEventDetails() {
        try {
            Thread.sleep(2000);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        scenario.onActivity(activity -> {
            RecyclerView recyclerView = activity.findViewById(R.id.rvNotifications);
            NotificationAdapter adapter = (NotificationAdapter) recyclerView.getAdapter();
            if (adapter != null) {
                adapter.setItems(StudentEventRepository.getNotifications());
                recyclerView.scrollToPosition(2);
            }
        });

        onView(withId(R.id.rvNotifications)).perform(
                RecyclerViewTestUtils.waitForRecyclerViewItems(1, 5_000L)
        );
        onView(isRoot()).perform(
                RecyclerViewTestUtils.waitForView(withText("Startup Weekend Lahore"), 5_000L)
        );
        onView(withText("Startup Weekend Lahore")).perform(click());

        onView(isRoot()).perform(
                RecyclerViewTestUtils.waitForView(
                        allOf(withId(R.id.tvTitle), withText("Startup Weekend Lahore")),
                        5_000L
                )
        );
        onView(withId(R.id.tvTitle)).check(matches(isDisplayed()));
        onView(withId(R.id.tvTitle)).check(matches(withText("Startup Weekend Lahore")));
    }
}
