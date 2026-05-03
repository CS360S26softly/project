package com.softly.eventify.organiser;

import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.os.Bundle;
import android.text.TextUtils;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.switchmaterial.SwitchMaterial;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.softly.eventify.R;
import com.softly.eventify.model.FirestoreEvent;
import com.softly.eventify.model.FirestoreVenueBooking;
import com.softly.eventify.service.FirestoreEventRepository;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Organiser activity for submitting or editing a venue booking request.
 * Supports linking to an approved upcoming event and optional multimedia requirement.
 */
public class CreateVenueBookingActivity extends AppCompatActivity {

    public static final String EXTRA_BOOKING_ID = "extra_booking_id";

    private static final String GENERAL_LABEL = "General (no specific event)";

    private TextInputLayout      tilTitle, tilDescription, tilDate, tilStartTime, tilEndTime, tilVenue, tilCapacity;
    private TextInputEditText    etTitle, etDescription, etDate, etStartTime, etEndTime, etVenue, etCapacity;
    private AutoCompleteTextView actvLinkedEvent;
    private SwitchMaterial       switchMultimedia;
    private MaterialButton       btnSubmit, btnCancel;

    private final List<String> eventIds    = new ArrayList<>();
    private final List<String> eventTitles = new ArrayList<>();

    private boolean editMode  = false;
    private String  bookingId = null;
    private long    selectedDateEpoch = 0L;
    private int     selectedStartMinutes = -1;
    private int     selectedEndMinutes = -1;

