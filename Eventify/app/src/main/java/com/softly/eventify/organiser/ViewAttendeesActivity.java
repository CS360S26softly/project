package com.softly.eventify.organiser;

import android.content.Intent;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;
import com.softly.eventify.R;
import com.softly.eventify.organiser.adapter.AttendeeAdapter;
import com.softly.eventify.service.FirestoreEventRepository;

import androidx.activity.result.ActivityResultLauncher;
import com.journeyapps.barcodescanner.ScanContract;
import com.journeyapps.barcodescanner.ScanOptions;
import com.journeyapps.barcodescanner.ScanIntentResult;

import java.util.ArrayList;
import java.util.List;

/**
 * Organiser activity for viewing the RSVP list of an event and marking attendees as present.
 */
public class ViewAttendeesActivity extends AppCompatActivity {

    public static final String EXTRA_EVENT_ID    = "extra_event_id";
    public static final String EXTRA_TITLE       = "extra_title";
    public static final String EXTRA_DATE        = "extra_date";
    public static final String EXTRA_VENUE       = "extra_venue";
    public static final String EXTRA_SIGNUPS     = "extra_signups";
    public static final String EXTRA_CAPACITY    = "extra_capacity";
    public static final String EXTRA_STATUS      = "extra_status";
    public static final String EXTRA_TYPE        = "extra_type";
    public static final String EXTRA_IS_COMPLETED = "extra_is_completed";

    private AttendeeAdapter adapter;

    private String currentEventId;

