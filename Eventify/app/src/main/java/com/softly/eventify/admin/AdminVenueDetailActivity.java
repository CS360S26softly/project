package com.softly.eventify.admin;

import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.softly.eventify.R;
import com.softly.eventify.model.FirestoreVenueBooking;
import com.softly.eventify.service.FirestoreEventRepository;

import java.util.HashMap;
import java.util.Map;

/**
 * Admin screen for reviewing a single venue booking request.
 * Provides Approve (with optional alternate venue/capacity) and Reject actions for PENDING requests.
 */
public class AdminVenueDetailActivity extends AppCompatActivity {

    public static final String EXTRA_BOOKING_ID = "booking_id";

    private FirestoreVenueBooking currentBooking;

    private TextView       tvStatusBadge, tvAltVenueTag, tvTitle, tvDescription, tvDate, tvTime;
    private TextView       tvRequestedVenue, tvRequestedCapacity;
    private TextView       tvAlternateVenue, tvAlternateCapacity;
    private TextView       tvLinkedEvent, tvMultimedia;
    private TextView       tvOrganiser, tvOrganiserEmail;
    private MaterialButton btnApprove, btnReject;
    private com.google.android.material.card.MaterialCardView cardAlternateVenue;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.admin_activity_venue_detail);

        bindViews();
        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        String bookingId = getIntent().getStringExtra(EXTRA_BOOKING_ID);
        if (bookingId == null) { finish(); return; }

        showLoading(true);
        FirestoreEventRepository.getInstance().getVenueBookingById(bookingId,
                new FirestoreEventRepository.OnVenueBookingLoadedCallback() {
                    @Override public void onSuccess(FirestoreVenueBooking booking) {
                        currentBooking = booking;
                        showLoading(false);
                        populateViews(booking);
                    }
                    @Override public void onFailure(String message) {
                        Toast.makeText(AdminVenueDetailActivity.this,
                                "Failed to load venue booking.", Toast.LENGTH_SHORT).show();
                        finish();
                    }
                });
    }

    private void bindViews() {
        tvStatusBadge       = findViewById(R.id.tvStatusBadge);
        tvAltVenueTag       = findViewById(R.id.tvAltVenueTag);
        tvTitle             = findViewById(R.id.tvTitle);
        tvDescription       = findViewById(R.id.tvDescription);
        tvDate              = findViewById(R.id.tvDate);
        tvTime              = findViewById(R.id.tvTime);
        tvRequestedVenue    = findViewById(R.id.tvRequestedVenue);
        tvRequestedCapacity = findViewById(R.id.tvRequestedCapacity);
        tvAlternateVenue    = findViewById(R.id.tvAlternateVenue);
        tvAlternateCapacity = findViewById(R.id.tvAlternateCapacity);
        cardAlternateVenue  = findViewById(R.id.cardAlternateVenue);
        tvLinkedEvent       = findViewById(R.id.tvLinkedEvent);
        tvMultimedia        = findViewById(R.id.tvMultimedia);
        tvOrganiser         = findViewById(R.id.tvOrganiser);
        tvOrganiserEmail    = findViewById(R.id.tvOrganiserEmail);
        btnApprove          = findViewById(R.id.btnApprove);
        btnReject           = findViewById(R.id.btnReject);
    }

    private void populateViews(FirestoreVenueBooking b) {
        String status = b.getStatus() != null ? b.getStatus() : "PENDING";
        tvStatusBadge.setText(statusLabel(status));
        GradientDrawable statusBg = (GradientDrawable) tvStatusBadge.getBackground().mutate();
        statusBg.setStroke(0, 0);
        statusBg.setColor(statusColor(status));
        tvStatusBadge.setBackground(statusBg);
        tvStatusBadge.setTextColor(ContextCompat.getColor(this,
                R.color.dark_text));

        tvTitle.setText(b.getTitle() != null ? b.getTitle() : "—");
        tvDescription.setText(b.getDescription() != null ? b.getDescription() : "—");
        tvDate.setText(!b.getFormattedBookingDate().isEmpty() ? b.getFormattedBookingDate() : "—");
        tvTime.setText(!b.getFormattedTimeRange().isEmpty() ? b.getFormattedTimeRange() : "—");
        tvRequestedVenue.setText(b.getRequestedVenue() != null ? b.getRequestedVenue() : "—");
        tvRequestedCapacity.setText(String.valueOf(b.getRequestedCapacity()));
        tvLinkedEvent.setText(b.getLinkedEventDisplayTitle());
        tvMultimedia.setText(b.isMultimediaRequired() ? "Yes" : "No");
        tvOrganiser.setText(b.getOrganiserName() != null ? b.getOrganiserName() : "—");
        tvOrganiserEmail.setText(b.getOrganiserEmail() != null ? b.getOrganiserEmail() : "");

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

        if ("PENDING".equalsIgnoreCase(status)) {
            btnApprove.setVisibility(View.VISIBLE);
            btnReject.setVisibility(View.VISIBLE);
            btnApprove.setOnClickListener(v -> showApproveDialog());
            btnReject.setOnClickListener(v -> confirmAndReject());
        }
    }

    /** Shows a styled dialog for approving with optional alternate venue/capacity. */
    private void showApproveDialog() {
        View dialogView = LayoutInflater.from(this)
                .inflate(R.layout.admin_dialog_approve_venue, null);

        TextInputEditText etAlternateVenue    = dialogView.findViewById(R.id.etAlternateVenue);
        TextInputEditText etAlternateCapacity = dialogView.findViewById(R.id.etAlternateCapacity);

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setView(dialogView)
                .create();

        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        }

        dialogView.findViewById(R.id.btnDialogCancel).setOnClickListener(v -> dialog.dismiss());

        dialogView.findViewById(R.id.btnDialogApprove).setOnClickListener(v -> {
            String altVenue = etAlternateVenue.getText() != null
                    ? etAlternateVenue.getText().toString().trim() : "";
            String altCapStr = etAlternateCapacity.getText() != null
                    ? etAlternateCapacity.getText().toString().trim() : "";
            int altCapacity = 0;
            if (!altCapStr.isEmpty()) {
                try { altCapacity = Integer.parseInt(altCapStr); } catch (NumberFormatException ignored) {}
            }
            dialog.dismiss();
            approveBooking(altVenue, altCapacity);
        });

        dialog.show();
    }

    private void approveBooking(String alternateVenue, int alternateCapacity) {
        btnApprove.setEnabled(false);
        btnReject.setEnabled(false);

        Map<String, Object> updates = new HashMap<>();
        updates.put("status", "APPROVED");
        if (!alternateVenue.isEmpty()) {
            updates.put("alternateVenue", alternateVenue);
        }
        if (alternateCapacity > 0) {
            updates.put("alternateCapacity", alternateCapacity);
        }

        FirestoreEventRepository.getInstance().updateVenueBooking(currentBooking.getId(), updates,
                new FirestoreEventRepository.OnWriteCallback() {
                    @Override public void onSuccess(String id) {
                        sendOrganiserNotification("APPROVED", alternateVenue);
                        Toast.makeText(AdminVenueDetailActivity.this,
                                "Venue booking approved.", Toast.LENGTH_SHORT).show();
                        setResult(RESULT_OK);
                        finish();
                    }
                    @Override public void onFailure(String message) {
                        Toast.makeText(AdminVenueDetailActivity.this,
                                "Failed: " + message, Toast.LENGTH_SHORT).show();
                        btnApprove.setEnabled(true);
                        btnReject.setEnabled(true);
                    }
                });
    }

    private void confirmAndReject() {
        btnApprove.setEnabled(false);
        btnReject.setEnabled(false);

        Map<String, Object> updates = new HashMap<>();
        updates.put("status", "REJECTED");

        FirestoreEventRepository.getInstance().updateVenueBooking(currentBooking.getId(), updates,
                new FirestoreEventRepository.OnWriteCallback() {
                    @Override public void onSuccess(String id) {
                        sendOrganiserNotification("REJECTED", null);
                        Toast.makeText(AdminVenueDetailActivity.this,
                                "Venue booking rejected.", Toast.LENGTH_SHORT).show();
                        setResult(RESULT_OK);
                        finish();
                    }
                    @Override public void onFailure(String message) {
                        Toast.makeText(AdminVenueDetailActivity.this,
                                "Failed: " + message, Toast.LENGTH_SHORT).show();
                        btnApprove.setEnabled(true);
                        btnReject.setEnabled(true);
                    }
                });
    }

    private void sendOrganiserNotification(String newStatus, String alternateVenue) {
        if (currentBooking.getOrganiserUid() == null) return;

        boolean approved = "APPROVED".equalsIgnoreCase(newStatus);
        String  title    = currentBooking.getTitle() != null ? currentBooking.getTitle() : "your venue booking";

        String message;
        if (approved) {
            if (alternateVenue != null && !alternateVenue.isEmpty()) {
                message = "Your venue booking \"" + title + "\" has been approved with an alternate venue: " + alternateVenue;
            } else {
                message = "Your venue booking \"" + title + "\" has been approved.";
            }
        } else {
            message = "Your venue booking \"" + title + "\" has been rejected.";
        }

        Map<String, Object> notif = new HashMap<>();
        notif.put("status",          newStatus);
        notif.put("venueBookingId",  currentBooking.getId());
        notif.put("venueBookingTitle", title);
        notif.put("message",         message);
        notif.put("sentAt",          System.currentTimeMillis());
        if (alternateVenue != null && !alternateVenue.isEmpty()) {
            notif.put("alternateVenue", alternateVenue);
        }

        FirestoreEventRepository.getInstance()
                .sendOrganiserNotification(currentBooking.getOrganiserUid(), notif,
                        new FirestoreEventRepository.OnWriteCallback() {
                            @Override public void onSuccess(String id) { /* silent */ }
                            @Override public void onFailure(String message) { /* silent */ }
                        });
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
