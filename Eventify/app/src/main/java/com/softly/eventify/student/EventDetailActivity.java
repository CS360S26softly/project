package com.softly.eventify.student;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import com.bumptech.glide.Glide;
import androidx.core.content.ContextCompat;

import com.google.android.material.button.MaterialButton;
import com.softly.eventify.R;
import com.softly.eventify.model.FirestoreEvent;
import com.softly.eventify.model.enums.Category;
import com.softly.eventify.service.FirestoreEventRepository;
import com.softly.eventify.student.SessionManager;
import com.softly.eventify.student.dialog.ReviewDialog;
import com.softly.eventify.student.dialog.ReviewsListDialog;
import com.softly.eventify.student.model.EventDetailItem;
import com.softly.eventify.student.util.CalendarPrefs;
import com.softly.eventify.student.util.CalendarSyncHelper;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

/**
 * Student event details screen for RSVP, like/unlike, calendar sync, and review entry.
 * Loads canonical event state from Firestore to avoid stale in-memory data.
 *
 * Outstanding issue: network failures currently surface as toasts only; no retry state UI yet.
 */
public class EventDetailActivity extends AppCompatActivity {

    /** Pass a Firestore document ID to load live data. */
    public static final String EXTRA_EVENT_ID    = "event_id";
    /** Legacy: pass an event title to fall back to mock data. */
    public static final String EXTRA_EVENT_TITLE = "event_title";
    /** Pass a serialised {@link com.softly.eventify.model.FirestoreEvent} to skip the Firestore fetch (useful for tests). */
    public static final String EXTRA_EVENT_OBJECT = "event_object";

    private EventDetailItem event;       // populated from mock or Firestore
    private String firestoreEventId;     // non-null when loaded from Firestore
    private long   pendingCalendarEpoch; // set before requesting calendar permission

    /** Requests WRITE_CALENDAR at runtime; on grant, adds the pending event to the calendar. */
    private final ActivityResultLauncher<String> calendarPermLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                if (granted && event != null && firestoreEventId != null) {
                    syncAddToCalendar(pendingCalendarEpoch);
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.student_activity_event_detail);

        // Test / preview path: caller supplies a pre-built event — skip Firestore entirely.
        com.softly.eventify.model.FirestoreEvent preloaded =
                (com.softly.eventify.model.FirestoreEvent) getIntent().getSerializableExtra(EXTRA_EVENT_OBJECT);
        if (preloaded != null) {
            firestoreEventId = preloaded.getId();
            pendingCalendarEpoch = preloaded.getDateEpoch();
            event = toDetailItem(preloaded);
            showLoading(false);
            onEventReady();
            return;
        }

        firestoreEventId = getIntent().getStringExtra(EXTRA_EVENT_ID);

        if (firestoreEventId != null) {
            // Show loading state, then load from Firestore
            showLoading(true);
            loadFromFirestore(firestoreEventId);
        } else {
            // Fallback: look up by title in mock data
            String title = getIntent().getStringExtra(EXTRA_EVENT_TITLE);
            event = StudentEventRepository.findByTitle(title);
            if (event == null) { finish(); return; }
            onEventReady();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (event != null) {
            updateRsvpButton();
            updateReviewButton();
        }
    }

    // ── Data loading ──────────────────────────────────────────────────────────

    private void loadFromFirestore(String eventId) {
        FirestoreEventRepository.getInstance().getEventById(eventId,
                new FirestoreEventRepository.OnEventLoadedCallback() {
                    @Override public void onSuccess(FirestoreEvent fe) {
                        pendingCalendarEpoch = fe.getDateEpoch(); // store for calendar sync
                        event = toDetailItem(fe);
                        showLoading(false);
                        onEventReady();
                    }
                    @Override public void onFailure(String message) {
                        Toast.makeText(EventDetailActivity.this,
                                "Could not load event.", Toast.LENGTH_SHORT).show();
                        finish();
                    }
                });
    }

