package com.softly.eventify.organiser;

import android.content.Intent;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageButton;
import android.widget.ProgressBar;
import android.widget.RatingBar;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.softly.eventify.R;
import com.softly.eventify.model.FirestoreReview;
import com.softly.eventify.organiser.adapter.ReviewAdapter;
import com.softly.eventify.service.FirestoreEventRepository;

import java.util.List;

/**
 * Organiser activity listing real student reviews for a specific event along with a summary rating bar.
 */
public class ViewReviewsActivity extends AppCompatActivity {

    public static final String EXTRA_EVENT_ID = "extra_event_id";
    public static final String EXTRA_TITLE    = "extra_title";
    public static final String EXTRA_DATE     = "extra_date";
    public static final String EXTRA_VENUE    = "extra_venue";
    public static final String EXTRA_SIGNUPS  = "extra_signups";
    public static final String EXTRA_CAPACITY = "extra_capacity";
    public static final String EXTRA_STATUS   = "extra_status";
    public static final String EXTRA_TYPE     = "extra_type";
    public static final String EXTRA_RATING   = "extra_rating";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.organiser_activity_view_reviews);

        String eventId  = getIntent().getStringExtra(EXTRA_EVENT_ID);
        String title    = getIntent().getStringExtra(EXTRA_TITLE);
        String date     = getIntent().getStringExtra(EXTRA_DATE);
        String venue    = getIntent().getStringExtra(EXTRA_VENUE);
        int    signups  = getIntent().getIntExtra(EXTRA_SIGNUPS, 0);
        int    capacity = getIntent().getIntExtra(EXTRA_CAPACITY, 0);
        String status   = getIntent().getStringExtra(EXTRA_STATUS);
        String type     = getIntent().getStringExtra(EXTRA_TYPE);
        float  rating   = getIntent().getFloatExtra(EXTRA_RATING, 0f);

        ImageButton  btnBack          = findViewById(R.id.btnBack);
        TextView     tvTypeBadge      = findViewById(R.id.tvTypeBadge);
        TextView     tvStatusBadge    = findViewById(R.id.tvStatusBadge);
        TextView     tvTitle          = findViewById(R.id.tvTitle);
        TextView     tvDate           = findViewById(R.id.tvDate);
        TextView     tvVenue          = findViewById(R.id.tvVenue);
        TextView     tvRsvpCount      = findViewById(R.id.tvRsvpCount);
        TextView     tvOverallRating  = findViewById(R.id.tvOverallRating);
        RatingBar    ratingBarOverall = findViewById(R.id.ratingBarOverall);
        ProgressBar  pbReviews        = findViewById(R.id.pbReviews);
        TextView     tvNoReviews      = findViewById(R.id.tvNoReviews);
        RecyclerView recyclerView     = findViewById(R.id.recyclerReviews);

        tvTypeBadge.setText(type != null ? capitalize(type) : "Event");
        tvTitle.setText(title);
        tvDate.setText(date);
        tvVenue.setText(venue);
        tvRsvpCount.setText(getString(R.string.label_rsvps, signups, capacity));
        tvOverallRating.setText(rating > 0 ? String.format("%.1f", rating) : "—");
        ratingBarOverall.setRating(rating);

        GradientDrawable statusBg = new GradientDrawable();
        statusBg.setShape(GradientDrawable.RECTANGLE);
        statusBg.setCornerRadius(6 * getResources().getDisplayMetrics().density);
        statusBg.setColor(statusColorFor(status));
        tvStatusBadge.setText(status != null ? capitalize(status) : "");
        tvStatusBadge.setBackground(statusBg);

        ReviewAdapter adapter = new ReviewAdapter();
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(adapter);

        btnBack.setOnClickListener(v -> finish());
        findViewById(R.id.btnNotifications).setOnClickListener(v ->
                startActivity(new Intent(this, OrganiserNotificationsActivity.class)));

        if (eventId == null) {
            pbReviews.setVisibility(View.GONE);
            tvNoReviews.setVisibility(View.VISIBLE);
            return;
        }

        pbReviews.setVisibility(View.VISIBLE);
        FirestoreEventRepository.getInstance().getReviewsForEvent(eventId,
                new FirestoreEventRepository.OnReviewsLoadedCallback() {
                    @Override
                    public void onSuccess(List<FirestoreReview> reviews) {
                        pbReviews.setVisibility(View.GONE);
                        if (reviews.isEmpty()) {
                            tvNoReviews.setVisibility(View.VISIBLE);
                        } else {
                            recyclerView.setVisibility(View.VISIBLE);
                            adapter.updateFirestoreReviews(reviews);
                            // Recalculate overall rating from live data
                            double avg = reviews.stream()
                                    .mapToInt(FirestoreReview::getRating).average().orElse(0);
                            tvOverallRating.setText(avg > 0 ? String.format("%.1f", avg) : "—");
                            ratingBarOverall.setRating((float) avg);
                        }
                    }

                    @Override
                    public void onFailure(String message) {
                        pbReviews.setVisibility(View.GONE);
                        tvNoReviews.setVisibility(View.VISIBLE);
                        tvNoReviews.setText("Could not load reviews");
                    }
                });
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
