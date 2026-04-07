package com.softly.eventify.organiser;

import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.widget.ImageButton;
import android.widget.RatingBar;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.softly.eventify.R;
import com.softly.eventify.organiser.adapter.ReviewAdapter;

import java.util.Arrays;
import java.util.List;

/**
 * Organiser activity listing student reviews for a specific event along with a summary rating bar.
 */
public class ViewReviewsActivity extends AppCompatActivity {

    public static final String EXTRA_TITLE    = "extra_title";
    public static final String EXTRA_DATE     = "extra_date";
    public static final String EXTRA_VENUE    = "extra_venue";
    public static final String EXTRA_SIGNUPS  = "extra_signups";
    public static final String EXTRA_CAPACITY = "extra_capacity";
    public static final String EXTRA_STATUS   = "extra_status";
    public static final String EXTRA_TYPE     = "extra_type";
    public static final String EXTRA_RATING   = "extra_rating";

    // Mock review data
    private static final List<ReviewAdapter.ReviewItem> MOCK_REVIEWS = Arrays.asList(
            new ReviewAdapter.ReviewItem("Qasim Ayub",    "27100168", "I thought the event was great!", 4.0f),
            new ReviewAdapter.ReviewItem("Qasim Ayub",    "27100168", "I thought the event was great!", 4.0f),
            new ReviewAdapter.ReviewItem("Qasim Ayub",    "27100168", "I thought the event was great!", 4.0f),
            new ReviewAdapter.ReviewItem("Qasim Ayub",    "27100168", "I thought the event was great!", 4.0f),
            new ReviewAdapter.ReviewItem("Qasim Ayub",    "27100168", "I thought the event was great!", 4.0f),
            new ReviewAdapter.ReviewItem("Qasim Ayub",    "27100168", "I thought the event was great!", 4.0f),
            new ReviewAdapter.ReviewItem("Qasim Ayub",    "27100168", "I thought the event was great!", 4.0f),
            new ReviewAdapter.ReviewItem("Qasim Ayub",    "27100168", "I thought the event was great!", 4.0f),
            new ReviewAdapter.ReviewItem("Qasim Ayub",    "27100168", "I thought the event was great!", 4.0f)
    );

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.organiser_activity_view_reviews);

        String title    = getIntent().getStringExtra(EXTRA_TITLE);
        String date     = getIntent().getStringExtra(EXTRA_DATE);
        String venue    = getIntent().getStringExtra(EXTRA_VENUE);
        int signups     = getIntent().getIntExtra(EXTRA_SIGNUPS, 0);
        int capacity    = getIntent().getIntExtra(EXTRA_CAPACITY, 0);
        String status   = getIntent().getStringExtra(EXTRA_STATUS);
        String type     = getIntent().getStringExtra(EXTRA_TYPE);
        float rating    = getIntent().getFloatExtra(EXTRA_RATING, 0f);

        // Views
        ImageButton btnBack        = findViewById(R.id.btnBack);
        TextView tvTypeBadge       = findViewById(R.id.tvTypeBadge);
        TextView tvStatusBadge     = findViewById(R.id.tvStatusBadge);
        TextView tvTitle           = findViewById(R.id.tvTitle);
        TextView tvDate            = findViewById(R.id.tvDate);
        TextView tvVenue           = findViewById(R.id.tvVenue);
        TextView tvRsvpCount       = findViewById(R.id.tvRsvpCount);
        TextView tvOverallRating   = findViewById(R.id.tvOverallRating);
        RatingBar ratingBarOverall = findViewById(R.id.ratingBarOverall);
        RecyclerView recyclerView  = findViewById(R.id.recyclerReviews);

        // Populate
        tvTypeBadge.setText(type != null ? capitalize(type) : "Event");
        tvTitle.setText(title);
        tvDate.setText(date);
        tvVenue.setText(venue);
        tvRsvpCount.setText(getString(R.string.label_rsvps, signups, capacity));
        tvOverallRating.setText(String.format("%.1f", rating));
        ratingBarOverall.setRating(rating);

        // Status badge
        tvStatusBadge.setText(status != null ? capitalize(status) : "");
        GradientDrawable statusBg = new GradientDrawable();
        statusBg.setShape(GradientDrawable.RECTANGLE);
        statusBg.setCornerRadius(6 * getResources().getDisplayMetrics().density);
        statusBg.setColor(statusColorFor(status));
        tvStatusBadge.setBackground(statusBg);

        // RecyclerView
        ReviewAdapter adapter = new ReviewAdapter();
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(adapter);
        adapter.updateData(MOCK_REVIEWS);

        btnBack.setOnClickListener(v -> finish());
    }

    private String capitalize(String s) {
        if (s == null || s.isEmpty()) return s;
        return s.charAt(0) + s.substring(1).toLowerCase();
    }

    private int statusColorFor(String status) {
        if (status == null) return getColor(R.color.primary_color);
        switch (status) {
            case "APPROVED":
            case "COMPLETED": return getColor(R.color.success_green);
            case "PENDING":   return getColor(R.color.alert_amber);
            case "REJECTED":
            case "CANCELLED": return getColor(R.color.danger_red);
            default:          return getColor(R.color.primary_color);
        }
    }
}
