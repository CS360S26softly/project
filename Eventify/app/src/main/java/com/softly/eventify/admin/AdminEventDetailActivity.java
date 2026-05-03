package com.softly.eventify.admin;

import android.app.Dialog;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.bumptech.glide.Glide;
import com.google.android.material.button.MaterialButton;
import com.softly.eventify.R;
import com.softly.eventify.model.FirestoreEvent;
import com.softly.eventify.service.FirestoreEventRepository;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

/**
 * Admin screen for reviewing a single event's full details.
 * Provides approve, reject, and complete actions that update Firestore event status.
 */
public class AdminEventDetailActivity extends AppCompatActivity {

    public static final String EXTRA_EVENT_ID = "event_id";

    private FirestoreEvent currentEvent;

    private ImageView      ivEventImage;
    private TextView       tvCategoryBadge, tvStatusBadge;
    private TextView       tvTitle, tvDate, tvTime, tvVenue;
    private TextView       tvDescription, tvOrganiser, tvDepartment, tvContact;
    private MaterialButton btnCancelEvent, btnApprove, btnReject;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.admin_activity_event_detail);

        bindViews();
        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        String eventId = getIntent().getStringExtra(EXTRA_EVENT_ID);
        if (eventId == null) { finish(); return; }

        showLoading(true);
        FirestoreEventRepository.getInstance().getEventById(eventId,
                new FirestoreEventRepository.OnEventLoadedCallback() {
                    @Override public void onSuccess(FirestoreEvent event) {
                        currentEvent = event;
                        showLoading(false);
                        populateViews(event);
                    }
                    @Override public void onFailure(String message) {
                        Toast.makeText(AdminEventDetailActivity.this,
                                "Failed to load event.", Toast.LENGTH_SHORT).show();
                        finish();
                    }
                });
    }

    private void bindViews() {
        ivEventImage    = findViewById(R.id.ivEventImage);
        tvCategoryBadge = findViewById(R.id.tvCategoryBadge);
        tvStatusBadge   = findViewById(R.id.tvStatusBadge);
        tvTitle         = findViewById(R.id.tvTitle);
        tvDate          = findViewById(R.id.tvDate);
        tvTime          = findViewById(R.id.tvTime);
        tvVenue         = findViewById(R.id.tvVenue);
        tvDescription   = findViewById(R.id.tvDescription);
        tvOrganiser     = findViewById(R.id.tvOrganiser);
        tvDepartment    = findViewById(R.id.tvDepartment);
        tvContact       = findViewById(R.id.tvContact);
        btnCancelEvent  = findViewById(R.id.btnCancelEvent);
        btnApprove      = findViewById(R.id.btnApprove);
        btnReject       = findViewById(R.id.btnReject);
    }

    private void populateViews(FirestoreEvent event) {
        // Hero image
        if (event.getImageUrl() != null && !event.getImageUrl().isEmpty()) {
            Glide.with(this).load(event.getImageUrl()).centerCrop()
                    .placeholder(R.drawable.bg_event_placeholder).into(ivEventImage);
        }

        // Category badge — same pill style as student detail screen
        String catLabel = formatCategory(event.getCategory());
        tvCategoryBadge.setText(catLabel);
        GradientDrawable catBg = new GradientDrawable();
        catBg.setShape(GradientDrawable.RECTANGLE);
        catBg.setCornerRadius(20 * getResources().getDisplayMetrics().density);
        catBg.setColor(ContextCompat.getColor(this, R.color.secondary_color));
        tvCategoryBadge.setBackground(catBg);
        tvCategoryBadge.setTextColor(ContextCompat.getColor(this, R.color.dark_text));

        // Status badge (top-right overlay)
        String status = event.getStatus() != null ? event.getStatus() : "PENDING";
        tvStatusBadge.setText(statusLabel(status));
        GradientDrawable statusBg = (GradientDrawable) tvStatusBadge.getBackground().mutate();
        statusBg.setStroke(0, 0);
        statusBg.setColor(statusColor(status));
        tvStatusBadge.setBackground(statusBg);
        tvStatusBadge.setTextColor(ContextCompat.getColor(this, R.color.dark_text));

        // Text fields
        tvTitle.setText(event.getTitle() != null ? event.getTitle() : "");
        tvDescription.setText(event.getDescription() != null ? event.getDescription() : "");
        tvVenue.setText(event.getVenue() != null ? event.getVenue() : "—");
        tvOrganiser.setText(event.getOrganiserName() != null ? event.getOrganiserName() : "—");
        tvDepartment.setText(event.getDepartment() != null ? event.getDepartment() : "");
        tvContact.setText(event.getPointOfContactEmail() != null ? event.getPointOfContactEmail() : "");

        // Date / time
        if (event.getDateEpoch() > 0) {
            LocalDateTime startDt = Instant.ofEpochMilli(event.getDateEpoch())
                    .atZone(ZoneId.systemDefault()).toLocalDateTime();
            tvDate.setText(event.getFormattedDateShort());
            
            String timeStr = startDt.format(DateTimeFormatter.ofPattern("hh:mm a"));
            if (event.getEndDateEpoch() > event.getDateEpoch()) {
                LocalDateTime endDt = Instant.ofEpochMilli(event.getEndDateEpoch())
                        .atZone(ZoneId.systemDefault()).toLocalDateTime();
                timeStr += " - " + endDt.format(DateTimeFormatter.ofPattern("hh:mm a"));
            }
            tvTime.setText(timeStr);
        } else {
            tvDate.setText("—");
            tvTime.setText("—");
        }

        // Action buttons
        if ("PENDING".equalsIgnoreCase(status)) {
            btnApprove.setVisibility(View.VISIBLE);
            btnReject.setVisibility(View.VISIBLE);
            btnApprove.setOnClickListener(v -> updateStatus("APPROVED"));
            btnReject.setOnClickListener(v -> updateStatus("REJECTED"));
        } else if ("APPROVED".equalsIgnoreCase(status) && !event.isDatePassed()) {
            btnCancelEvent.setVisibility(View.VISIBLE);
            btnCancelEvent.setOnClickListener(v -> showCancelDialog());
        }
        // Terminal states and past events: no buttons shown
    }

    private void showCancelDialog() {
        String title = currentEvent.getTitle() != null ? currentEvent.getTitle() : "this event";

        View dialogView = LayoutInflater.from(this)
                .inflate(R.layout.admin_dialog_cancel_event, null);
        ((TextView) dialogView.findViewById(R.id.tvDialogMessage))
                .setText("Are you sure you want to cancel \""
                        + title + "\"? It will be removed from the published events.");

        GradientDrawable bg = new GradientDrawable();
        bg.setShape(GradientDrawable.RECTANGLE);
        bg.setCornerRadius(24 * getResources().getDisplayMetrics().density);
        bg.setColor(ContextCompat.getColor(this, R.color.primary_color));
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
            updateStatus("CANCELLED");
        });

        dialog.show();
    }

    private void updateStatus(String newStatus) {
        btnCancelEvent.setEnabled(false);
        btnApprove.setEnabled(false);
        btnReject.setEnabled(false);

        FirestoreEventRepository.getInstance().updateEventStatus(
                currentEvent.getId(), newStatus,
                new FirestoreEventRepository.OnOperationCallback() {
                    @Override public void onSuccess() {
                        Toast.makeText(AdminEventDetailActivity.this,
                                "Event " + statusLabel(newStatus) + ".", Toast.LENGTH_SHORT).show();
                        setResult(RESULT_OK);
                        finish();
                    }
                    @Override public void onFailure(String message) {
                        Toast.makeText(AdminEventDetailActivity.this,
                                "Failed: " + message, Toast.LENGTH_SHORT).show();
                        btnCancelEvent.setEnabled(true);
                        btnApprove.setEnabled(true);
                        btnReject.setEnabled(true);
                    }
                });
    }

    private void showLoading(boolean loading) {
        findViewById(R.id.progressBar).setVisibility(loading ? View.VISIBLE : View.GONE);
        findViewById(R.id.scrollContent).setVisibility(loading ? View.GONE : View.VISIBLE);
    }

    private String statusLabel(String status) {
        if (status == null) return "Pending";
        switch (status.toUpperCase()) {
            case "APPROVED":  return "Published";
            case "PENDING":   return "Pending";
            case "REJECTED":  return "Rejected";
            case "CANCELLED": return "Cancelled";
            case "COMPLETED": return "Completed";
            default:          return status;
        }
    }

    private int statusColor(String status) {
        if (status == null) return ContextCompat.getColor(this, R.color.alert_amber);
        switch (status.toUpperCase()) {
            case "APPROVED":
            case "COMPLETED": return ContextCompat.getColor(this, R.color.success_green);
            case "REJECTED":
            case "CANCELLED": return ContextCompat.getColor(this, R.color.danger_red);
            default:          return ContextCompat.getColor(this, R.color.alert_amber);
        }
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
