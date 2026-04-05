package com.softly.eventify.student;

import android.os.Bundle;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.fragment.app.FragmentTransaction;

import com.softly.eventify.R;

import java.util.ArrayList;

/**
 * Student portal main screen.
 * Hosts three tabs: Explore, Calendar, Profile.
 *
 * Receives EXTRA_INTERESTS (ArrayList<String> of Category enum names) from
 * InterestsActivity and forwards them to ExploreFragment for the "Your
 * Interests" filter.
 */
public class MainActivity extends AppCompatActivity {

    public static final String EXTRA_INTERESTS = "interests";

    private static final int NAV_EXPLORE  = 0;
    private static final int NAV_CALENDAR = 1;
    private static final int NAV_PROFILE  = 2;

    private FrameLayout navExplorePill, navCalendarPill, navProfilePill;
    private ImageView   navExploreIcon, navCalendarIcon, navProfileIcon;
    private TextView    navExploreLabel, navCalendarLabel, navProfileLabel;

    private int currentIndex = NAV_EXPLORE;

    // Fragment instances
    private ExploreFragment  exploreFragment;
    private CalendarFragment calendarFragment;
    private ProfileFragment  profileFragment;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.student_activity_main);

        // Retrieve interests forwarded from InterestsActivity
        ArrayList<String> interests = getIntent().getStringArrayListExtra(EXTRA_INTERESTS);
        if (interests == null) interests = new ArrayList<>();

        exploreFragment  = ExploreFragment.newInstance(interests);
        calendarFragment = new CalendarFragment();
        profileFragment  = new ProfileFragment();

        bindNavViews();
        setupNavClicks();

        if (savedInstanceState == null) {
            showFragment(NAV_EXPLORE);
        }
    }

    private void bindNavViews() {
        navExplorePill  = findViewById(R.id.navExplorePill);
        navCalendarPill = findViewById(R.id.navCalendarPill);
        navProfilePill  = findViewById(R.id.navProfilePill);

        navExploreIcon  = findViewById(R.id.navExploreIcon);
        navCalendarIcon = findViewById(R.id.navCalendarIcon);
        navProfileIcon  = findViewById(R.id.navProfileIcon);

        navExploreLabel  = findViewById(R.id.navExploreLabel);
        navCalendarLabel = findViewById(R.id.navCalendarLabel);
        navProfileLabel  = findViewById(R.id.navProfileLabel);
    }

    private void setupNavClicks() {
        findViewById(R.id.navExplore).setOnClickListener(v  -> showFragment(NAV_EXPLORE));
        findViewById(R.id.navCalendar).setOnClickListener(v -> showFragment(NAV_CALENDAR));
        findViewById(R.id.navProfile).setOnClickListener(v  -> showFragment(NAV_PROFILE));
    }

    private void showFragment(int index) {
        currentIndex = index;

        // Clear any overlays pushed via addToBackStack (LikedFragment, HappeningTodayFragment)
        getSupportFragmentManager().popBackStackImmediate(
                null, FragmentManager.POP_BACK_STACK_INCLUSIVE);

        Fragment[] fragments = { exploreFragment, calendarFragment, profileFragment };
        getSupportFragmentManager().beginTransaction()
                .replace(R.id.fragmentContainer, fragments[index])
                .commit();

        updateNavAppearance(index);
    }

    /** Push the LikedFragment over the current tab content (back-stackable). */
    public void showLiked() {
        getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.fragmentContainer, new LikedFragment())
                .addToBackStack(null)
                .commit();
    }

    /** Push the HappeningTodayFragment when the today card is tapped. */
    public void showHappeningToday() {
        getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.fragmentContainer, new HappeningTodayFragment())
                .addToBackStack(null)
                .commit();
    }

    private void updateNavAppearance(int activeIndex) {
        FrameLayout[] pills  = { navExplorePill,  navCalendarPill,  navProfilePill  };
        ImageView[]   icons  = { navExploreIcon,  navCalendarIcon,  navProfileIcon  };
        TextView[]    labels = { navExploreLabel, navCalendarLabel, navProfileLabel };

        int activeIconColor  = getColor(R.color.base_color);
        int inactiveColor    = getColor(R.color.tertiary_text_color);
        int activeLabelColor = getColor(R.color.primary_text_color);

        for (int i = 0; i < pills.length; i++) {
            boolean active = i == activeIndex;
            pills[i].setBackgroundResource(active ? R.drawable.bg_nav_active : 0);
            icons[i].setColorFilter(active ? activeIconColor : inactiveColor);
            labels[i].setTextColor(active ? activeLabelColor : inactiveColor);
        }
    }
}
