package com.softly.eventify.organiser;

import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.google.android.material.card.MaterialCardView;
import com.softly.eventify.R;
import com.softly.eventify.model.FirestoreVenueBooking;
import com.softly.eventify.service.FirestoreEventRepository;

/**
 * Read-only venue booking detail view for organisers.
 * Mirrors admin layout: side-by-side cards for venue+capacity and linked event+multimedia.
 * When admin assigned an alternate venue, shows the amber card with alternate details.
 */
public class OrganiserVenueDetailActivity extends AppCompatActivity {

    public static final String EXTRA_BOOKING_ID = "booking_id";

    private TextView         tvStatusBadge, tvAltVenueTag;
    private TextView         tvTitle, tvDescription, tvDate, tvTime;
    private TextView         tvRequestedVenue, tvCapacity;
    private TextView         tvAlternateVenue, tvAlternateCapacity;
    private TextView         tvLinkedEvent, tvMultimedia, tvCreatedByDelegate;
    private MaterialCardView cardAlternateVenue;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.organiser_activity_venue_detail);

        bindViews();
        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        String bookingId = getIntent().getStringExtra(EXTRA_BOOKING_ID);
        if (bookingId == null) { finish(); return; }

        showLoading(true);
        FirestoreEventRepository.getInstance().getVenueBookingById(bookingId,
                new FirestoreEventRepository.OnVenueBookingLoadedCallback() {
                    @Override public void onSuccess(FirestoreVenueBooking booking) {
                        showLoading(false);
                        populateViews(booking);
                    }
                    @Override public void onFailure(String message) {
                        Toast.makeText(OrganiserVenueDetailActivity.this,
                                "Failed to load venue booking details.", Toast.LENGTH_SHORT).show();
                        finish();
                    }
                });
    }

    private void bindViews() {
        tvStatusBadge      = findViewById(R.id.tvStatusBadge);
        tvAltVenueTag      = findViewById(R.id.tvAltVenueTag);
        tvTitle            = findViewById(R.id.tvTitle);
        tvDescription      = findViewById(R.id.tvDescription);
        tvDate             = findViewById(R.id.tvDate);
        tvTime             = findViewById(R.id.tvTime);
        tvRequestedVenue   = findViewById(R.id.tvRequestedVenue);
        tvCapacity         = findViewById(R.id.tvCapacity);
        tvAlternateVenue   = findViewById(R.id.tvAlternateVenue);
        tvAlternateCapacity = findViewById(R.id.tvAlternateCapacity);
        tvLinkedEvent       = findViewById(R.id.tvLinkedEvent);
        tvMultimedia        = findViewById(R.id.tvMultimedia);
        tvCreatedByDelegate = findViewById(R.id.tvCreatedByDelegate);
        cardAlternateVenue  = findViewById(R.id.cardAlternateVenue);
    }

    private void populateViews(FirestoreVenueBooking b) {
        String status = b.getStatus() != null ? b.getStatus() : "PENDING";

        // Status badge
        tvStatusBadge.setText(statusLabel(status));
        GradientDrawable bg = (GradientDrawable) tvStatusBadge.getBackground().mutate();
        bg.setColor(statusColor(status));
        tvStatusBadge.setBackground(bg);
        tvStatusBadge.setTextColor(ContextCompat.getColor(this, R.color.dark_text));

        tvTitle.setText(b.getTitle() != null ? b.getTitle() : "—");
        tvDescription.setText(b.getDescription() != null ? b.getDescription() : "—");
        tvDate.setText(!b.getFormattedBookingDate().isEmpty() ? b.getFormattedBookingDate() : "—");
        tvTime.setText(!b.getFormattedTimeRange().isEmpty() ? b.getFormattedTimeRange() : "—");
        tvRequestedVenue.setText(b.getRequestedVenue() != null ? b.getRequestedVenue() : "—");
        tvCapacity.setText(String.valueOf(b.getApprovedCapacity()));
        tvLinkedEvent.setText(b.getLinkedEventDisplayTitle());
        tvMultimedia.setText(b.isMultimediaRequired() ? "Yes" : "No");
        String delegateName = b.getDelegateStudentName();
        if (delegateName != null && !delegateName.isEmpty()) {
            tvCreatedByDelegate.setText("Submitted via " + delegateName);
            tvCreatedByDelegate.setVisibility(View.VISIBLE);
        } else {
            tvCreatedByDelegate.setVisibility(View.GONE);
        }

        if (b.hasAlternateVenue()) {
            tvAltVenueTag.setVisibility(View.VISIBLE);
            cardAlternateVenue.setVisibility(View.VISIBLE);
            tvAlternateVenue.setText(b.getAlternateVenue());
            tvRequestedVenue.setTextColor(ContextCompat.getColor(this, R.color.danger_red));
            tvRequestedVenue.setPaintFlags(tvRequestedVenue.getPaintFlags() | android.graphics.Paint.STRIKE_THRU_TEXT_FLAG);
            if (b.getAlternateCapacity() > 0) {
                tvAlternateCapacity.setVisibility(View.VISIBLE);
                tvAlternateCapacity.setText("Capacity: " + b.getAlternateCapacity());
            }
        }
    }

    private void showLoading(boolean loading) {
        findViewById(R.id.progressBar).setVisibility(loading ? View.VISIBLE : View.GONE);
        findViewById(R.id.scrollContent).setVisibility(loading ? View.GONE : View.VISIBLE);
    }

    private String statusLabel(String status) {
        if (status == null) return "Pending";
        switch (status.toUpperCase()) {
            case "APPROVED": return "Approved";
            case "REJECTED": return "Rejected";
            default:         return "Pending";
        }
    }

    private int statusColor(String status) {
        if (status == null) return ContextCompat.getColor(this, R.color.alert_amber);
        switch (status.toUpperCase()) {
            case "APPROVED": return ContextCompat.getColor(this, R.color.success_green);
            case "REJECTED": return ContextCompat.getColor(this, R.color.danger_red);
            default:         return ContextCompat.getColor(this, R.color.alert_amber);
        }
    }
}