    private final FirestoreEventRepository repository = FirestoreEventRepository.getInstance();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.organiser_activity_create_venue_booking);

        bindViews();
        setupButtons();
        loadApprovedEvents();

        bookingId = getIntent().getStringExtra(EXTRA_BOOKING_ID);
        editMode  = bookingId != null;

        if (editMode) {
            loadBookingForEditing();
        }
    }

    private void bindViews() {
        tilTitle       = findViewById(R.id.tilTitle);
        tilDescription = findViewById(R.id.tilDescription);
        tilDate        = findViewById(R.id.tilDate);
        tilStartTime   = findViewById(R.id.tilStartTime);
        tilEndTime     = findViewById(R.id.tilEndTime);
        tilVenue       = findViewById(R.id.tilVenue);
        tilCapacity    = findViewById(R.id.tilCapacity);

        etTitle       = findViewById(R.id.etTitle);
        etDescription = findViewById(R.id.etDescription);
        etDate        = findViewById(R.id.etDate);
        etStartTime   = findViewById(R.id.etStartTime);
        etEndTime     = findViewById(R.id.etEndTime);
        etVenue       = findViewById(R.id.etVenue);
        etCapacity    = findViewById(R.id.etCapacity);

        actvLinkedEvent  = findViewById(R.id.actvLinkedEvent);
        switchMultimedia = findViewById(R.id.switchMultimedia);
        btnSubmit        = findViewById(R.id.btnSubmit);
        btnCancel        = findViewById(R.id.btnCancel);
    }

    private void setupButtons() {
        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        btnCancel.setOnClickListener(v -> finish());
        btnSubmit.setOnClickListener(v -> submitBooking());
        etDate.setOnClickListener(v -> showDatePicker());
        etStartTime.setOnClickListener(v -> showTimePicker(true));
        etEndTime.setOnClickListener(v -> showTimePicker(false));
        tilDate.setEndIconOnClickListener(v -> showDatePicker());
        tilStartTime.setEndIconOnClickListener(v -> showTimePicker(true));
        tilEndTime.setEndIconOnClickListener(v -> showTimePicker(false));
    }

    private void loadApprovedEvents() {
        repository.getAllEvents(new FirestoreEventRepository.OnEventsLoadedCallback() {
            @Override
            public void onSuccess(List<FirestoreEvent> events) {
                eventIds.clear();
                eventTitles.clear();
                eventIds.add("");
                eventTitles.add(GENERAL_LABEL);

                long now = System.currentTimeMillis();
                for (FirestoreEvent e : events) {
                    if ("APPROVED".equalsIgnoreCase(e.getStatus()) && e.getDateEpoch() > now) {
                        eventIds.add(e.getId());
                        eventTitles.add(e.getTitle() != null ? e.getTitle() : "Untitled Event");
                    }
                }

                ArrayAdapter<String> adapter = new ArrayAdapter<>(
                        CreateVenueBookingActivity.this,
                        R.layout.list_item_dropdown,
                        eventTitles);
                actvLinkedEvent.setAdapter(adapter);

                if (!editMode) {
                    actvLinkedEvent.setText(GENERAL_LABEL, false);
                }
            }

            @Override
            public void onFailure(String message) {
                eventIds.add("");
                eventTitles.add(GENERAL_LABEL);
                actvLinkedEvent.setText(GENERAL_LABEL, false);
            }
        });
    }

    private void loadBookingForEditing() {
        btnSubmit.setEnabled(false);
        btnSubmit.setText("Save Changes");

        repository.getVenueBookingById(bookingId,
                new FirestoreEventRepository.OnVenueBookingLoadedCallback() {
                    @Override public void onSuccess(FirestoreVenueBooking booking) {
                        prefillForm(booking);
                        btnSubmit.setEnabled(true);
                    }
                    @Override public void onFailure(String message) {
                        Toast.makeText(CreateVenueBookingActivity.this,
                                "Failed to load booking.", Toast.LENGTH_SHORT).show();
                        finish();
                    }
                });
    }

    private void prefillForm(FirestoreVenueBooking b) {
        etTitle.setText(b.getTitle());
        etDescription.setText(b.getDescription());
        selectedDateEpoch = b.getBookingDateEpoch();
        selectedStartMinutes = b.getStartTimeMinutes();
        selectedEndMinutes = b.getEndTimeMinutes();
        etDate.setText(b.getFormattedBookingDate());
        etStartTime.setText(formatMinutes(selectedStartMinutes));
        etEndTime.setText(formatMinutes(selectedEndMinutes));
        etVenue.setText(b.getRequestedVenue());
        etCapacity.setText(String.valueOf(b.getRequestedCapacity()));
        switchMultimedia.setChecked(b.isMultimediaRequired());

        actvLinkedEvent.post(() -> {
            if (b.hasLinkedEvent()) {
                int idx = eventIds.indexOf(b.getLinkedEventId());
                if (idx >= 0) {
                    actvLinkedEvent.setText(eventTitles.get(idx), false);
                } else {
                    actvLinkedEvent.setText(
                            b.getLinkedEventTitle() != null ? b.getLinkedEventTitle() : GENERAL_LABEL,
                            false);
                }
            } else {
                actvLinkedEvent.setText(GENERAL_LABEL, false);
            }
        });
    }

    private void submitBooking() {
        if (!validateForm()) return;

        btnSubmit.setEnabled(false);

        int capacity = 0;
        try { capacity = Integer.parseInt(getText(etCapacity)); } catch (NumberFormatException ignored) {}

        String selectedTitle = actvLinkedEvent.getText() != null
                ? actvLinkedEvent.getText().toString().trim() : "";
        int idx = eventTitles.indexOf(selectedTitle);
        String linkedEventId    = (idx > 0) ? eventIds.get(idx) : "";
        String linkedEventTitle = (idx > 0) ? eventTitles.get(idx) : "General";

        OrganiserSession session = OrganiserSession.getInstance();

        Map<String, Object> data = new HashMap<>();
        data.put("title",              getText(etTitle));
        data.put("description",        getText(etDescription));
        data.put("bookingDateEpoch",   selectedDateEpoch);
        data.put("startTimeMinutes",   selectedStartMinutes);
        data.put("endTimeMinutes",     selectedEndMinutes);
        data.put("requestedVenue",     getText(etVenue));
        data.put("requestedCapacity",  capacity);
        data.put("linkedEventId",      linkedEventId);
        data.put("linkedEventTitle",   linkedEventTitle);
        data.put("multimediaRequired", switchMultimedia.isChecked());
        data.put("organiserUid",       session.getUid());
        data.put("organiserEmail",     session.getEmail());
        data.put("organiserName",      session.getUsername());
        data.put("department",         session.getDepartment());
        if (session.isDelegateMode()) {
            data.put("delegateStudentUid",  session.getDelegateStudentUid());
            data.put("delegateStudentName", session.getDelegateStudentName());
        }

        if (editMode) {
            data.put("status", "PENDING");
            repository.updateVenueBooking(bookingId, data,
                    new FirestoreEventRepository.OnWriteCallback() {
                        @Override public void onSuccess(String id) {
                            Toast.makeText(CreateVenueBookingActivity.this,
                                    "Venue booking updated.", Toast.LENGTH_SHORT).show();
                            finish();
                        }
                        @Override public void onFailure(String message) {
                            btnSubmit.setEnabled(true);
                            Toast.makeText(CreateVenueBookingActivity.this,
                                    "Failed to update: " + message, Toast.LENGTH_LONG).show();
                        }
                    });
        } else {
            data.put("status",    "PENDING");
            data.put("createdAt", System.currentTimeMillis());
            repository.createVenueBooking(data,
                    new FirestoreEventRepository.OnWriteCallback() {
                        @Override public void onSuccess(String id) {
                            Toast.makeText(CreateVenueBookingActivity.this,
                                    "Venue booking submitted for approval!", Toast.LENGTH_SHORT).show();
                            finish();
                        }
                        @Override public void onFailure(String message) {
                            btnSubmit.setEnabled(true);
                            Toast.makeText(CreateVenueBookingActivity.this,
                                    "Failed to submit: " + message, Toast.LENGTH_LONG).show();
                        }
                    });
        }
    }

    private boolean validateForm() {
        boolean valid = true;

        if (TextUtils.isEmpty(getText(etTitle))) {
            tilTitle.setError("Title is required");
            valid = false;
        } else { tilTitle.setError(null); }

        if (TextUtils.isEmpty(getText(etVenue))) {
            tilVenue.setError("Venue is required");
            valid = false;
        } else { tilVenue.setError(null); }

        if (selectedDateEpoch <= 0) {
            tilDate.setError("Date is required");
            valid = false;
        } else { tilDate.setError(null); }

        if (selectedStartMinutes < 0) {
            tilStartTime.setError("Start time is required");
            valid = false;
        } else { tilStartTime.setError(null); }

        if (selectedEndMinutes < 0) {
            tilEndTime.setError("End time is required");
            valid = false;
        } else if (selectedStartMinutes >= 0 && selectedEndMinutes <= selectedStartMinutes) {
            tilEndTime.setError("End time must be after start time");
            valid = false;
        } else { tilEndTime.setError(null); }

        String capStr = getText(etCapacity);
        if (TextUtils.isEmpty(capStr)) {
            tilCapacity.setError("Capacity is required");
            valid = false;
        } else {
            try {
                int cap = Integer.parseInt(capStr);
                if (cap <= 0) {
                    tilCapacity.setError("Capacity must be greater than 0");
                    valid = false;
                } else { tilCapacity.setError(null); }
            } catch (NumberFormatException e) {
                tilCapacity.setError("Enter a valid number");
                valid = false;
            }
        }

        return valid;
    }

    private String getText(TextInputEditText et) {
        return et.getText() != null ? et.getText().toString().trim() : "";
    }

