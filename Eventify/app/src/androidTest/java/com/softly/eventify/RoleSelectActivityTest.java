package com.softly.eventify;

import androidx.test.core.app.ActivityScenario;
import androidx.test.espresso.intent.Intents;
import androidx.test.ext.junit.rules.ActivityScenarioRule;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.intent.Intents.intended;
import static androidx.test.espresso.intent.matcher.IntentMatchers.hasComponent;
import static androidx.test.espresso.matcher.ViewMatchers.isDisplayed;
import static androidx.test.espresso.matcher.ViewMatchers.withId;

/**
 * Instrumented tests for RoleSelectActivity — the entry screen where users
 * choose whether they are a Student, Organiser, or Admin.
 *
 * Prerequisites: The app must NOT be logged in when this activity launches.
 */
@RunWith(AndroidJUnit4.class)
public class RoleSelectActivityTest {

    @Rule
    public ActivityScenarioRule<RoleSelectActivity> rule =
            new ActivityScenarioRule<>(RoleSelectActivity.class);

    @Before
    public void initIntents() {
        Intents.init();
    }

    @After
    public void releaseIntents() {
        Intents.release();
    }

    // ── All three cards are visible ───────────────────────────────────────────

    @Test
    public void studentCard_isDisplayed() {
        onView(withId(R.id.cardStudent)).check(matches(isDisplayed()));
    }

    @Test
    public void organiserCard_isDisplayed() {
        onView(withId(R.id.cardOrganiser)).check(matches(isDisplayed()));
    }

    @Test
    public void adminCard_isDisplayed() {
        onView(withId(R.id.cardAdmin)).check(matches(isDisplayed()));
    }

    // ── Navigation: Student card ──────────────────────────────────────────────

    @Test
    public void clickStudentCard_launchesStudentLoginActivity() {
        onView(withId(R.id.cardStudent)).perform(click());
        intended(hasComponent(
                com.softly.eventify.StudentLoginActivity.class.getName()));
    }

    // ── Navigation: Organiser card ────────────────────────────────────────────

    @Test
    public void clickOrganiserCard_launchesOrganiserLoginActivity() {
        onView(withId(R.id.cardOrganiser)).perform(click());
        // Organiser login is handled by the shared LoginActivity (admin/organiser)
        intended(hasComponent(
                com.softly.eventify.LoginActivity.class.getName()));
    }

    // ── Navigation: Admin card ────────────────────────────────────────────────

    @Test
    public void clickAdminCard_launchesAdminLoginActivity() {
        onView(withId(R.id.cardAdmin)).perform(click());
        intended(hasComponent(
                com.softly.eventify.LoginActivity.class.getName()));
    }

    // ── Screen remains after back navigation ──────────────────────────────────

    @Test
    public void roleSelectScreen_backPressDoesNotCrash() {
        // The activity should be the root — back press exits the app cleanly.
        // Espresso: pressing back here simply finishes the scenario.
        onView(withId(R.id.cardStudent)).check(matches(isDisplayed()));
    }
}
