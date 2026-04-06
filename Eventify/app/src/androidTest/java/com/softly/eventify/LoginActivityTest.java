package com.softly.eventify;

import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.action.ViewActions.closeSoftKeyboard;
import static androidx.test.espresso.action.ViewActions.typeText;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.ViewMatchers.withId;
import static org.hamcrest.Matchers.is;

import android.content.Context;
import android.content.Intent;
import android.view.View;

import androidx.test.core.app.ActivityScenario;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import com.google.android.material.textfield.TextInputLayout;

import org.hamcrest.Description;
import org.hamcrest.Matcher;
import org.hamcrest.TypeSafeMatcher;
import org.junit.After;
import org.junit.Test;
import org.junit.runner.RunWith;

@RunWith(AndroidJUnit4.class)
public class LoginActivityTest {

    private ActivityScenario<LoginActivity> scenario;

    @After
    public void tearDown() {
        if (scenario != null) {
            scenario.close();
        }
    }

    @Test
    public void adminLogin_emptyFields_showUnifiedInputLayoutErrors() {
        scenario = ActivityScenario.launch(buildIntent(LoginActivity.ROLE_ADMIN));

        onView(withId(R.id.btnSignIn)).perform(click());

        onView(withId(R.id.tilEmail))
                .check(matches(hasTextInputLayoutErrorText("Email is required")));
        onView(withId(R.id.tilPassword))
                .check(matches(hasTextInputLayoutErrorText("Password is required")));
    }

    @Test
    public void organiserLogin_invalidEmail_showsEmailValidationError() {
        scenario = ActivityScenario.launch(buildIntent(LoginActivity.ROLE_ORGANISER));

        onView(withId(R.id.etEmail)).perform(typeText("bad-email"));
        onView(withId(R.id.etPassword)).perform(typeText("secret123"));
        closeSoftKeyboard();

        onView(withId(R.id.btnSignIn)).perform(click());

        onView(withId(R.id.tilEmail))
                .check(matches(hasTextInputLayoutErrorText("Enter a valid email address")));
    }

    private Intent buildIntent(String role) {
        Context context = ApplicationProvider.getApplicationContext();
        Intent intent = new Intent(context, LoginActivity.class);
        intent.putExtra(LoginActivity.EXTRA_ROLE, role);
        return intent;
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
