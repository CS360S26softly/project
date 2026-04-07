package com.softly.eventify.organiser;

import static androidx.test.espresso.Espresso.closeSoftKeyboard;
import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.action.ViewActions.replaceText;
import static androidx.test.espresso.action.ViewActions.scrollTo;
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
public class EditEventUITest {

    private ActivityScenario<CreateEventActivity> scenario;

    @Before
    public void setUp() {
        OrganiserSession.getInstance().set(
                "organiser-123",
                "test@lums.edu.pk",
                "QA Lead",
                "CCA"
        );
        scenario = ActivityScenario.launch(CreateEventActivity.class);
    }

    @After
    public void tearDown() {
        if (scenario != null) {
            scenario.close();
        }
        OrganiserSession.getInstance().clear();
    }

    @Test
    public void createEditForm_acceptsUpdatedTitleAndDescription() {
        onView(withId(R.id.etEventTitle))
                .perform(scrollTo(), replaceText("Tech Symposium"));
        closeSoftKeyboard();

        onView(withId(R.id.etDescription))
                .perform(scrollTo(), replaceText("Updated event details for the campus technology showcase."));
        closeSoftKeyboard();

        onView(withId(R.id.etEventTitle))
                .check(matches(withText("Tech Symposium")));
        onView(withId(R.id.etDescription))
                .check(matches(withText("Updated event details for the campus technology showcase.")));
    }

    @Test
    public void createEditForm_submitShowsRequiredFieldValidation() {
        onView(withId(R.id.etEventTitle))
                .perform(scrollTo(), replaceText("Tech Symposium"));
        closeSoftKeyboard();

        onView(withId(R.id.etDescription))
                .perform(scrollTo(), replaceText("Updated event details for the campus technology showcase."));
        closeSoftKeyboard();

        onView(withId(R.id.btnSubmit)).perform(scrollTo(), click());

        onView(withId(R.id.tilDate)).check(matches(isDisplayed()));
        onView(withText("Please select a date")).check(matches(isDisplayed()));
    }
}
