package com.softly.eventify.organiser;

import android.content.Intent;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.RatingBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.softly.eventify.R;
import com.softly.eventify.model.RequestItem;

public class ViewEventActivity extends AppCompatActivity {

    public static final String EXTRA_TITLE    = "extra_title";
    public static final String EXTRA_DATE     = "extra_date";
    public static final String EXTRA_VENUE    = "extra_venue";
    public static final String EXTRA_SIGNUPS  = "extra_signups";
    public static final String EXTRA_CAPACITY = "extra_capacity";
    public static final String EXTRA_STATUS   = "extra_status";
    public static final String EXTRA_TYPE     = "extra_type";
    public static final String EXTRA_CATEGORY = "extra_category";
    public static final String EXTRA_RATING   = "extra_rating";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.organiser_activity_view_event);

        String title    = getIntent().getStringExtra(EXTRA_TITLE);
        String date     = getIntent().getStringExtra(EXTRA_DATE);
        String venue    = getIntent().getStringExtra(EXTRA_VENUE);
        int signups     = getIntent().getIntExtra(EXTRA_SIGNUPS, 0);
        int capacity    = getIntent().getIntExtra(EXTRA_CAPACITY, 0);
        String status   = getIntent().getStringExtra(EXTRA_STATUS);
        String type     = getIntent().getStringExtra(EXTRA_TYPE);
        String category = getIntent().getStringExtra(EXTRA_CATEGORY);
        float rating    = getIntent().getFloatExtra(EXTRA_RATING, 0f);

        boolean isCompleted = RequestItem.Status.COMPLETED.name().equals(status);
        boolean canViewList = isCompleted || RequestItem.Status.APPROVED.name().equals(status);

        // Views
        ImageButton btnBack           = findViewById(R.id.btnBack);
        TextView tvTypeBadge          = findViewById(R.id.tvTypeBadge);
        TextView tvStatusBadge        = findViewById(R.id.tvStatusBadge);
        TextView tvCategoryBadge      = findViewById(R.id.tvCategoryBadge);
        TextView tvTitle              = findViewById(R.id.tvTitle);
        TextView tvDate               = findViewById(R.id.tvDate);
        TextView tvVenue              = findViewById(R.id.tvVenue);
        TextView tvRsvpCount          = findViewById(R.id.tvRsvpCount);
        TextView tvDescription        = findViewById(R.id.tvDescription);
        LinearLayout llRatingInline   = findViewById(R.id.llRatingInline);
        TextView tvRatingValue        = findViewById(R.id.tvRatingValue);
        RatingBar ratingBar           = findViewById(R.id.ratingBar);
        MaterialCardView cardAttendees  = findViewById(R.id.cardAttendees);
        MaterialButton btnViewList    = findViewById(R.id.btnViewList);
        MaterialCardView cardReviews  = findViewById(R.id.cardReviews);
        TextView tvReviewRating       = findViewById(R.id.tvReviewRating);
        MaterialButton btnViewReviews = findViewById(R.id.btnViewReviews);
        LinearLayout llActionButtons  = findViewById(R.id.llActionButtons);
        MaterialButton btnEditEvent   = findViewById(R.id.btnEditEvent);
        MaterialButton btnCancelEvent = findViewById(R.id.btnCancelEvent);

        // Populate common fields
        tvTypeBadge.setText(type != null ? capitalize(type) : "Event");
        tvCategoryBadge.setText(category != null ? category : "");
        tvTitle.setText(title);
        tvDate.setText(date);
        tvVenue.setText(venue);
        tvRsvpCount.setText(getString(R.string.label_rsvps, signups, capacity));
        tvDescription.setText(getString(R.string.placeholder_description));

        // Status badge
        tvStatusBadge.setText(status != null ? capitalize(status) : "");
        GradientDrawable statusBg = new GradientDrawable();
        statusBg.setShape(GradientDrawable.RECTANGLE);
        statusBg.setCornerRadius(6 * getResources().getDisplayMetrics().density);
        statusBg.setColor(statusColorFor(status));
        tvStatusBadge.setBackground(statusBg);

        // Completed-only: show rating inline in title row and Reviews card
        if (isCompleted && rating > 0f) {
            llRatingInline.setVisibility(View.VISIBLE);
            tvRatingValue.setText(String.format("%.1f", rating));
            ratingBar.setRating(rating);

            cardReviews.setVisibility(View.VISIBLE);
            tvReviewRating.setText(String.format("%.1f / 5.0", rating));
        }

        // Hide action buttons for completed events
        if (isCompleted) {
            llActionButtons.setVisibility(View.GONE);
        }

        // Gray out attendees card if cannot view list
        if (!canViewList) {
            cardAttendees.setAlpha(0.35f);
            btnViewList.setEnabled(false);
        }

        // Navigation
        btnBack.setOnClickListener(v -> finish());

        btnViewList.setOnClickListener(v -> {
            Intent intent = new Intent(this, ViewAttendeesActivity.class);
            intent.putExtra(ViewAttendeesActivity.EXTRA_TITLE,        title);
            intent.putExtra(ViewAttendeesActivity.EXTRA_DATE,         date);
            intent.putExtra(ViewAttendeesActivity.EXTRA_VENUE,        venue);
            intent.putExtra(ViewAttendeesActivity.EXTRA_SIGNUPS,      signups);
            intent.putExtra(ViewAttendeesActivity.EXTRA_CAPACITY,     capacity);
            intent.putExtra(ViewAttendeesActivity.EXTRA_STATUS,       status);
            intent.putExtra(ViewAttendeesActivity.EXTRA_TYPE,         type);
            intent.putExtra(ViewAttendeesActivity.EXTRA_IS_COMPLETED, isCompleted);
            startActivity(intent);
        });

        btnViewReviews.setOnClickListener(v -> {
            Intent intent = new Intent(this, ViewReviewsActivity.class);
            intent.putExtra(ViewReviewsActivity.EXTRA_TITLE,    title);
            intent.putExtra(ViewReviewsActivity.EXTRA_DATE,     date);
            intent.putExtra(ViewReviewsActivity.EXTRA_VENUE,    venue);
            intent.putExtra(ViewReviewsActivity.EXTRA_SIGNUPS,  signups);
            intent.putExtra(ViewReviewsActivity.EXTRA_CAPACITY, capacity);
            intent.putExtra(ViewReviewsActivity.EXTRA_STATUS,   status);
            intent.putExtra(ViewReviewsActivity.EXTRA_TYPE,     type);
            intent.putExtra(ViewReviewsActivity.EXTRA_RATING,   rating);
            startActivity(intent);
        });

        btnEditEvent.setOnClickListener(v ->
                Toast.makeText(this, "Edit Event coming soon", Toast.LENGTH_SHORT).show());

        btnCancelEvent.setOnClickListener(v ->
                Toast.makeText(this, "Cancel Event coming soon", Toast.LENGTH_SHORT).show());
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
