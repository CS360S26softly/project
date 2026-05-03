package com.softly.eventify.organiser;

import android.app.Dialog;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.RatingBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.bumptech.glide.Glide;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.softly.eventify.R;
import com.softly.eventify.model.FirestoreEvent;
import com.softly.eventify.service.FirestoreEventRepository;

import java.util.HashMap;
import java.util.Map;

/**
 * Organiser activity displaying full event details with edit functionality and approval-status badge.
 */
public class ViewEventActivity extends AppCompatActivity {

    public static final String EXTRA_EVENT_ID = "extra_event_id";

    // Kept for backward compat with any callers that may still pass them;
    // they are ignored when EXTRA_EVENT_ID is present.
    public static final String EXTRA_TITLE    = "extra_title";
    public static final String EXTRA_DATE     = "extra_date";
    public static final String EXTRA_VENUE    = "extra_venue";
    public static final String EXTRA_SIGNUPS  = "extra_signups";
    public static final String EXTRA_CAPACITY = "extra_capacity";
    public static final String EXTRA_STATUS   = "extra_status";
    public static final String EXTRA_TYPE     = "extra_type";
    public static final String EXTRA_CATEGORY = "extra_category";
    public static final String EXTRA_RATING   = "extra_rating";

    private String eventId;
    private final FirestoreEventRepository repository = FirestoreEventRepository.getInstance();

