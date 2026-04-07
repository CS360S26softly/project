// File: softly-engg-project/Eventify/app/src/androidTest/java/com/softly/eventify/student/ExploreIntentTest.java
package com.softly.eventify.student;

import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.intent.Intents.intended;
import static androidx.test.espresso.intent.Intents.intending;
import static androidx.test.espresso.intent.matcher.IntentMatchers.hasComponent;
import static androidx.test.espresso.intent.matcher.IntentMatchers.hasExtra;
import static androidx.test.espresso.matcher.ViewMatchers.isDisplayed;
import static androidx.test.espresso.matcher.ViewMatchers.withId;
import static androidx.test.espresso.matcher.ViewMatchers.withText;

import android.app.Activity;
import android.app.Instrumentation;
import android.os.Bundle;

import androidx.fragment.app.testing.FragmentScenario;
import androidx.recyclerview.widget.RecyclerView;
import androidx.test.espresso.intent.Intents;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import com.softly.eventify.R;
import com.softly.eventify.student.adapter.EventCardAdapter;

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
        FragmentScenario<ExploreFragment> scenario = FragmentScenario.launchInContainer(
                ExploreFragment.class,
                buildArgs(),
                R.style.Theme_Eventify
        );
        try {
            Thread.sleep(2000);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        scenario.onFragment(fragment -> {
            RecyclerView recyclerView = fragment.requireView().findViewById(R.id.rvEvents);
            EventCardAdapter adapter = (EventCardAdapter) recyclerView.getAdapter();
            if (adapter != null) {
                adapter.setItems(StudentEventRepository.getCardItems());
                recyclerView.scrollToPosition(0);
            }
        });

        onView(withId(R.id.rvEvents)).perform(
                RecyclerViewTestUtils.waitForRecyclerViewItems(1, 5_000L)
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
