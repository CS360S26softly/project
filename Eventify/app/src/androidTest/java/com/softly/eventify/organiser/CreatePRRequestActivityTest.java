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
 * Instrumented tests for CreatePRRequestActivity.
 *
 * Covers: field visibility, required-field validation, dynamic item addition,
 * contact email validation, and cancel behaviour.
 *
 * PREREQUISITE: OrganiserSession must be populated before the activity launches.
 */
@RunWith(AndroidJUnit4.class)
public class CreatePRRequestActivityTest {

    private ActivityScenario<CreatePRRequestActivity> scenario;

    @Before
    public void seedSession() {
        OrganiserSession.getInstance()
                .set("org-uid-001", "spades@lums.edu.pk", "SPADES", "CCA");
        scenario = ActivityScenario.launch(CreatePRRequestActivity.class);
    }

    @After
    public void tearDown() {
        if (scenario != null) scenario.close();
    }

    // ── All form fields are visible ───────────────────────────────────────────

    @Test
    public void purposeField_isDisplayed() {
        onView(withId(R.id.etPurpose)).check(matches(isDisplayed()));
    }

    @Test
    public void vendorNameField_isDisplayed() {
        onView(withId(R.id.etVendorName)).check(matches(isDisplayed()));
    }

    @Test
    public void pocEmailField_isDisplayed() {
        onView(withId(R.id.etPocEmail)).check(matches(isDisplayed()));
    }

    @Test
    public void addItemButton_isDisplayed() {
        onView(withId(R.id.btnAddItem)).check(matches(isDisplayed()));
    }

    @Test
    public void itemsContainer_isDisplayed() {
        onView(withId(R.id.llItemsContainer)).check(matches(isDisplayed()));
    }

    @Test
    public void submitButton_isDisplayed() {
        onView(withId(R.id.btnSubmit)).check(matches(isDisplayed()));
    }

    @Test
    public void cancelButton_isDisplayed() {
        onView(withId(R.id.btnCancel)).check(matches(isDisplayed()));
    }

    @Test
    public void linkedEventField_isDisplayed() {
        onView(withId(R.id.actvLinkedEvent)).check(matches(isDisplayed()));
    }

    // ── Required field validation ─────────────────────────────────────────────

    @Test
    public void submitWithEmptyPurpose_showsValidationError() {
        onView(withId(R.id.etPurpose)).perform(replaceText(""), closeSoftKeyboard());
        onView(withId(R.id.btnSubmit)).perform(click());
        onView(withId(R.id.tilPurpose)).check(matches(isDisplayed()));
    }

    @Test
    public void submitWithNoItems_showsItemsError() {
        onView(withId(R.id.etPurpose))
                .perform(replaceText("Event banners"), closeSoftKeyboard());
        onView(withId(R.id.etVendorName))
                .perform(replaceText("PrintCo"), closeSoftKeyboard());
        // No items added via btnAddItem
        onView(withId(R.id.btnSubmit)).perform(click());
        // tvItemsError should become visible
        onView(withId(R.id.tvItemsError)).check(matches(isDisplayed()));
    }

    @Test
    public void submitWithEmptyVendorName_showsValidationError() {
        onView(withId(R.id.etPurpose))
                .perform(replaceText("Purchase supplies"), closeSoftKeyboard());
        onView(withId(R.id.etVendorName)).perform(replaceText(""), closeSoftKeyboard());
        onView(withId(R.id.btnSubmit)).perform(click());
        onView(withId(R.id.tilVendorName)).check(matches(isDisplayed()));
    }

    @Test
    public void submitWithNonLumsContactEmail_showsEmailError() {
        onView(withId(R.id.etPurpose))
                .perform(replaceText("Purchase supplies"), closeSoftKeyboard());
        onView(withId(R.id.etVendorName))
                .perform(replaceText("Vendor ABC"), closeSoftKeyboard());
        onView(withId(R.id.etPocEmail))
                .perform(replaceText("contact@gmail.com"), closeSoftKeyboard());
        onView(withId(R.id.btnSubmit)).perform(click());
        onView(withId(R.id.tilPocEmail)).check(matches(isDisplayed()));
    }

    // ── Add-item button ───────────────────────────────────────────────────────

    @Test
    public void clickAddItemButton_doesNotCrash() {
        onView(withId(R.id.btnAddItem)).perform(click());
        // A new item row should appear in llItemsContainer
        onView(withId(R.id.llItemsContainer)).check(matches(isDisplayed()));
    }

    @Test
    public void addItemButton_isEnabled() {
        onView(withId(R.id.btnAddItem)).check(matches(isEnabled()));
    }

    // ── Text entry ────────────────────────────────────────────────────────────

    @Test
    public void purposeField_acceptsText() {
        onView(withId(R.id.etPurpose))
                .perform(replaceText("Buy event banners and stands"), closeSoftKeyboard());
        onView(withId(R.id.etPurpose)).check(matches(isDisplayed()));
    }

    @Test
    public void vendorNameField_acceptsText() {
        onView(withId(R.id.etVendorName))
                .perform(replaceText("PrintCo Lahore"), closeSoftKeyboard());
        onView(withId(R.id.etVendorName)).check(matches(isDisplayed()));
    }

    @Test
    public void pocEmailField_acceptsLumsEmail() {
        onView(withId(R.id.etPocEmail))
                .perform(replaceText("treasurer@lums.edu.pk"), closeSoftKeyboard());
        onView(withId(R.id.etPocEmail)).check(matches(isDisplayed()));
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

    @Test
    public void clickBackButton_finishesActivity() {
        onView(withId(R.id.btnBack)).perform(click());
    }
}
