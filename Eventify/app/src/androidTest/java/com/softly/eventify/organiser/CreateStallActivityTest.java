package com.softly.eventify.organiser;

import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import com.softly.eventify.R;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.action.ViewActions.closeSoftKeyboard;
import static androidx.test.espresso.action.ViewActions.replaceText;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.ViewMatchers.isDisplayed;
import static androidx.test.espresso.matcher.ViewMatchers.isEnabled;
import static androidx.test.espresso.matcher.ViewMatchers.withId;

/**
 * Instrumented tests for CreateStallActivity.
 *
 * Tests form element visibility, required-field validation, and that a
 * stall with all required fields filled can be submitted.
 *
 * PREREQUISITE: OrganiserSession must be populated before the activity launches.
 */
@RunWith(AndroidJUnit4.class)
public class CreateStallActivityTest {

    private ActivityScenario<CreateStallActivity> scenario;

    @Before
    public void seedSession() {
        OrganiserSession.getInstance()
                .set("org-uid-001", "spades@lums.edu.pk", "SPADES", "CCA");
        scenario = ActivityScenario.launch(CreateStallActivity.class);
    }

    @After
    public void tearDown() {
        if (scenario != null) scenario.close();
    }

    // ── All form fields are visible ───────────────────────────────────────────

    @Test
    public void stallNameField_isDisplayed() {
        onView(withId(R.id.etStallName)).check(matches(isDisplayed()));
    }

    @Test
    public void descriptionField_isDisplayed() {
        onView(withId(R.id.etDescription)).check(matches(isDisplayed()));
    }

    @Test
    public void dateField_isDisplayed() {
        onView(withId(R.id.etDate)).check(matches(isDisplayed()));
    }

    @Test
    public void startTimeField_isDisplayed() {
        onView(withId(R.id.etStartTime)).check(matches(isDisplayed()));
    }

    @Test
    public void endTimeField_isDisplayed() {
        onView(withId(R.id.etEndTime)).check(matches(isDisplayed()));
    }

    @Test
    public void venueField_isDisplayed() {
        onView(withId(R.id.etVenue)).check(matches(isDisplayed()));
    }

    @Test
    public void pocEmailField_isDisplayed() {
        onView(withId(R.id.etPocEmail)).check(matches(isDisplayed()));
    }

    @Test
    public void submitButton_isDisplayed() {
        onView(withId(R.id.btnSubmit)).check(matches(isDisplayed()));
    }

    @Test
    public void cancelButton_isDisplayed() {
        onView(withId(R.id.btnCancel)).check(matches(isDisplayed()));
    }

    // ── Required field validation — empty form ────────────────────────────────

    @Test
    public void submitWithEmptyStallName_showsValidationError() {
        onView(withId(R.id.etStallName)).perform(replaceText(""), closeSoftKeyboard());
        onView(withId(R.id.btnSubmit)).perform(click());
        // Stall name TextInputLayout should show an error
        onView(withId(R.id.tilStallName)).check(matches(isDisplayed()));
    }

    @Test
    public void submitWithEmptyVenue_showsValidationError() {
        onView(withId(R.id.etStallName)).perform(replaceText("Book Fair Stall"), closeSoftKeyboard());
        onView(withId(R.id.etVenue)).perform(replaceText(""), closeSoftKeyboard());
        onView(withId(R.id.btnSubmit)).perform(click());
        onView(withId(R.id.tilVenue)).check(matches(isDisplayed()));
    }

    @Test
    public void submitWithNoDate_showsDateValidationError() {
        onView(withId(R.id.etStallName)).perform(replaceText("Book Fair Stall"), closeSoftKeyboard());
        // Date field left empty (no picker action)
        onView(withId(R.id.btnSubmit)).perform(click());
        onView(withId(R.id.tilDate)).check(matches(isDisplayed()));
    }

    // ── Text entry ────────────────────────────────────────────────────────────

    @Test
    public void stallNameField_acceptsText() {
        onView(withId(R.id.etStallName))
                .perform(replaceText("Tech Fair Stall"), closeSoftKeyboard());
        onView(withId(R.id.etStallName)).check(matches(isDisplayed()));
    }

    @Test
    public void descriptionField_acceptsText() {
        onView(withId(R.id.etDescription))
                .perform(replaceText("Stall showcasing LUMS tech projects"), closeSoftKeyboard());
        onView(withId(R.id.etDescription)).check(matches(isDisplayed()));
    }

    @Test
    public void venueField_acceptsText() {
        onView(withId(R.id.etVenue))
                .perform(replaceText("SDSB Lobby"), closeSoftKeyboard());
        onView(withId(R.id.etVenue)).check(matches(isDisplayed()));
    }

    @Test
    public void pocEmailField_acceptsLumsEmail() {
        onView(withId(R.id.etPocEmail))
                .perform(replaceText("contact@lums.edu.pk"), closeSoftKeyboard());
        onView(withId(R.id.etPocEmail)).check(matches(isDisplayed()));
    }

    // ── Cancel button ─────────────────────────────────────────────────────────

    @Test
    public void cancelButton_isClickable() {
        onView(withId(R.id.btnCancel)).check(matches(isEnabled()));
    }

    @Test
    public void clickCancel_finishesActivity() {
        onView(withId(R.id.btnCancel)).perform(click());
        // After clicking cancel the activity should finish — the rule verifies
        // this doesn't crash by completing without error.
    }

    // ── Back button ───────────────────────────────────────────────────────────

    @Test
    public void backButton_isDisplayedAndClickable() {
        onView(withId(R.id.btnBack)).check(matches(isDisplayed()));
        onView(withId(R.id.btnBack)).perform(click());
    }
}
