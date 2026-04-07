package com.softly.eventify.student;

import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.intent.Intents.intended;
import static androidx.test.espresso.intent.Intents.intending;
import static androidx.test.espresso.intent.matcher.IntentMatchers.hasComponent;
import static androidx.test.espresso.intent.matcher.IntentMatchers.hasExtra;
import static androidx.test.espresso.matcher.ViewMatchers.isDisplayed;
import static androidx.test.espresso.matcher.ViewMatchers.withText;

import android.app.Activity;
import android.app.Instrumentation;
import android.os.Bundle;

import androidx.fragment.app.testing.FragmentScenario;
import androidx.test.espresso.intent.Intents;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import com.softly.eventify.R;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.ArrayList;

@RunWith(AndroidJUnit4.class)
public class ExploreIntentTest {

    @Before
    public void setUp() {
        Intents.init();
        intending(hasComponent(EventDetailActivity.class.getName()))
                .respondWith(new Instrumentation.ActivityResult(Activity.RESULT_OK, null));
    }

    @After
    public void tearDown() {
        Intents.release();
    }

    @Test
    public void tappingEventCard_launchesEventDetailWithCorrectExtra() {
        FragmentScenario.launchInContainer(
                ExploreFragment.class,
                buildArgs(),
                R.style.Theme_Eventify
        );

        onView(withText("PaFi")).check(matches(isDisplayed()));
        onView(withText("PaFi")).perform(click());

        intended(hasComponent(EventDetailActivity.class.getName()));
        intended(hasExtra(EventDetailActivity.EXTRA_EVENT_TITLE, "PaFi"));
    }

    private static Bundle buildArgs() {
        ArrayList<String> interests = new ArrayList<>();
        interests.add("TECHNOLOGY");

        Bundle args = new Bundle();
        args.putStringArrayList(MainActivity.EXTRA_INTERESTS, interests);
        return args;
    }
}
