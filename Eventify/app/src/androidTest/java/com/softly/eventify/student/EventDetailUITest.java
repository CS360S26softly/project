package com.softly.eventify.student;

import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.ViewMatchers.isDisplayed;
import static androidx.test.espresso.matcher.ViewMatchers.isEnabled;
import static androidx.test.espresso.matcher.ViewMatchers.isRoot;
import static androidx.test.espresso.matcher.ViewMatchers.withId;
import static androidx.test.espresso.matcher.ViewMatchers.withText;
import static org.hamcrest.Matchers.not;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.content.Intent;
import android.view.View;

import androidx.test.core.app.ActivityScenario;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.espresso.UiController;
import androidx.test.espresso.ViewAction;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import com.softly.eventify.R;

import org.hamcrest.Matcher;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

@RunWith(AndroidJUnit4.class)
public class EventDetailUITest {

    private static final String ACTIVE_EVENT = "Startup Weekend Lahore";
    private static final String COMPLETED_EVENT = "PaFi";

    private ActivityScenario<EventDetailActivity> scenario;

    @Before
    public void setUp() {
        clearSessionState(ACTIVE_EVENT);
    }

    @After
    public void tearDown() {
        if (scenario != null) {
            scenario.close();
        }
        clearSessionState(ACTIVE_EVENT);
    }

    @Test
    public void eventDetail_displaysEventInformation() {
        scenario = ActivityScenario.launch(buildIntent(ACTIVE_EVENT));

        onView(withId(R.id.tvTitle)).check(matches(withText(ACTIVE_EVENT)));
        onView(withId(R.id.tvVenue)).check(matches(withText("SDSB Auditorium")));
        onView(withId(R.id.btnRsvp)).check(matches(withText("RSVP")));
    }

    @Test
    public void rsvpButton_togglesToCancelRsvp() {
        scenario = ActivityScenario.launch(buildIntent(ACTIVE_EVENT));

        onView(withId(R.id.btnRsvp)).perform(click());

        onView(withId(R.id.btnRsvp)).check(matches(withText("Cancel RSVP")));
        onView(withId(R.id.tvTopRightBadge)).check(matches(withText("View QR")));
    }

    @Test
    public void likeButton_togglesLikedState() {
        scenario = ActivityScenario.launch(buildIntent(ACTIVE_EVENT));

        onView(withId(R.id.ibLike)).perform(click());
        onView(isRoot()).perform(waitForIdle());

        assertTrue(SessionManager.isLiked(ACTIVE_EVENT));

        onView(withId(R.id.ibLike)).perform(click());
        onView(isRoot()).perform(waitForIdle());

        assertFalse(SessionManager.isLiked(ACTIVE_EVENT));
    }

    @Test
    public void completedEvent_showsDisabledCompletedButton() {
        scenario = ActivityScenario.launch(buildIntent(COMPLETED_EVENT));

        onView(withId(R.id.btnRsvp)).check(matches(withText("Completed")));
        onView(withId(R.id.btnRsvp)).check(matches(not(isEnabled())));
        onView(withId(R.id.cardRating)).check(matches(isDisplayed()));
    }

    private Intent buildIntent(String title) {
        Context context = ApplicationProvider.getApplicationContext();
        Intent intent = new Intent(context, EventDetailActivity.class);
        intent.putExtra(EventDetailActivity.EXTRA_EVENT_TITLE, title);
        return intent;
    }

    private void clearSessionState(String title) {
        if (SessionManager.isRsvped(title)) {
            SessionManager.toggleRsvp(title);
        }
        if (SessionManager.isLiked(title)) {
            SessionManager.toggleLike(title);
        }
    }

    private static ViewAction waitForIdle() {
        return new ViewAction() {
            @Override
            public Matcher<View> getConstraints() {
                return isRoot();
            }

            @Override
            public String getDescription() {
                return "wait for main thread to become idle";
            }

            @Override
            public void perform(UiController uiController, View view) {
                uiController.loopMainThreadUntilIdle();
            }
        };
    }
}