    // Views
    private ImageButton      btnBack;
    private ImageView        ivHero;
    private TextView         tvTypeBadge, tvStatusBadge, tvCategoryBadge,
                              tvTitle, tvDate, tvVenue, tvRsvpCount, tvDescription;
    private LinearLayout     llRatingInline, llActionButtons;
    private TextView         tvRatingValue;
    private RatingBar        ratingBar;
    private MaterialCardView cardAttendees, cardReviews;
    private MaterialButton   btnViewList, btnViewReviews, btnEditEvent, btnCancelEvent,
                              btnSendReminder;
    private TextView         tvReviewRating, tvCreatedByDelegate;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.organiser_activity_view_event);

        bindViews();

        eventId = getIntent().getStringExtra(EXTRA_EVENT_ID);
        if (eventId == null) {
            Toast.makeText(this, "Event not found.", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        btnBack.setOnClickListener(v -> finish());
        findViewById(R.id.btnNotifications).setOnClickListener(v ->
                startActivity(new Intent(this, OrganiserNotificationsActivity.class)));
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (eventId != null) loadEvent();
    }

    // ── View binding ──────────────────────────────────────────────────────────

    private void bindViews() {
        btnBack          = findViewById(R.id.btnBack);
        ivHero           = findViewById(R.id.ivHero);
        tvTypeBadge      = findViewById(R.id.tvTypeBadge);
        tvStatusBadge    = findViewById(R.id.tvStatusBadge);
        tvCategoryBadge  = findViewById(R.id.tvCategoryBadge);
        tvTitle          = findViewById(R.id.tvTitle);
        tvDate           = findViewById(R.id.tvDate);
        tvVenue          = findViewById(R.id.tvVenue);
        tvRsvpCount      = findViewById(R.id.tvRsvpCount);
        tvDescription    = findViewById(R.id.tvDescription);
        llRatingInline   = findViewById(R.id.llRatingInline);
        tvRatingValue    = findViewById(R.id.tvRatingValue);
        ratingBar        = findViewById(R.id.ratingBar);
        cardAttendees    = findViewById(R.id.cardAttendees);
        btnViewList      = findViewById(R.id.btnViewList);
        cardReviews      = findViewById(R.id.cardReviews);
        tvReviewRating   = findViewById(R.id.tvReviewRating);
        btnViewReviews   = findViewById(R.id.btnViewReviews);
        llActionButtons  = findViewById(R.id.llActionButtons);
        btnEditEvent         = findViewById(R.id.btnEditEvent);
        btnCancelEvent       = findViewById(R.id.btnCancelEvent);
        btnSendReminder      = findViewById(R.id.btnSendReminder);
        tvCreatedByDelegate  = findViewById(R.id.tvCreatedByDelegate);
    }

    // ── Load from Firestore ───────────────────────────────────────────────────

    private void loadEvent() {
        repository.getEventById(eventId, new FirestoreEventRepository.OnEventLoadedCallback() {
            @Override
            public void onSuccess(FirestoreEvent event) {
                populateViews(event);
            }

            @Override
            public void onFailure(String message) {
                Toast.makeText(ViewEventActivity.this,
                        "Failed to load event.", Toast.LENGTH_SHORT).show();
            }
        });
    }

    // ── Populate views ────────────────────────────────────────────────────────

    private void populateViews(FirestoreEvent event) {
        String status      = event.getStatus() != null ? event.getStatus() : "PENDING";
        boolean isCompleted  = "COMPLETED".equals(status);
        boolean isCancelled  = "CANCELLED".equals(status);
        boolean isRejected   = "REJECTED".equals(status);
        boolean isTerminal   = isCompleted || isCancelled || isRejected;
        boolean canViewList  = isCompleted || "APPROVED".equals(status);

        tvTypeBadge.setVisibility(View.GONE);
        tvCategoryBadge.setText(formatCategory(event.getCategory()));
        tvTitle.setText(event.getTitle());
        tvDate.setText(event.getFormattedDate());
        tvVenue.setText(event.getVenue());
        tvRsvpCount.setText(getString(R.string.label_rsvps, event.getSignupsCount(), event.getCapacity()));
        tvDescription.setText(event.getDescription() != null ? event.getDescription() : "");

        String delegateName = event.getDelegateStudentName();
        if (delegateName != null && !delegateName.isEmpty()) {
            tvCreatedByDelegate.setText("Submitted via " + delegateName);
            tvCreatedByDelegate.setVisibility(View.VISIBLE);
        } else {
            tvCreatedByDelegate.setVisibility(View.GONE);
        }

        // Hero image — load from Storage if available, else keep static placeholder
        String imageUrl = event.getImageUrl();
        if (imageUrl != null && !imageUrl.isEmpty()) {
            Glide.with(this)
                    .load(imageUrl)
                    .centerCrop()
                    .placeholder(R.drawable.lums_campus)
                    .into(ivHero);
        }

        // Status badge
        tvStatusBadge.setText(capitalize(status));
        GradientDrawable statusBg = new GradientDrawable();
        statusBg.setShape(GradientDrawable.RECTANGLE);
        statusBg.setCornerRadius(6 * getResources().getDisplayMetrics().density);
        statusBg.setColor(statusColorFor(status));
        tvStatusBadge.setBackground(statusBg);

        // Rating — shown for started/completed events that have at least one review
        boolean hasStarted = event.getDateEpoch() > 0
                && event.getDateEpoch() < System.currentTimeMillis();
        if ((isCompleted || hasStarted) && event.getRating() > 0) {
            llRatingInline.setVisibility(View.VISIBLE);
            tvRatingValue.setText(String.format("%.1f", event.getRating()));
            ratingBar.setRating((float) event.getRating());

            cardReviews.setVisibility(View.VISIBLE);
            tvReviewRating.setText(String.format("%.1f / 5.0", event.getRating()));
        } else {
            llRatingInline.setVisibility(View.GONE);
            cardReviews.setVisibility(View.GONE);
        }

        // Attendees card — enabled only when event is APPROVED or COMPLETED
        if (!canViewList) {
            cardAttendees.setAlpha(0.35f);
            btnViewList.setEnabled(false);
        } else {
            cardAttendees.setAlpha(1f);
            btnViewList.setEnabled(true);
        }

        boolean hasPassed = event.isDatePassed();

        // Action buttons — hidden for terminal statuses
        if (isTerminal) {
            llActionButtons.setVisibility(View.GONE);
        } else {
            llActionButtons.setVisibility(View.VISIBLE);
        }

        // Edit — only allowed while PENDING and start time has not yet passed
        boolean startTimePassed = event.getDateEpoch() > 0
                && event.getDateEpoch() < System.currentTimeMillis();
        if (!"PENDING".equals(status) || startTimePassed) {
            btnEditEvent.setVisibility(View.GONE);
        } else {
            btnEditEvent.setVisibility(View.VISIBLE);
            btnEditEvent.setOnClickListener(v -> {
                Intent intent = new Intent(this, CreateEventActivity.class);
                intent.putExtra(CreateEventActivity.EXTRA_EVENT_ID, eventId);
                startActivity(intent);
            });
        }

        // Cancel — hide after end time has passed
        if (hasPassed) {
            btnCancelEvent.setVisibility(View.GONE);
        } else {
            btnCancelEvent.setOnClickListener(v -> showCancelConfirmation());
        }

        // ── Button listeners ──────────────────────────────────────────────────

        btnViewList.setOnClickListener(v -> {
            Intent intent = new Intent(this, ViewAttendeesActivity.class);
            intent.putExtra(ViewAttendeesActivity.EXTRA_EVENT_ID,     eventId);
            intent.putExtra(ViewAttendeesActivity.EXTRA_TITLE,        event.getTitle());
            intent.putExtra(ViewAttendeesActivity.EXTRA_DATE,         event.getFormattedDate());
            intent.putExtra(ViewAttendeesActivity.EXTRA_VENUE,        event.getVenue());
            intent.putExtra(ViewAttendeesActivity.EXTRA_SIGNUPS,      event.getSignupsCount());
            intent.putExtra(ViewAttendeesActivity.EXTRA_CAPACITY,     event.getCapacity());
            intent.putExtra(ViewAttendeesActivity.EXTRA_STATUS,       status);
            intent.putExtra(ViewAttendeesActivity.EXTRA_TYPE,         "EVENT");
            intent.putExtra(ViewAttendeesActivity.EXTRA_IS_COMPLETED, isCompleted);
            startActivity(intent);
        });

        btnViewReviews.setOnClickListener(v -> {
            Intent intent = new Intent(this, ViewReviewsActivity.class);
            intent.putExtra(ViewReviewsActivity.EXTRA_EVENT_ID, eventId);
            intent.putExtra(ViewReviewsActivity.EXTRA_TITLE,    event.getTitle());
            intent.putExtra(ViewReviewsActivity.EXTRA_DATE,     event.getFormattedDate());
            intent.putExtra(ViewReviewsActivity.EXTRA_VENUE,    event.getVenue());
            intent.putExtra(ViewReviewsActivity.EXTRA_SIGNUPS,  event.getSignupsCount());
            intent.putExtra(ViewReviewsActivity.EXTRA_CAPACITY, event.getCapacity());
            intent.putExtra(ViewReviewsActivity.EXTRA_STATUS,   status);
            intent.putExtra(ViewReviewsActivity.EXTRA_TYPE,     "EVENT");
            intent.putExtra(ViewReviewsActivity.EXTRA_RATING,   (float) event.getRating());
            startActivity(intent);
        });

        // Reminder — only for APPROVED events with fewer than 2 reminders sent AND before end time
        int remindersSent = event.getRemindersSent();
        if ("APPROVED".equals(status) && remindersSent < 2 && !hasPassed) {
            btnSendReminder.setVisibility(View.VISIBLE);
            btnSendReminder.setText(remindersSent == 0 ? "Send 1st Reminder" : "Send 2nd Reminder");
            btnSendReminder.setOnClickListener(v ->
                    showSendReminderConfirmation(event.getTitle(), event.getOrganiserName(), remindersSent));
        } else {
            btnSendReminder.setVisibility(View.GONE);
        }
    }

    // ── Cancel event ──────────────────────────────────────────────────────────

    private void showCancelConfirmation() {
        View dialogView = LayoutInflater.from(this)
                .inflate(R.layout.admin_dialog_cancel_event, null);
        ((TextView) dialogView.findViewById(R.id.tvDialogMessage))
                .setText("Are you sure you want to cancel this event? This cannot be undone.");

        GradientDrawable bg = new GradientDrawable();
        bg.setShape(GradientDrawable.RECTANGLE);
        bg.setCornerRadius(24 * getResources().getDisplayMetrics().density);
        bg.setColor(androidx.core.content.ContextCompat.getColor(this, R.color.primary_color));
        dialogView.setBackground(bg);
        dialogView.setClipToOutline(true);

        Dialog dialog = new Dialog(this);
        dialog.requestWindowFeature(android.view.Window.FEATURE_NO_TITLE);
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        }
        dialog.setContentView(dialogView);

        if (dialog.getWindow() != null) {
            int width = (int) (getResources().getDisplayMetrics().widthPixels * 0.88f);
            dialog.getWindow().setLayout(width, ViewGroup.LayoutParams.WRAP_CONTENT);
        }

        dialogView.findViewById(R.id.btnNevermind).setOnClickListener(v -> dialog.dismiss());
        dialogView.findViewById(R.id.btnConfirmCancel).setOnClickListener(v -> {
            dialog.dismiss();
            cancelEvent();
        });

        dialog.show();
    }

    private void cancelEvent() {
        btnCancelEvent.setEnabled(false);
        repository.updateEventStatus(eventId, "CANCELLED",
                new FirestoreEventRepository.OnOperationCallback() {
                    @Override public void onSuccess() {
                        // Send cancellation notification
                        Map<String, Object> data = new HashMap<>();
                        data.put("eventId", eventId);
                        data.put("eventTitle", tvTitle.getText().toString());
                        data.put("message", "The event \"" + tvTitle.getText().toString() + "\" has been cancelled.");
                        data.put("organiserName", OrganiserSession.getInstance().getUsername());
                        data.put("type", "CANCELLATION");
                        data.put("sentAt", System.currentTimeMillis());

                        repository.sendNotification(data, new FirestoreEventRepository.OnWriteCallback() {
                            @Override public void onSuccess(String docId) {
                                Toast.makeText(ViewEventActivity.this,
                                        "Event cancelled and attendees notified.", Toast.LENGTH_SHORT).show();
                                finish();
                            }
                            @Override public void onFailure(String msg) {
                                Toast.makeText(ViewEventActivity.this,
                                        "Event cancelled, but failed to notify attendees.", Toast.LENGTH_SHORT).show();
                                finish();
                            }
                        });
                    }
                    @Override public void onFailure(String message) {
                        btnCancelEvent.setEnabled(true);
                        Toast.makeText(ViewEventActivity.this,
                                "Failed to cancel event.", Toast.LENGTH_SHORT).show();
                    }
                });
    }

    // ── Send reminder ─────────────────────────────────────────────────────────

    private void showSendReminderConfirmation(String eventTitle, String organiserName, int remindersSent) {
        String label = remindersSent == 0 ? "1st" : "2nd";

        View dialogView = LayoutInflater.from(this)
                .inflate(R.layout.organiser_dialog_send_reminder, null);
        ((TextView) dialogView.findViewById(R.id.tvDialogTitle))
                .setText("Send " + label + " Reminder");
        ((TextView) dialogView.findViewById(R.id.tvDialogMessage))
                .setText("This will send a reminder notification about \""
                        + eventTitle + "\" to all students. This cannot be undone.");

        Dialog dialog = new Dialog(this);
        dialog.requestWindowFeature(android.view.Window.FEATURE_NO_TITLE);
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        }
        dialog.setContentView(dialogView);
        if (dialog.getWindow() != null) {
            int width = (int) (getResources().getDisplayMetrics().widthPixels * 0.88f);
            dialog.getWindow().setLayout(width, ViewGroup.LayoutParams.WRAP_CONTENT);
        }

        dialogView.findViewById(R.id.btnCancelReminder).setOnClickListener(v -> dialog.dismiss());
        dialogView.findViewById(R.id.btnConfirmSend).setOnClickListener(v -> {
            dialog.dismiss();
            sendReminder(eventTitle, organiserName, remindersSent);
        });

        dialog.show();
    }

    private void sendReminder(String eventTitle, String organiserName, int remindersSent) {
        btnSendReminder.setEnabled(false);
        String label = remindersSent == 0 ? "1st Reminder" : "2nd Reminder";
        String title = eventTitle != null ? eventTitle : "";

        Map<String, Object> data = new HashMap<>();
        data.put("eventId",       eventId);
        data.put("eventTitle",    title);
        data.put("message",       "Reminder: Last chance to catch \"" + title + "\"!");
        data.put("organiserName", organiserName != null ? organiserName
                : OrganiserSession.getInstance().getUsername());
        data.put("type",          "REMINDER");
        data.put("sentAt",        System.currentTimeMillis());

        repository.sendReminderNotification(eventId, data,
                new FirestoreEventRepository.OnOperationCallback() {
                    @Override public void onSuccess() {
                        Toast.makeText(ViewEventActivity.this,
                                label + " sent!", Toast.LENGTH_SHORT).show();
                        loadEvent();
                    }
                    @Override public void onFailure(String message) {
                        btnSendReminder.setEnabled(true);
                        Toast.makeText(ViewEventActivity.this,
                                "Failed to send reminder.", Toast.LENGTH_SHORT).show();
                    }
                });
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private String capitalize(String s) {
        if (s == null || s.isEmpty()) return s;
        String lower = s.toLowerCase();
        return Character.toUpperCase(lower.charAt(0)) + lower.substring(1);
    }

    private String formatCategory(String raw) {
        if (raw == null) return "";
        switch (raw) {
            case "TECHNOLOGY":         return "Technology";
            case "ARTS_AND_CULTURE":   return "Arts & Culture";
            case "CAREER_DEVELOPMENT": return "Career Development";
            case "SOCIAL_IMPACT":      return "Social Impact";
            case "BUSINESS":           return "Business";
            case "SPORTS":             return "Sports";
            case "ACADEMIC":           return "Academic";
            default:                   return raw;
        }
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