private void showDatePicker() {
        Calendar calendar = Calendar.getInstance();
        if (selectedDateEpoch > 0) {
            calendar.setTimeInMillis(selectedDateEpoch);
        }

        DatePickerDialog dialog = new DatePickerDialog(
                this,
                R.style.CustomDatePickerTheme, // <--- ADD YOUR CUSTOM THEME HERE
                (view, year, month, dayOfMonth) -> {
                    Calendar picked = Calendar.getInstance();
                    picked.set(Calendar.YEAR, year);
                    picked.set(Calendar.MONTH, month);
                    picked.set(Calendar.DAY_OF_MONTH, dayOfMonth);
                    picked.set(Calendar.HOUR_OF_DAY, 0);
                    picked.set(Calendar.MINUTE, 0);
                    picked.set(Calendar.SECOND, 0);
                    picked.set(Calendar.MILLISECOND, 0);
                    selectedDateEpoch = picked.getTimeInMillis();
                    etDate.setText(formatDateEpoch(selectedDateEpoch));
                    tilDate.setError(null);
                },
                calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH),
                calendar.get(Calendar.DAY_OF_MONTH)
        );
        dialog.show();
    }


    private void showTimePicker(boolean isStartTime) {
        int initialMinutes = isStartTime ? selectedStartMinutes : selectedEndMinutes;
        int initialHour = initialMinutes >= 0 ? initialMinutes / 60 : 9;
        int initialMinute = initialMinutes >= 0 ? initialMinutes % 60 : 0;

        TimePickerDialog dialog = new TimePickerDialog(
                this,
                (view, hourOfDay, minute) -> {
                    int totalMinutes = (hourOfDay * 60) + minute;
                    if (isStartTime) {
                        selectedStartMinutes = totalMinutes;
                        etStartTime.setText(formatMinutes(totalMinutes));
                        tilStartTime.setError(null);
                    } else {
                        selectedEndMinutes = totalMinutes;
                        etEndTime.setText(formatMinutes(totalMinutes));
                        tilEndTime.setError(null);
                    }
                },
                initialHour,
                initialMinute,
                false
        );
        dialog.show();
    }

    private String formatDateEpoch(long dateEpoch) {
        FirestoreVenueBooking booking = new FirestoreVenueBooking();
        booking.setBookingDateEpoch(dateEpoch);
        return booking.getFormattedBookingDate();
    }

    private String formatMinutes(int totalMinutes) {
        if (totalMinutes < 0) return "";
        int hour = totalMinutes / 60;
        int minute = totalMinutes % 60;
        int displayHour = hour % 12 == 0 ? 12 : hour % 12;
        String amPm = hour < 12 ? "AM" : "PM";
        return String.format(java.util.Locale.getDefault(), "%d:%02d %s", displayHour, minute, amPm);
    }
}
