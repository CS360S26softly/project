package com.softly.eventify.organiser;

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

import java.util.Arrays;
import java.util.List;

public class ViewAttendeesActivity extends AppCompatActivity {

    public static final String EXTRA_TITLE    = "extra_title";
    public static final String EXTRA_DATE     = "extra_date";
    public static final String EXTRA_VENUE    = "extra_venue";
    public static final String EXTRA_SIGNUPS  = "extra_signups";
    public static final String EXTRA_CAPACITY = "extra_capacity";
    public static final String EXTRA_STATUS   = "extra_status";
    public static final String EXTRA_TYPE         = "extra_type";
    public static final String EXTRA_IS_COMPLETED = "extra_is_completed";

    private AttendeeAdapter adapter;

    // Mock attendee data
    private static final List<AttendeeAdapter.AttendeeItem> MOCK_ATTENDEES = Arrays.asList(
            new AttendeeAdapter.AttendeeItem("Qasim Ayub",    "27100168", true),
            new AttendeeAdapter.AttendeeItem("Novera Shahid", "27100392", true),
            new AttendeeAdapter.AttendeeItem("Student 3",     "27100101", true),
            new AttendeeAdapter.AttendeeItem("Student 4",     "27100102", true),
            new AttendeeAdapter.AttendeeItem("Student 5",     "27100103", true),
            new AttendeeAdapter.AttendeeItem("Student 6",     "27100104", true),
            new AttendeeAdapter.AttendeeItem("Student 7",     "27100105", true),
            new AttendeeAdapter.AttendeeItem("Student 8",     "27100106", true),
            new AttendeeAdapter.AttendeeItem("Student 9",     "27100107", true),
            new AttendeeAdapter.AttendeeItem("Student 10",    "27100108", true),
            new AttendeeAdapter.AttendeeItem("Student 11",    "27100109", true),
            new AttendeeAdapter.AttendeeItem("Student 12",    "27100110", true)
    );

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.organiser_activity_view_attendees);

        // Read intent extras
        String title    = getIntent().getStringExtra(EXTRA_TITLE);
        String date     = getIntent().getStringExtra(EXTRA_DATE);
        String venue    = getIntent().getStringExtra(EXTRA_VENUE);
        int signups     = getIntent().getIntExtra(EXTRA_SIGNUPS, 0);
        int capacity    = getIntent().getIntExtra(EXTRA_CAPACITY, 0);
        String status   = getIntent().getStringExtra(EXTRA_STATUS);
        String type         = getIntent().getStringExtra(EXTRA_TYPE);
        boolean isCompleted = getIntent().getBooleanExtra(EXTRA_IS_COMPLETED, false);

        // Views
        ImageButton btnBack         = findViewById(R.id.btnBack);
        TextView tvTypeBadge        = findViewById(R.id.tvTypeBadge);
        TextView tvStatusBadge      = findViewById(R.id.tvStatusBadge);
        TextView tvTitle            = findViewById(R.id.tvTitle);
        TextView tvDate             = findViewById(R.id.tvDate);
        TextView tvVenue            = findViewById(R.id.tvVenue);
        TextView tvRsvpCount        = findViewById(R.id.tvRsvpCount);
        MaterialButton btnMarkAttendance = findViewById(R.id.btnMarkAttendance);
        ImageButton btnSearchBack   = findViewById(R.id.btnSearchBack);
        EditText etSearch           = findViewById(R.id.etSearch);
        RecyclerView recyclerView   = findViewById(R.id.recyclerAttendees);

        // Populate fields
        tvTypeBadge.setText(type != null ? capitalize(type) : "Event");
        tvTitle.setText(title);
        tvDate.setText(date);
        tvVenue.setText(venue);
        tvRsvpCount.setText(getString(R.string.label_rsvps, signups, capacity));

        // Status badge
        tvStatusBadge.setText(status != null ? capitalize(status) : "");
        GradientDrawable statusBg = new GradientDrawable();
        statusBg.setShape(GradientDrawable.RECTANGLE);
        statusBg.setCornerRadius(6 * getResources().getDisplayMetrics().density);
        statusBg.setColor(statusColorFor(status));
        tvStatusBadge.setBackground(statusBg);

        // RecyclerView
        adapter = new AttendeeAdapter();
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(adapter);
        adapter.updateData(MOCK_ATTENDEES);

        // Search
        etSearch.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                adapter.filter(s.toString());
            }
            @Override public void afterTextChanged(Editable s) {}
        });

        // Search back button clears search or finishes if empty
        btnSearchBack.setOnClickListener(v -> {
            if (etSearch.getText().length() > 0) {
                etSearch.setText("");
            } else {
                finish();
            }
        });

        btnBack.setOnClickListener(v -> finish());

        // Hide Mark Attendance for completed past events
        if (isCompleted) {
            btnMarkAttendance.setVisibility(android.view.View.GONE);
        }

        btnMarkAttendance.setOnClickListener(v ->
                Toast.makeText(this, "Attendance marked", Toast.LENGTH_SHORT).show());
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
