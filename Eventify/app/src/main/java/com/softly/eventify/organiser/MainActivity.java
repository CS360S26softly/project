package com.softly.eventify.organiser;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.fragment.app.FragmentTransaction;

import com.softly.eventify.R;

/**
 * Organiser portal host activity with bottom-navigation between Dashboard, Requests, Analytics, and Profile.
 */
public class MainActivity extends AppCompatActivity {

    private static final int NAV_HOME      = 0;
    private static final int NAV_REQUEST   = 1;
    private static final int NAV_ANALYTICS = 2;
    private static final int NAV_PROFILE   = 3;

    // Pill containers (the oval active indicator)
    private FrameLayout navHomePill, navRequestPill, navAnalyticsPill, navProfilePill;

    // Icons
    private ImageView navHomeIcon, navRequestIcon, navAnalyticsIcon, navProfileIcon;

    // Labels
    private TextView navHomeLabel, navRequestLabel, navAnalyticsLabel, navProfileLabel;

    // Fragment instances (lazy-created, retained on config change via fragment manager)
    private final Fragment[] fragments = {
            new DashboardFragment(),
            new RequestFragment(),
            new AnalyticsFragment(),
            new ProfileFragment()
    };

    private int currentIndex = NAV_HOME;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.organiser_activity_main);

        bindNavViews();
        setupNavClicks();

        if (savedInstanceState == null) {
            showFragment(NAV_HOME);
        }
    }

    private void bindNavViews() {
        navHomePill      = findViewById(R.id.navHomePill);
        navRequestPill   = findViewById(R.id.navRequestPill);
        navAnalyticsPill = findViewById(R.id.navAnalyticsPill);
        navProfilePill   = findViewById(R.id.navProfilePill);

        navHomeIcon      = findViewById(R.id.navHomeIcon);
        navRequestIcon   = findViewById(R.id.navRequestIcon);
        navAnalyticsIcon = findViewById(R.id.navAnalyticsIcon);
        navProfileIcon   = findViewById(R.id.navProfileIcon);

        navHomeLabel      = findViewById(R.id.navHomeLabel);
        navRequestLabel   = findViewById(R.id.navRequestLabel);
        navAnalyticsLabel = findViewById(R.id.navAnalyticsLabel);
        navProfileLabel   = findViewById(R.id.navProfileLabel);
    }

    private void setupNavClicks() {
        findViewById(R.id.navHome).setOnClickListener(v      -> showFragment(NAV_HOME));
        findViewById(R.id.navRequest).setOnClickListener(v   -> showFragment(NAV_REQUEST));
        findViewById(R.id.navAnalytics).setOnClickListener(v -> showFragment(NAV_ANALYTICS));
        findViewById(R.id.navProfile).setOnClickListener(v   -> showFragment(NAV_PROFILE));
    }

    private void showFragment(int index) {
        if (index == currentIndex && getSupportFragmentManager().findFragmentById(R.id.fragmentContainer) != null) {
            return;
        }
        currentIndex = index;

        FragmentManager fm = getSupportFragmentManager();
        FragmentTransaction ft = fm.beginTransaction();
        ft.replace(R.id.fragmentContainer, fragments[index]);
        ft.commit();

        updateNavAppearance(index);
    }

    private void updateNavAppearance(int activeIndex) {
        FrameLayout[] pills  = { navHomePill, navRequestPill, navAnalyticsPill, navProfilePill };
        ImageView[]   icons  = { navHomeIcon, navRequestIcon, navAnalyticsIcon, navProfileIcon };
        TextView[]    labels = { navHomeLabel, navRequestLabel, navAnalyticsLabel, navProfileLabel };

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
