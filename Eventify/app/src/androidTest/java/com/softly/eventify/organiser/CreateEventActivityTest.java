package com.softly.eventify.organiser;

import static androidx.test.espresso.Espresso.closeSoftKeyboard;
import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.action.ViewActions.replaceText;
import static androidx.test.espresso.action.ViewActions.scrollTo;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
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
public class CreateEventActivityTest {

    private ActivityScenario<CreateEventActivity> scenario;

    @Before
    public void setUp() {
        scenario = ActivityScenario.launch(CreateEventActivity.class);
    }

    @After
    public void tearDown() {
        if (scenario != null) {
            scenario.close();
        }
    }

    @Test
    public void createEventScreen_acceptsTitleAndDescription_andSubmitCanBeClicked() {
        // Use replaceText instead of typeText to bypass keyboard lag and clipboard issues
        onView(withId(R.id.etEventTitle))
                .perform(scrollTo(), replaceText("Campus Innovation Night"));

        onView(withId(R.id.etDescription))
                .perform(scrollTo(), replaceText("Students showcase prototypes and ideas."));

        closeSoftKeyboard();

        // Verify the text was injected correctly
        onView(withId(R.id.etEventTitle))
                .check(matches(withText("Campus Innovation Night")));
        onView(withId(R.id.etDescription))
                .check(matches(withText("Students showcase prototypes and ideas.")));

        // Click submit
        onView(withId(R.id.btnSubmit))
                .perform(scrollTo(), click());
    }
}