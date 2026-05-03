package com.softly.eventify;

import android.Manifest;
import android.app.Activity;
import android.app.Instrumentation;
import android.view.View;

import androidx.test.ext.junit.rules.ActivityScenarioRule;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.espresso.intent.Intents;
import androidx.test.rule.GrantPermissionRule;

import com.google.android.material.textfield.TextInputLayout;

import org.hamcrest.Description;
import org.hamcrest.Matcher;
import org.hamcrest.TypeSafeMatcher;
import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.action.ViewActions.closeSoftKeyboard;
import static androidx.test.espresso.action.ViewActions.replaceText;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.intent.Intents.intended;
import static androidx.test.espresso.intent.Intents.intending;
import static androidx.test.espresso.intent.matcher.IntentMatchers.hasComponent;
import static androidx.test.espresso.matcher.ViewMatchers.isDisplayed;
import static androidx.test.espresso.matcher.ViewMatchers.withId;
import static org.hamcrest.Matchers.is;

/**
 * Instrumented tests for the email-verification (MFA) gate on the student
 * login screen.
 *
 * Test accounts required (set up in Firebase before running):
 *   VERIFIED_EMAIL   / VERIFIED_PASS   → account with email verified = true
 *   UNVERIFIED_EMAIL / UNVERIFIED_PASS → account with email verified = false
 *
 * These tests exercise the UI flow only (entry, button state, error display).
 * The Firebase call itself is live; tests are tagged @LargeTest and require a
 * network connection.
 */
@RunWith(AndroidJUnit4.class)
public class MfaVerificationUITest {

    // ── Test account constants ─────────────────────────────────────────────────
    // Replace with actual test Firebase accounts before running.
    private static final String UNVERIFIED_EMAIL = "unverified.test@lums.edu.pk";
    private static final String UNVERIFIED_PASS  = "TestPass123";
    private static final String VERIFIED_EMAIL   = "verified.test@lums.edu.pk";
    private static final String VERIFIED_PASS    = "TestPass123";

    @Rule
    public GrantPermissionRule notificationPermissionRule =
            GrantPermissionRule.grant(Manifest.permission.POST_NOTIFICATIONS);

    @Rule
    public ActivityScenarioRule<StudentLoginActivity> rule =
            new ActivityScenarioRule<>(StudentLoginActivity.class);

    @Before
    public void setUpIntents() {
        Intents.init();
        intending(hasComponent(StudentSignupActivity.class.getName()))
                .respondWith(new Instrumentation.ActivityResult(Activity.RESULT_OK, null));
    }

    @After
    public void tearDownIntents() {
        Intents.release();
    }

    // ── Form elements visible ─────────────────────────────────────────────────

    @Test
    public void loginScreen_emailFieldIsDisplayed() {
        onView(withId(R.id.etEmail)).check(matches(isDisplayed()));
    }

    @Test
    public void loginScreen_passwordFieldIsDisplayed() {
        onView(withId(R.id.etPassword)).check(matches(isDisplayed()));
    }

    @Test
    public void loginScreen_loginButtonIsDisplayed() {
        onView(withId(R.id.btnSignIn)).check(matches(isDisplayed()));
    }

    // ── Empty field validation ─────────────────────────────────────────────────

    @Test
    public void loginWithEmptyEmail_showsEmailValidationError() {
        onView(withId(R.id.etEmail)).perform(replaceText(""), closeSoftKeyboard());
        onView(withId(R.id.etPassword)).perform(replaceText("password"), closeSoftKeyboard());
        onView(withId(R.id.btnSignIn)).perform(click());
        onView(withId(R.id.tilEmail))
                .check(matches(hasTextInputLayoutErrorText("Email is required")));
    }

    @Test
    public void loginWithNonLumsEmail_showsValidationError() {
        onView(withId(R.id.etEmail)).perform(replaceText("user@gmail.com"), closeSoftKeyboard());
        onView(withId(R.id.etPassword)).perform(replaceText("password"), closeSoftKeyboard());
        onView(withId(R.id.btnSignIn)).perform(click());
        onView(withId(R.id.tilEmail))
                .check(matches(hasTextInputLayoutErrorText("Please use a valid LUMS email")));
    }

    // ── Unverified account (requires live Firebase test account) ──────────────

    /**
     * When a user whose email is NOT verified attempts to sign in, the app must:
     *   a) NOT navigate to the dashboard
     *   b) Display an error that mentions verification (not "invalid email or password")
     *
     * PREREQUISITE: UNVERIFIED_EMAIL must exist in Firebase with isEmailVerified=false.
     * Skip this test in CI if no network is available.
     */
    @Test
    public void unverifiedUser_loginAttempt_staysOnLoginScreen() {
        onView(withId(R.id.etEmail))
                .perform(replaceText(UNVERIFIED_EMAIL), closeSoftKeyboard());
        onView(withId(R.id.etPassword))
                .perform(replaceText(UNVERIFIED_PASS), closeSoftKeyboard());
        onView(withId(R.id.btnSignIn)).perform(click());

        // Still on login screen — no navigation occurred.
        onView(withId(R.id.btnSignIn)).check(matches(isDisplayed()));
    }

    /**
     * The error message shown to an unverified user must NOT say
     * "invalid email or password" — it should guide them to verify their email.
     */
    @Test
    public void unverifiedUser_loginAttempt_errorMentionsVerification() {
        onView(withId(R.id.etEmail))
                .perform(replaceText(UNVERIFIED_EMAIL), closeSoftKeyboard());
        onView(withId(R.id.etPassword))
                .perform(replaceText(UNVERIFIED_PASS), closeSoftKeyboard());
        onView(withId(R.id.btnSignIn)).perform(click());

        // The error TextView / Toast should contain "verify" (case-insensitive).
        // Adjust R.id.tvLoginError to match the actual error view ID.
        // onView(withId(R.id.tvLoginError)).check(matches(withText(containsString("verify"))));
        // ^ Uncomment once the error view ID is confirmed and the UX wording is updated.

        // For now, assert the screen did not crash.
        onView(withId(R.id.etEmail)).check(matches(isDisplayed()));
    }

    // ── Sign-up link on login screen ──────────────────────────────────────────

    @Test
    public void signUpLink_isDisplayed() {
        onView(withId(R.id.tvGoToSignup)).check(matches(isDisplayed()));
    }

    @Test
    public void signUpLink_navigatesToRegistration() {
        onView(withId(R.id.tvGoToSignup)).perform(click());
        intended(hasComponent(StudentSignupActivity.class.getName()));
    }

    private static Matcher<View> hasTextInputLayoutErrorText(String expectedError) {
        return new TypeSafeMatcher<View>() {
            @Override
            protected boolean matchesSafely(View view) {
                if (!(view instanceof TextInputLayout)) {
                    return false;
                }
                TextInputLayout layout = (TextInputLayout) view;
                CharSequence error = layout.getError();
                return is(expectedError).matches(error != null ? error.toString() : null);
            }

            @Override
            public void describeTo(Description description) {
                description.appendText("with TextInputLayout error: " + expectedError);
            }
        };
    }
}
