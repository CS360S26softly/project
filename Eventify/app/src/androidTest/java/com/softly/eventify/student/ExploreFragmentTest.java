package com.softly.eventify.student;

import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.ViewMatchers.isChecked;
import static androidx.test.espresso.matcher.ViewMatchers.isDisplayed;
import static androidx.test.espresso.matcher.ViewMatchers.withId;

import androidx.fragment.app.testing.FragmentScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import com.softly.eventify.R;

import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.ArrayList;

@RunWith(AndroidJUnit4.class)
public class ExploreFragmentTest {

    @Test
    public void exploreFragment_displaysRecyclerView_andAllowsTechnologyFilterSelection() {
        FragmentScenario<ExploreFragment> scenario =
                FragmentScenario.launchInContainer(
                        ExploreFragment.class,
                        buildArgs(),
                        R.style.Theme_Eventify
                );

        onView(withId(R.id.rvEvents)).check(matches(isDisplayed()));

        // Filter chips are hidden behind btnFilter — reveal them first
        onView(withId(R.id.btnFilter)).perform(click());
        onView(withId(R.id.chipTechnology)).perform(click());
        onView(withId(R.id.chipTechnology)).check(matches(isChecked()));
        onView(withId(R.id.rvEvents)).check(matches(isDisplayed()));

        scenario.close();
    }

    private static android.os.Bundle buildArgs() {
        ArrayList<String> interests = new ArrayList<>();
        interests.add("TECHNOLOGY");

        android.os.Bundle args = new android.os.Bundle();
        args.putStringArrayList(MainActivity.EXTRA_INTERESTS, interests);
        return args;
    }
}