    private EventDetailItem toDetailItem(FirestoreEvent fe) {
        DateTimeFormatter timeFmt = DateTimeFormatter.ofPattern("hh:mm a");

        String date = fe.getFormattedDateShort();
        String dateTime = fe.getFormattedDate();
        String time = "";

        if (fe.getDateEpoch() > 0) {
            LocalDateTime ldt = Instant.ofEpochMilli(fe.getDateEpoch())
                    .atZone(ZoneId.systemDefault()).toLocalDateTime();
            time = ldt.format(timeFmt);
            
            if (fe.getEndDateEpoch() > fe.getDateEpoch()) {
                LocalDateTime endDt = Instant.ofEpochMilli(fe.getEndDateEpoch())
                        .atZone(ZoneId.systemDefault()).toLocalDateTime();
                time += " - " + endDt.format(timeFmt);
            }
        }

        boolean isCompleted = "COMPLETED".equals(fe.getStatus()) || fe.isDatePassed();
        String statusLabel  = isCompleted ? "Completed" : null;

        Category cat = Category.ACADEMIC;
        try { if (fe.getCategory() != null) cat = Category.valueOf(fe.getCategory()); }
        catch (IllegalArgumentException ignored) {}

        return new EventDetailItem(
                fe.getId(),
                fe.getTitle()         != null ? fe.getTitle()         : "",
                fe.getOrganiserName() != null ? fe.getOrganiserName() : "",
                fe.getDepartment()    != null ? fe.getDepartment()    : "",
                dateTime,
                date,
                time,
                fe.getVenue()         != null ? fe.getVenue()         : "",
                fe.getSignupsCount(),
                fe.getCapacity(),
                formatCategory(fe.getCategory()),
                cat,
                statusLabel,
                fe.getDescription()   != null ? fe.getDescription()   : "",
                (float) fe.getRating(),
                fe.getImageUrl(),
                fe.getDateEpoch()
        );
    }

    // ── View setup ────────────────────────────────────────────────────────────

    private void onEventReady() {
        bindViews();
        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        findViewById(R.id.btnNotification).setOnClickListener(v ->
                startActivity(new Intent(this, NotificationsActivity.class)));

        updateLikeButton();
        findViewById(R.id.ibLike).setOnClickListener(v -> toggleLike());
    }

    private void showLoading(boolean loading) {
        View progressBar = findViewById(R.id.progressBar);
        View content     = findViewById(R.id.scrollContent);
        if (progressBar != null) progressBar.setVisibility(loading ? View.VISIBLE : View.GONE);
        if (content     != null) content.setVisibility(loading ? View.GONE : View.VISIBLE);
    }

    private void bindViews() {
        ImageView ivEventImage = findViewById(R.id.ivEventImage);
        if (event.imageUrl != null && !event.imageUrl.isEmpty()) {
            Glide.with(this)
                    .load(event.imageUrl)
                    .centerCrop()
                    .placeholder(R.drawable.bg_event_placeholder)
                    .into(ivEventImage);
        }

        ((TextView) findViewById(R.id.tvTitle)).setText(event.title);
        ((TextView) findViewById(R.id.tvDate)).setText(event.date);
        ((TextView) findViewById(R.id.tvTime)).setText(event.time);
        ((TextView) findViewById(R.id.tvVenue)).setText(event.venue);
        ((TextView) findViewById(R.id.tvDescription)).setText(event.description);
        ((TextView) findViewById(R.id.tvOrganizer)).setText(event.organizer);
        ((TextView) findViewById(R.id.tvDept)).setText(event.organizerDept);

        String attendeesText = event.isCompleted()
                ? event.attendeeCount + "+"
                : event.attendeeCount + " / " + event.capacity + " attendees";
        ((TextView) findViewById(R.id.tvAttendees)).setText(attendeesText);
        ((TextView) findViewById(R.id.tvAttendeesLabel)).setText(
                event.isCompleted() ? "Participants" : "Attendees");

        TextView tvCat = findViewById(R.id.tvCategoryBadge);
        tvCat.setText(event.categoryLabel);
        setBadgeBg(tvCat, ContextCompat.getColor(this, R.color.secondary_color));
        tvCat.setTextColor(ContextCompat.getColor(this, R.color.dark_text));

        if ((event.isStarted() || event.isCompleted()) && event.rating > 0) {
            final float  r       = event.rating;
            final String eventId = firestoreEventId;
            final String title   = event.title;
            final String uid     = SessionManager.getUid();
            findViewById(R.id.cardRating).setVisibility(View.VISIBLE);
            ((TextView) findViewById(R.id.tvRating))
                    .setText(String.format("%.1f / 5.0", r));
            findViewById(R.id.btnReadReviews).setOnClickListener(v -> {
                ReviewsListDialog dialog = ReviewsListDialog.newInstance(eventId, title, r, uid);
                dialog.setOnReviewDeletedListener(deletedEventId -> {
                    loadFromFirestore(deletedEventId);
                    updateReviewButton();
                });
                dialog.show(getSupportFragmentManager(), "reviews");
            });
        } else {
            findViewById(R.id.cardRating).setVisibility(View.GONE);
        }

        updateRsvpButton();
        updateReviewButton();
    }

