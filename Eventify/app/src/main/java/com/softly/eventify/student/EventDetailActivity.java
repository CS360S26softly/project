package com.softly.eventify.student;

import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.google.android.material.button.MaterialButton;
import com.softly.eventify.R;
import com.softly.eventify.student.dialog.ReviewsListDialog;
import com.softly.eventify.student.model.EventDetailItem;

public class EventDetailActivity extends AppCompatActivity {

    public static final String EXTRA_EVENT_TITLE = "event_title";

    private EventDetailItem event;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.student_activity_event_detail);

        String title = getIntent().getStringExtra(EXTRA_EVENT_TITLE);
        event = StudentEventRepository.findByTitle(title);
        if (event == null) { finish(); return; }

        bindViews();
        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        findViewById(R.id.btnNotification).setOnClickListener(v ->
                startActivity(new android.content.Intent(this, NotificationsActivity.class)));

        // Like button
        updateLikeButton();
        findViewById(R.id.ibLike).setOnClickListener(v -> {
            SessionManager.toggleLike(event.title);
            updateLikeButton();
        });
    }

    @Override protected void onResume() {
        super.onResume();
        updateRsvpButton();
    }

    private void bindViews() {
        ((TextView) findViewById(R.id.tvTitle)).setText(event.title);
        ((TextView) findViewById(R.id.tvDate)).setText(event.date);
        ((TextView) findViewById(R.id.tvTime)).setText(event.time);
        ((TextView) findViewById(R.id.tvVenue)).setText(event.venue);
        ((TextView) findViewById(R.id.tvDescription)).setText(event.description);
        ((TextView) findViewById(R.id.tvOrganizer)).setText(event.organizer);
        ((TextView) findViewById(R.id.tvDept)).setText(event.organizerDept);

        // Attendees
        String attendeesText = event.isCompleted()
                ? event.attendeeCount + "+"
                : event.attendeeCount + " / " + event.capacity + " attendees";
        ((TextView) findViewById(R.id.tvAttendees)).setText(attendeesText);
        ((TextView) findViewById(R.id.tvAttendeesLabel)).setText(
                event.isCompleted() ? "Participants" : "Attendees");

        // Category badge
        TextView tvCat = findViewById(R.id.tvCategoryBadge);
        tvCat.setText(event.categoryLabel);
        setBadgeBg(tvCat, ContextCompat.getColor(this, R.color.secondary_color));
        tvCat.setTextColor(ContextCompat.getColor(this, R.color.dark_text));

        // Rating section (completed events only)
        if (event.isCompleted() && event.rating > 0) {
            findViewById(R.id.cardRating).setVisibility(View.VISIBLE);
            ((TextView) findViewById(R.id.tvRating))
                    .setText(event.rating + " / 5.0");
            findViewById(R.id.btnReadReviews).setOnClickListener(v ->
                    new ReviewsListDialog(event.title, event.rating)
                            .show(getSupportFragmentManager(), "reviews"));
        }

        updateRsvpButton();
    }

    private void updateRsvpButton() {
        MaterialButton btn = findViewById(R.id.btnRsvp);
        TextView tvQr      = findViewById(R.id.tvTopRightBadge);

        if (event.isCompleted()) {
            btn.setText("Completed");
            btn.setIcon(ContextCompat.getDrawable(this, R.drawable.ic_check_circle));
            btn.setIconTint(android.content.res.ColorStateList.valueOf(
                    ContextCompat.getColor(this, R.color.dark_text)));
            btn.setBackgroundTintList(android.content.res.ColorStateList.valueOf(
                    ContextCompat.getColor(this, R.color.success_green)));
            btn.setTextColor(ContextCompat.getColor(this, R.color.dark_text));
            btn.setEnabled(false);
            tvQr.setVisibility(View.GONE);

        } else if (event.isFull() && !SessionManager.isRsvped(event.title)) {
            btn.setText("Event Full");
            btn.setIcon(null);
            btn.setBackgroundTintList(android.content.res.ColorStateList.valueOf(
                    ContextCompat.getColor(this, R.color.tertiary_text_color)));
            btn.setTextColor(ContextCompat.getColor(this, R.color.primary_color));
            btn.setEnabled(false);
            tvQr.setVisibility(View.GONE);

        } else if (SessionManager.isRsvped(event.title)) {
            btn.setText("Cancel RSVP");
            btn.setIcon(ContextCompat.getDrawable(this, R.drawable.ic_pending));
            btn.setIconTint(android.content.res.ColorStateList.valueOf(
                    ContextCompat.getColor(this, R.color.dark_text)));
            btn.setBackgroundTintList(android.content.res.ColorStateList.valueOf(
                    ContextCompat.getColor(this, R.color.danger_red)));
            btn.setTextColor(ContextCompat.getColor(this, R.color.dark_text));
            btn.setEnabled(true);
            btn.setOnClickListener(v -> {
                SessionManager.toggleRsvp(event.title);
                updateRsvpButton();
            });
            // Show View QR badge
            tvQr.setText("View QR");
            tvQr.setVisibility(View.VISIBLE);
            tvQr.setOnClickListener(v -> showQrDialog());

        } else {
            btn.setText("RSVP");
            btn.setIcon(null);
            btn.setBackgroundTintList(android.content.res.ColorStateList.valueOf(
                    ContextCompat.getColor(this, R.color.secondary_color)));
            btn.setTextColor(ContextCompat.getColor(this, R.color.dark_text));
            btn.setEnabled(true);
            btn.setOnClickListener(v -> {
                SessionManager.toggleRsvp(event.title);
                updateRsvpButton();
            });
            tvQr.setVisibility(View.GONE);
        }
    }

    private void updateLikeButton() {
        ImageButton ibLike = findViewById(R.id.ibLike);
        boolean liked = SessionManager.isLiked(event.title);
        ibLike.setImageResource(liked ? R.drawable.ic_favorite : R.drawable.ic_favorite_border);
        ibLike.setColorFilter(ContextCompat.getColor(this,
                liked ? R.color.secondary_color : R.color.primary_text_color));
    }

    private void showQrDialog() {
        new android.app.AlertDialog.Builder(this)
                .setTitle("Your QR Code")
                .setMessage("Show this at the event entrance.\n\n" +
                        "[QR code will appear here once integrated with backend]")
                .setPositiveButton("Close", null)
                .show();
    }

    private void setBadgeBg(TextView tv, int color) {
        GradientDrawable bg = new GradientDrawable();
        bg.setShape(GradientDrawable.RECTANGLE);
        bg.setCornerRadius(20 * getResources().getDisplayMetrics().density);
        bg.setColor(color);
        tv.setBackground(bg);
    }
}
