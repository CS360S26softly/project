package com.softly.eventify.admin;

import android.os.Bundle;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.softly.eventify.R;

/**
 * Admin portal host activity with bottom-navigation between Dashboard, Daily, and Profile tabs.
 */
public class MainActivity extends AppCompatActivity {

    private FrameLayout navDashboardPill, navDailyPill, navProfilePill;
    private TextView navDashboardLabel, navDailyLabel, navProfileLabel;
    private ImageView navDashboardIcon, navDailyIcon, navProfileIcon;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.admin_activity_main);

        navDashboardPill = findViewById(R.id.navDashboardPill);
        navDailyPill = findViewById(R.id.navDailyPill);
        navProfilePill = findViewById(R.id.navProfilePill);

        navDashboardLabel = findViewById(R.id.navDashboardLabel);
        navDailyLabel = findViewById(R.id.navDailyLabel);
        navProfileLabel = findViewById(R.id.navProfileLabel);

        navDashboardIcon = findViewById(R.id.navDashboardIcon);
        navDailyIcon = findViewById(R.id.navDailyIcon);
        navProfileIcon = findViewById(R.id.navProfileIcon);

        findViewById(R.id.navDashboard).setOnClickListener(v -> selectTab(0));
        findViewById(R.id.navDaily).setOnClickListener(v -> selectTab(1));
        findViewById(R.id.navProfile).setOnClickListener(v -> selectTab(2));

        // Default tab
        selectTab(0);
    }

    private void selectTab(int index) {
        // Reset all tabs
        navDashboardPill.setBackground(null);
        navDailyPill.setBackground(null);
        navProfilePill.setBackground(null);

        navDashboardLabel.setTextColor(ContextCompat.getColor(this, R.color.tertiary_text_color));
        navDailyLabel.setTextColor(ContextCompat.getColor(this, R.color.tertiary_text_color));
        navProfileLabel.setTextColor(ContextCompat.getColor(this, R.color.tertiary_text_color));

        // Reset icon colors
        navDashboardIcon.clearColorFilter();
        navDailyIcon.clearColorFilter();
        navProfileIcon.clearColorFilter();

        Fragment selectedFragment = null;

        // Highlight selected tab and instantiate correct fragment
        if (index == 0) {
            navDashboardPill.setBackgroundResource(R.drawable.bg_nav_active);
            navDashboardLabel.setTextColor(ContextCompat.getColor(this, R.color.primary_text_color));
            navDashboardIcon.setColorFilter(ContextCompat.getColor(this, R.color.base_color), android.graphics.PorterDuff.Mode.SRC_IN);
            selectedFragment = new DashboardFragment();
        } else if (index == 1) {
            navDailyPill.setBackgroundResource(R.drawable.bg_nav_active);
            navDailyLabel.setTextColor(ContextCompat.getColor(this, R.color.primary_text_color));
            navDailyIcon.setColorFilter(ContextCompat.getColor(this, R.color.base_color), android.graphics.PorterDuff.Mode.SRC_IN);
            selectedFragment = new DailyFragment();
        } else if (index == 2) {
            navProfilePill.setBackgroundResource(R.drawable.bg_nav_active);
            navProfileLabel.setTextColor(ContextCompat.getColor(this, R.color.primary_text_color));
            navProfileIcon.setColorFilter(ContextCompat.getColor(this, R.color.base_color), android.graphics.PorterDuff.Mode.SRC_IN);
            selectedFragment = new ProfileFragment();
        }

        if (selectedFragment != null) {
            getSupportFragmentManager().beginTransaction()
                    .replace(R.id.fragmentContainer, selectedFragment)
                    .commit();
        }
    }
}