    private void updateRsvpButton() {
        if (event == null) return;
        MaterialButton btn = findViewById(R.id.btnRsvp);
        TextView tvQr      = findViewById(R.id.tvTopRightBadge);

        btn.setVisibility(View.VISIBLE);

        // Determine whether the current user has RSVPed
        boolean rsvped = (firestoreEventId != null)
                ? SessionManager.isRsvped(firestoreEventId)
                : SessionManager.isRsvped(event.title);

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

        } else if (event.isFull() && !rsvped) {
            btn.setText("Event Full");
            btn.setIcon(null);
            btn.setBackgroundTintList(android.content.res.ColorStateList.valueOf(
                    ContextCompat.getColor(this, R.color.tertiary_text_color)));
            btn.setTextColor(ContextCompat.getColor(this, R.color.primary_color));
            btn.setEnabled(false);
            tvQr.setVisibility(View.GONE);

        } else if (rsvped) {
            boolean hasStarted = (pendingCalendarEpoch > 0 && pendingCalendarEpoch < System.currentTimeMillis());
            boolean hasAttended = (firestoreEventId != null && SessionManager.hasAttended(firestoreEventId));

            if (hasStarted || hasAttended) {
                btn.setVisibility(View.GONE);
                tvQr.setVisibility(View.GONE);
            } else {
                btn.setText("Cancel RSVP");
                btn.setIcon(ContextCompat.getDrawable(this, R.drawable.ic_pending));
                btn.setIconTint(android.content.res.ColorStateList.valueOf(
                        ContextCompat.getColor(this, R.color.dark_text)));
                btn.setBackgroundTintList(android.content.res.ColorStateList.valueOf(
                        ContextCompat.getColor(this, R.color.danger_red)));
                btn.setTextColor(ContextCompat.getColor(this, R.color.dark_text));
                btn.setEnabled(true);
                btn.setOnClickListener(v -> doRsvpCancel());
                tvQr.setText("View QR");
                tvQr.setVisibility(View.VISIBLE);
                tvQr.setOnClickListener(v -> showQrDialog());
            }

        } else {
            btn.setText("RSVP");
            btn.setIcon(null);
            btn.setBackgroundTintList(android.content.res.ColorStateList.valueOf(
                    ContextCompat.getColor(this, R.color.secondary_color)));
            btn.setTextColor(ContextCompat.getColor(this, R.color.dark_text));
            btn.setEnabled(true);
            btn.setOnClickListener(v -> doRsvp());
            tvQr.setVisibility(View.GONE);
        }
    }

    private void updateReviewButton() {
        if (event == null || firestoreEventId == null) return;
        com.google.android.material.button.MaterialButton btnWriteReview =
                findViewById(R.id.btnWriteReview);
        if (btnWriteReview == null) return;

        boolean rsvped    = SessionManager.isRsvped(firestoreEventId);
        boolean started   = event.isStarted() || event.isCompleted();
        boolean reviewed  = SessionManager.hasReviewed(firestoreEventId);
        boolean canReview = rsvped && started && !reviewed;

        btnWriteReview.setVisibility(canReview ? View.VISIBLE : View.GONE);
        if (canReview) {
            btnWriteReview.setOnClickListener(v -> showReviewDialog());
        }
    }

    private void showReviewDialog() {
        if (firestoreEventId == null) return;
        ReviewDialog dialog = ReviewDialog.newInstance(firestoreEventId);
        dialog.setOnReviewSubmittedListener(eventId -> {
            // Reload event to pick up the updated rating
            loadFromFirestore(eventId);
            // Hide the review button immediately via session state
            updateReviewButton();
        });
        dialog.show(getSupportFragmentManager(), "review");
    }

    private void doRsvp() {
        if (firestoreEventId != null && SessionManager.isInitialized()) {
            String uid = SessionManager.getUid();
            MaterialButton btn = findViewById(R.id.btnRsvp);
            btn.setEnabled(false);
            FirestoreEventRepository.getInstance().rsvpToEvent(uid, firestoreEventId,
                    new FirestoreEventRepository.OnOperationCallback() {
                        @Override public void onSuccess() {
                            SessionManager.addRsvp(firestoreEventId);
                            event = event.withIncrementedAttendees();
                            updateRsvpButton();
                            // Sync to Google Calendar
                            requestCalendarSyncForRsvp();
                        }
                        @Override public void onFailure(String message) {
                            btn.setEnabled(true);
                            Toast.makeText(EventDetailActivity.this,
                                    "RSVP failed. Please try again.", Toast.LENGTH_SHORT).show();
                        }
                    });
        } else {
            // Local (mock) flow
            SessionManager.toggleRsvp(event.title);
            updateRsvpButton();
        }
    }

    private void doRsvpCancel() {
        if (firestoreEventId != null && SessionManager.isInitialized()) {
            String uid = SessionManager.getUid();
            MaterialButton btn = findViewById(R.id.btnRsvp);
            btn.setEnabled(false);
            FirestoreEventRepository.getInstance().cancelRsvp(uid, firestoreEventId,
                    new FirestoreEventRepository.OnOperationCallback() {
                        @Override public void onSuccess() {
                            SessionManager.removeRsvp(firestoreEventId);
                            event = event.withDecrementedAttendees();
                            updateRsvpButton();
                            // Remove from Google Calendar
                            removeFromCalendar();
                        }
                        @Override public void onFailure(String message) {
                            btn.setEnabled(true);
                            Toast.makeText(EventDetailActivity.this,
                                    "Cancel failed. Please try again.", Toast.LENGTH_SHORT).show();
                        }
                    });
        } else {
            // Local (mock) flow
            SessionManager.toggleRsvp(event.title);
            updateRsvpButton();
        }
    }

    private void updateLikeButton() {
        ImageButton ibLike = findViewById(R.id.ibLike);
        boolean liked = (firestoreEventId != null)
                ? SessionManager.isLiked(firestoreEventId)
                : SessionManager.isLiked(event.title);
        ibLike.setImageResource(liked ? R.drawable.ic_favorite : R.drawable.ic_favorite_border);
        ibLike.setColorFilter(ContextCompat.getColor(this,
                liked ? R.color.secondary_color : R.color.primary_text_color));
    }

    private void toggleLike() {
        if (firestoreEventId != null && SessionManager.isInitialized()) {
            String uid    = SessionManager.getUid();
            boolean liked = SessionManager.isLiked(firestoreEventId);
            if (liked) {
                SessionManager.removeLike(firestoreEventId);
                FirestoreEventRepository.getInstance().unlikeEvent(uid, firestoreEventId, null);
            } else {
                SessionManager.addLike(firestoreEventId);
                FirestoreEventRepository.getInstance().likeEvent(uid, firestoreEventId, null);
            }
        } else {
            // Mock / local flow
            SessionManager.toggleLike(event.title);
        }
        updateLikeButton();
    }

    // ── Google Calendar sync ──────────────────────────────────────────────────

    /** Called after a successful Firestore RSVP — adds event to device calendar. */
    private void requestCalendarSyncForRsvp() {
        if (event == null || firestoreEventId == null) return;

        // Derive the event's start epoch from the detail item via Firestore (we already have it)
        // Use the dateEpoch stored in the EventDetailItem's dateTime string — re-parse it
        // Simpler: we'll pass it through a stored field. We store it on toDetailItem.
        long epochMs = pendingCalendarEpoch; // set during loadFromFirestore

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.WRITE_CALENDAR)
                == PackageManager.PERMISSION_GRANTED) {
            syncAddToCalendar(epochMs);
        } else {
            // Request permission; if granted, launcher will call syncAddToCalendar()
            calendarPermLauncher.launch(Manifest.permission.WRITE_CALENDAR);
        }
    }

    private void syncAddToCalendar(long epochMs) {
        if (event == null || firestoreEventId == null) return;
        final String title   = event.title;
        final String desc    = event.description + "\nOrganised by " + event.organizer;
        final String venue   = event.venue;
        final String eventId = firestoreEventId;
        new Thread(() -> {
            long calEventId = CalendarSyncHelper.addEvent(this, title, desc, venue, epochMs);
            runOnUiThread(() -> {
                if (calEventId >= 0) {
                    CalendarPrefs.save(EventDetailActivity.this, eventId, calEventId);
                    Toast.makeText(EventDetailActivity.this,
                            "Added to Google Calendar", Toast.LENGTH_SHORT).show();
                }
            });
        }).start();
    }

    private void removeFromCalendar() {
        if (firestoreEventId == null) return;
        long calEventId = CalendarPrefs.get(this, firestoreEventId);
        if (calEventId < 0) return;
        final long   calId   = calEventId;
        final String eventId = firestoreEventId;
        new Thread(() -> {
            CalendarSyncHelper.removeEvent(EventDetailActivity.this, calId);
            runOnUiThread(() -> CalendarPrefs.remove(EventDetailActivity.this, eventId));
        }).start();
    }

    private void showQrDialog() {
        if (firestoreEventId == null || !SessionManager.isInitialized()) return;
        String studentId = SessionManager.getUid();
        if (studentId == null) return;

        String qrContent = firestoreEventId + "|" + studentId;

        try {
            com.google.zxing.qrcode.QRCodeWriter writer = new com.google.zxing.qrcode.QRCodeWriter();
            com.google.zxing.common.BitMatrix bitMatrix = writer.encode(qrContent, com.google.zxing.BarcodeFormat.QR_CODE, 600, 600);
            int width = bitMatrix.getWidth();
            int height = bitMatrix.getHeight();
            android.graphics.Bitmap bitmap = android.graphics.Bitmap.createBitmap(width, height, android.graphics.Bitmap.Config.ARGB_8888);
            
            int qrColor = getColor(R.color.base_color);
            int bgColor = android.graphics.Color.WHITE;
            
            for (int x = 0; x < width; x++) {
                for (int y = 0; y < height; y++) {
                    bitmap.setPixel(x, y, bitMatrix.get(x, y) ? qrColor : bgColor);
                }
            }

            android.widget.LinearLayout layout = new android.widget.LinearLayout(this);
            layout.setOrientation(android.widget.LinearLayout.VERTICAL);
            layout.setGravity(android.view.Gravity.CENTER);
            int padding = (int) (24 * getResources().getDisplayMetrics().density);
            layout.setPadding(padding, padding, padding, padding);

            android.widget.TextView tvTitle = new android.widget.TextView(this);
            tvTitle.setText("Your Event Ticket");
            tvTitle.setTextSize(22);
            tvTitle.setTypeface(null, android.graphics.Typeface.BOLD);
            tvTitle.setTextColor(getColor(R.color.primary_text_color));
            tvTitle.setGravity(android.view.Gravity.CENTER);
            layout.addView(tvTitle);

            android.widget.TextView tvSubtitle = new android.widget.TextView(this);
            tvSubtitle.setText("Show this QR code at the entrance");
            tvSubtitle.setTextSize(14);
            tvSubtitle.setTextColor(getColor(R.color.secondary_text_color));
            tvSubtitle.setGravity(android.view.Gravity.CENTER);
            tvSubtitle.setPadding(0, (int) (8 * getResources().getDisplayMetrics().density), 0, (int) (24 * getResources().getDisplayMetrics().density));
            layout.addView(tvSubtitle);

            android.widget.ImageView imageView = new android.widget.ImageView(this);
            imageView.setImageBitmap(bitmap);
            
            android.graphics.drawable.GradientDrawable roundedWhite = new android.graphics.drawable.GradientDrawable();
            roundedWhite.setColor(android.graphics.Color.WHITE);
            roundedWhite.setCornerRadius(16 * getResources().getDisplayMetrics().density);
            imageView.setBackground(roundedWhite);
            
            int qrPadding = (int) (12 * getResources().getDisplayMetrics().density);
            imageView.setPadding(qrPadding, qrPadding, qrPadding, qrPadding);
            
            layout.addView(imageView);

            android.graphics.drawable.GradientDrawable dialogBg = new android.graphics.drawable.GradientDrawable();
            dialogBg.setColor(getColor(R.color.primary_color));
            dialogBg.setCornerRadius(24 * getResources().getDisplayMetrics().density);

            androidx.appcompat.app.AlertDialog dialog = new com.google.android.material.dialog.MaterialAlertDialogBuilder(this)
                    .setView(layout)
                    .setPositiveButton("Close", null)
                    .create();
            
            dialog.getWindow().setBackgroundDrawable(dialogBg);
            dialog.show();
            
            dialog.getButton(android.app.AlertDialog.BUTTON_POSITIVE).setTextColor(getColor(R.color.secondary_color));
        } catch (Exception e) {
            android.widget.Toast.makeText(this, "Failed to generate QR Code", android.widget.Toast.LENGTH_SHORT).show();
        }
    }

    private void setBadgeBg(TextView tv, int color) {
        GradientDrawable bg = new GradientDrawable();
        bg.setShape(GradientDrawable.RECTANGLE);
        bg.setCornerRadius(20 * getResources().getDisplayMetrics().density);
        bg.setColor(color);
        tv.setBackground(bg);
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
}
