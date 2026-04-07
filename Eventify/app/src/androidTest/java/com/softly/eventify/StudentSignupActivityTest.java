package com.softly.eventify;

import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.action.ViewActions.closeSoftKeyboard;
import static androidx.test.espresso.action.ViewActions.replaceText;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.ViewMatchers.withId;
import static org.hamcrest.Matchers.is;

import android.view.View;

import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import com.google.android.material.textfield.TextInputLayout;

import org.hamcrest.Description;
import org.hamcrest.Matcher;
import org.hamcrest.TypeSafeMatcher;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

@RunWith(AndroidJUnit4.class)
public class StudentSignupActivityTest {

    private ActivityScenario<StudentSignupActivity> scenario;

    @Before
    public void setUp() {
        scenario = ActivityScenario.launch(StudentSignupActivity.class);
    }

    @After
    public void tearDown() {
        if (scenario != null) {
            scenario.close();
        }
    }

    @Test
    public void emptyFields_showUnifiedInputLayoutErrors() {
        onView(withId(R.id.btnSignUp)).perform(click());

        onView(withId(R.id.tilFullName))
                .check(matches(hasTextInputLayoutErrorText("Full name is required")));
        onView(withId(R.id.tilEmail))
                .check(matches(hasTextInputLayoutErrorText("Email is required")));
        onView(withId(R.id.tilPassword))
                .check(matches(hasTextInputLayoutErrorText("Password is required")));
        onView(withId(R.id.tilConfirmPassword))
                .check(matches(hasTextInputLayoutErrorText("Please confirm your password")));
    }

    @Test
    public void nonLumsEmail_showsEmailInputLayoutError() {
        // Changed from typeText to replaceText to fix emulator keyboard lag!
        onView(withId(R.id.etFullName)).perform(replaceText("Test User"));
        onView(withId(R.id.etEmail)).perform(replaceText("test@gmail.com"));
        onView(withId(R.id.etPassword)).perform(replaceText("secret123"));
        onView(withId(R.id.etConfirmPassword)).perform(replaceText("secret123"));
        closeSoftKeyboard();

        onView(withId(R.id.btnSignUp)).perform(click());

        onView(withId(R.id.tilEmail))
                .check(matches(hasTextInputLayoutErrorText("Please use a valid LUMS email")));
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