    private final ActivityResultLauncher<ScanOptions> barcodeLauncher = registerForActivityResult(
            new ScanContract(),
            result -> {
                if(result.getContents() == null) {
                    Toast.makeText(this, "Scan cancelled", Toast.LENGTH_SHORT).show();
                } else {
                    handleScanResult(result.getContents());
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.organiser_activity_view_attendees);

        String eventId  = getIntent().getStringExtra(EXTRA_EVENT_ID);
        currentEventId = eventId;
        String title    = getIntent().getStringExtra(EXTRA_TITLE);
        String date     = getIntent().getStringExtra(EXTRA_DATE);
        String venue    = getIntent().getStringExtra(EXTRA_VENUE);
        int    signups  = getIntent().getIntExtra(EXTRA_SIGNUPS,  0);
        int    capacity = getIntent().getIntExtra(EXTRA_CAPACITY, 0);
        String status   = getIntent().getStringExtra(EXTRA_STATUS);
        String type     = getIntent().getStringExtra(EXTRA_TYPE);
        boolean isCompleted = getIntent().getBooleanExtra(EXTRA_IS_COMPLETED, false);

        ImageButton    btnBack           = findViewById(R.id.btnBack);
        TextView       tvTypeBadge       = findViewById(R.id.tvTypeBadge);
        TextView       tvStatusBadge     = findViewById(R.id.tvStatusBadge);
        TextView       tvTitle           = findViewById(R.id.tvTitle);
        TextView       tvDate            = findViewById(R.id.tvDate);
        TextView       tvVenue           = findViewById(R.id.tvVenue);
        TextView       tvRsvpCount       = findViewById(R.id.tvRsvpCount);
        MaterialButton btnMarkAttendance = findViewById(R.id.btnMarkAttendance);
        ImageButton    btnSearchBack     = findViewById(R.id.btnSearchBack);
        EditText       etSearch          = findViewById(R.id.etSearch);
        RecyclerView   recyclerView      = findViewById(R.id.recyclerAttendees);

        tvTypeBadge.setText(type != null ? capitalize(type) : "Event");
        tvTitle.setText(title);
        tvDate.setText(date);
        tvVenue.setText(venue);
        tvRsvpCount.setText(getString(R.string.label_rsvps, signups, capacity));

        GradientDrawable statusBg = new GradientDrawable();
        statusBg.setShape(GradientDrawable.RECTANGLE);
        statusBg.setCornerRadius(6 * getResources().getDisplayMetrics().density);
        statusBg.setColor(statusColorFor(status));
        tvStatusBadge.setText(status != null ? capitalize(status) : "");
        tvStatusBadge.setBackground(statusBg);

        adapter = new AttendeeAdapter();
        adapter.setOnAttendanceChangedListener((studentUid, attended) -> {
            if (currentEventId == null) return;
            if (attended) {
                FirestoreEventRepository.getInstance().markAttendance(
                        currentEventId, studentUid, new FirestoreEventRepository.OnOperationCallback() {
                            @Override public void onSuccess() {
                                Toast.makeText(ViewAttendeesActivity.this,
                                        "Attendance marked", Toast.LENGTH_SHORT).show();
                            }
                            @Override public void onFailure(String message) {
                                Toast.makeText(ViewAttendeesActivity.this,
                                        "Failed to mark attendance", Toast.LENGTH_SHORT).show();
                                loadAttendeesFromFirestore(currentEventId); // revert UI
                            }
                        });
            } else {
                FirestoreEventRepository.getInstance().unmarkAttendance(
                        currentEventId, studentUid, new FirestoreEventRepository.OnOperationCallback() {
                            @Override public void onSuccess() {
                                Toast.makeText(ViewAttendeesActivity.this,
                                        "Attendance removed", Toast.LENGTH_SHORT).show();
                            }
                            @Override public void onFailure(String message) {
                                Toast.makeText(ViewAttendeesActivity.this,
                                        "Failed to remove attendance", Toast.LENGTH_SHORT).show();
                                loadAttendeesFromFirestore(currentEventId); // revert UI
                            }
                        });
            }
        });
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(adapter);

        // Load real attendees from Firestore if an event ID was supplied
        if (eventId != null) {
            loadAttendeesFromFirestore(eventId);
        }

        etSearch.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                adapter.filter(s.toString());
            }
            @Override public void afterTextChanged(Editable s) {}
        });

        btnSearchBack.setOnClickListener(v -> {
            if (etSearch.getText().length() > 0) etSearch.setText("");
            else finish();
        });

        btnBack.setOnClickListener(v -> finish());
        findViewById(R.id.btnNotifications).setOnClickListener(v ->
                startActivity(new Intent(this, OrganiserNotificationsActivity.class)));

        if (isCompleted) btnMarkAttendance.setVisibility(android.view.View.GONE);

        btnMarkAttendance.setOnClickListener(v -> launchScanner());
    }

    private void launchScanner() {
        ScanOptions options = new ScanOptions();
        options.setPrompt("Scan attendee QR code");
        options.setBeepEnabled(false);
        options.setOrientationLocked(true);
        options.setDesiredBarcodeFormats(ScanOptions.QR_CODE);
        barcodeLauncher.launch(options);
    }

    private void handleScanResult(String payload) {
        if (payload == null || !payload.contains("|")) {
            Toast.makeText(this, "Invalid QR Code format", Toast.LENGTH_SHORT).show();
            return;
        }

        String[] parts = payload.split("\\|");
        if (parts.length != 2) {
            Toast.makeText(this, "Invalid QR Code format", Toast.LENGTH_SHORT).show();
            return;
        }

        String scannedEventId = parts[0];
        String studentId = parts[1];

        if (currentEventId == null || !currentEventId.equals(scannedEventId)) {
            Toast.makeText(this, "This ticket is for a different event", Toast.LENGTH_LONG).show();
            return;
        }

        FirestoreEventRepository.getInstance().markAttendance(currentEventId, studentId, new FirestoreEventRepository.OnOperationCallback() {
            @Override
            public void onSuccess() {
                Toast.makeText(ViewAttendeesActivity.this, "Attendance marked successfully!", Toast.LENGTH_SHORT).show();
                // Reload list to update checkbox state
                loadAttendeesFromFirestore(currentEventId);
            }

            @Override
            public void onFailure(String message) {
                Toast.makeText(ViewAttendeesActivity.this, "Failed to mark attendance: " + message, Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void loadAttendeesFromFirestore(String eventId) {
        FirestoreEventRepository.getInstance().getAttendeesForEvent(eventId,
                new FirestoreEventRepository.OnAttendeesLoadedCallback() {
                    @Override
                    public void onSuccess(List<FirestoreEventRepository.AttendeeInfo> attendees) {
                        List<AttendeeAdapter.AttendeeItem> items = new ArrayList<>();
                        for (FirestoreEventRepository.AttendeeInfo a : attendees) {
                            // Derive a roll number from the email prefix (e.g. "27100046@lums.edu.pk")
                            String rollNo = a.email.contains("@")
                                    ? a.email.split("@")[0]
                                    : a.email;
                            items.add(new AttendeeAdapter.AttendeeItem(a.uid, a.name, rollNo, a.attended));
                        }
                        adapter.updateData(items);
                    }

                    @Override
                    public void onFailure(String message) {
                        Toast.makeText(ViewAttendeesActivity.this,
                                "Could not load attendees.", Toast.LENGTH_SHORT).show();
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
