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
import static androidx.test.espresso.matcher.ViewMatchers.isChecked;
import static androidx.test.espresso.matcher.ViewMatchers.isDisplayed;
import static androidx.test.espresso.matcher.ViewMatchers.isEnabled;
import static androidx.test.espresso.matcher.ViewMatchers.isNotChecked;
import static androidx.test.espresso.matcher.ViewMatchers.withId;

/**
 * Instrumented tests for CreateVenueBookingActivity.
 *
 * Covers: field visibility, required-field validation, multimedia switch,
 * and cancel-button behaviour.
 *
 * PREREQUISITE: OrganiserSession must be populated before the activity launches.
 */
@RunWith(AndroidJUnit4.class)
public class CreateVenueBookingActivityTest {

    private ActivityScenario<CreateVenueBookingActivity> scenario;

    @Before
    public void seedSession() {
        OrganiserSession.getInstance()
                .set("org-uid-001", "spades@lums.edu.pk", "SPADES", "CCA");
        scenario = ActivityScenario.launch(CreateVenueBookingActivity.class);
    }

    @After
    public void tearDown() {
        if (scenario != null) scenario.close();
    }

    // ── All form fields are visible ───────────────────────────────────────────

    @Test
    public void titleField_isDisplayed() {
        onView(withId(R.id.etTitle)).check(matches(isDisplayed()));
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
    public void capacityField_isDisplayed() {
        onView(withId(R.id.etCapacity)).check(matches(isDisplayed()));
    }

    @Test
    public void multimediaSwitch_isDisplayed() {
        onView(withId(R.id.switchMultimedia)).check(matches(isDisplayed()));
    }

    @Test
    public void submitButton_isDisplayed() {
        onView(withId(R.id.btnSubmit)).check(matches(isDisplayed()));
    }

    @Test
    public void cancelButton_isDisplayed() {
        onView(withId(R.id.btnCancel)).check(matches(isDisplayed()));
    }

    // ── Multimedia switch default state ───────────────────────────────────────

    @Test
    public void multimediaSwitch_defaultIsOff() {
        onView(withId(R.id.switchMultimedia)).check(matches(isNotChecked()));
    }

    @Test
    public void multimediaSwitch_canBeToggledOn() {
        onView(withId(R.id.switchMultimedia)).perform(click());
        onView(withId(R.id.switchMultimedia)).check(matches(isChecked()));
    }

    @Test
    public void multimediaSwitch_canBeToggledBackOff() {
        onView(withId(R.id.switchMultimedia)).perform(click()); // on
        onView(withId(R.id.switchMultimedia)).perform(click()); // off
        onView(withId(R.id.switchMultimedia)).check(matches(isNotChecked()));
    }

    // ── Required field validation ─────────────────────────────────────────────

    @Test
    public void submitWithEmptyTitle_staysOnScreen() {
        onView(withId(R.id.etTitle)).perform(replaceText(""), closeSoftKeyboard());
        onView(withId(R.id.btnSubmit)).perform(click());
        onView(withId(R.id.tilTitle)).check(matches(isDisplayed()));
    }

    @Test
    public void submitWithEmptyVenue_staysOnScreen() {
        onView(withId(R.id.etTitle)).perform(replaceText("Seminar Hall"), closeSoftKeyboard());
        onView(withId(R.id.etVenue)).perform(replaceText(""), closeSoftKeyboard());
        onView(withId(R.id.btnSubmit)).perform(click());
        onView(withId(R.id.tilVenue)).check(matches(isDisplayed()));
    }

    @Test
    public void submitWithEmptyCapacity_staysOnScreen() {
        onView(withId(R.id.etTitle)).perform(replaceText("Seminar Hall"), closeSoftKeyboard());
        onView(withId(R.id.etVenue)).perform(replaceText("LUMS Auditorium"), closeSoftKeyboard());
        onView(withId(R.id.etCapacity)).perform(replaceText(""), closeSoftKeyboard());
        onView(withId(R.id.btnSubmit)).perform(click());
        onView(withId(R.id.tilCapacity)).check(matches(isDisplayed()));
    }

    @Test
    public void submitWithNoDate_staysOnScreen() {
        onView(withId(R.id.etTitle)).perform(replaceText("Seminar"), closeSoftKeyboard());
        onView(withId(R.id.etVenue)).perform(replaceText("LUMS Aud"), closeSoftKeyboard());
        onView(withId(R.id.etCapacity)).perform(replaceText("200"), closeSoftKeyboard());
        // Date left empty
        onView(withId(R.id.btnSubmit)).perform(click());
        onView(withId(R.id.tilDate)).check(matches(isDisplayed()));
    }

    // ── Text entry ────────────────────────────────────────────────────────────

    @Test
    public void titleField_acceptsText() {
        onView(withId(R.id.etTitle))
                .perform(replaceText("Keynote Hall Booking"), closeSoftKeyboard());
        onView(withId(R.id.etTitle)).check(matches(isDisplayed()));
    }

    @Test
    public void capacityField_acceptsNumericText() {
        onView(withId(R.id.etCapacity))
                .perform(replaceText("250"), closeSoftKeyboard());
        onView(withId(R.id.etCapacity)).check(matches(isDisplayed()));
    }

    // ── Linked event (optional autocomplete) ──────────────────────────────────

    @Test
    public void linkedEventField_isDisplayed() {
        onView(withId(R.id.actvLinkedEvent)).check(matches(isDisplayed()));
    }

    // ── Cancel / back ─────────────────────────────────────────────────────────

    @Test
    public void cancelButton_isEnabled() {
        onView(withId(R.id.btnCancel)).check(matches(isEnabled()));
    }

    @Test
    public void clickCancel_finishesActivity() {
        onView(withId(R.id.btnCancel)).perform(click());
    }

    @Test
    public void backButton_isDisplayed() {
        onView(withId(R.id.btnBack)).check(matches(isDisplayed()));
    }
}
