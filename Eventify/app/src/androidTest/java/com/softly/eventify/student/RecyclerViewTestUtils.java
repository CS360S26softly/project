// File: softly-engg-project/Eventify/app/src/androidTest/java/com/softly/eventify/student/RecyclerViewTestUtils.java
package com.softly.eventify.student;

import android.view.View;
import android.widget.TextView;

import androidx.recyclerview.widget.RecyclerView;
import androidx.test.espresso.PerformException;
import androidx.test.espresso.UiController;
import androidx.test.espresso.ViewAction;
import androidx.test.espresso.matcher.ViewMatchers;
import androidx.test.espresso.util.HumanReadables;
import androidx.test.espresso.util.TreeIterables;

import org.hamcrest.Matcher;

final class RecyclerViewTestUtils {

    private RecyclerViewTestUtils() {
    }

    static ViewAction waitForRecyclerViewItems(final int minimumItemCount, final long timeoutMs) {
        return new ViewAction() {
            @Override
            public Matcher<View> getConstraints() {
                return ViewMatchers.isAssignableFrom(RecyclerView.class);
            }

            @Override
            public String getDescription() {
                return "wait for RecyclerView to contain at least " + minimumItemCount + " items";
            }

            @Override
            public void perform(UiController uiController, View view) {
                RecyclerView recyclerView = (RecyclerView) view;
                long endTime = System.currentTimeMillis() + timeoutMs;

                while (System.currentTimeMillis() < endTime) {
                    RecyclerView.Adapter<?> adapter = recyclerView.getAdapter();
                    if (adapter != null && adapter.getItemCount() >= minimumItemCount) {
                        uiController.loopMainThreadUntilIdle();
                        return;
                    }
                    uiController.loopMainThreadForAtLeast(100);
                }

                throw new PerformException.Builder()
                        .withActionDescription(getDescription())
                        .withViewDescription(HumanReadables.describe(view))
                        .build();
            }
        };
    }

    static ViewAction scrollToItemWithText(final String targetText, final long timeoutMs) {
        return new ViewAction() {
            @Override
            public Matcher<View> getConstraints() {
                return ViewMatchers.isAssignableFrom(RecyclerView.class);
            }

            @Override
            public String getDescription() {
                return "scroll RecyclerView until a visible item contains text: " + targetText;
            }

            @Override
            public void perform(UiController uiController, View view) {
                RecyclerView recyclerView = (RecyclerView) view;
                waitForRecyclerViewItems(1, timeoutMs).perform(uiController, view);

                RecyclerView.Adapter<?> adapter = recyclerView.getAdapter();
                if (adapter == null) {
                    throw new PerformException.Builder()
                            .withActionDescription(getDescription())
                            .withViewDescription(HumanReadables.describe(view))
                            .build();
                }

                for (int position = 0; position < adapter.getItemCount(); position++) {
                    recyclerView.scrollToPosition(position);
                    uiController.loopMainThreadUntilIdle();
                    if (hasVisibleDescendantWithText(recyclerView, targetText)) {
                        return;
                    }
                }

                throw new PerformException.Builder()
                        .withActionDescription(getDescription())
                        .withViewDescription(HumanReadables.describe(view))
                        .build();
            }
        };
    }

    static ViewAction waitForView(final Matcher<View> viewMatcher, final long timeoutMs) {
        return new ViewAction() {
            @Override
            public Matcher<View> getConstraints() {
                return ViewMatchers.isRoot();
            }

            @Override
            public String getDescription() {
                return "wait for a view matching: " + viewMatcher;
            }

            @Override
            public void perform(UiController uiController, View view) {
                long endTime = System.currentTimeMillis() + timeoutMs;

                do {
                    for (View child : TreeIterables.breadthFirstViewTraversal(view)) {
                        if (viewMatcher.matches(child)) {
                            return;
                        }
                    }
                    uiController.loopMainThreadForAtLeast(100);
                } while (System.currentTimeMillis() < endTime);

                throw new PerformException.Builder()
                        .withActionDescription(getDescription())
                        .withViewDescription(HumanReadables.describe(view))
                        .build();
            }
        };
    }

    private static boolean hasVisibleDescendantWithText(RecyclerView recyclerView, String targetText) {
        for (int i = 0; i < recyclerView.getChildCount(); i++) {
            View child = recyclerView.getChildAt(i);
            for (View descendant : TreeIterables.breadthFirstViewTraversal(child)) {
                if (descendant instanceof TextView) {
                    CharSequence text = ((TextView) descendant).getText();
                    if (targetText.contentEquals(text)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }
}
