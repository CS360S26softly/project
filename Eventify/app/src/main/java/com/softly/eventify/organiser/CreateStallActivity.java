package com.softly.eventify.organiser;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.datepicker.MaterialDatePicker;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.google.android.material.timepicker.MaterialTimePicker;
import com.google.android.material.timepicker.TimeFormat;
import com.softly.eventify.R;
import com.softly.eventify.service.FirestoreStallRepository;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Calendar;
import java.util.HashMap;
import java.util.Map;

/**
 * Organiser activity for submitting a new stall request.
 * Consistent UI with CreateEventActivity: same header, same field styles, same button styles.
 */
public class CreateStallActivity extends AppCompatActivity {

    // ── Views ─────────────────────────────────────────────────────────────────

    private TextInputLayout   tilStallName, tilDescription,
                               tilDate, tilStartTime, tilEndTime, tilVenue, tilPocEmail;
    private TextInputEditText etStallName, etDescription,
                               etDate, etStartTime, etEndTime, etVenue, etPocEmail;
    private MaterialButton    btnSubmit;

    // ── State ─────────────────────────────────────────────────────────────────

    private int  selectedYear, selectedMonth, selectedDay;
    private int  selectedStartHour, selectedStartMinute;
    private int  selectedEndHour, selectedEndMinute;
    private boolean dateSet      = false;
    private boolean startTimeSet = false;
    private boolean endTimeSet   = false;

    private final FirestoreStallRepository repository = FirestoreStallRepository.getInstance();

    // ── Lifecycle ─────────────────────────────────────────────────────────────

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.organiser_activity_create_stall);

        bindViews();
        setupDateTimePickers();
        setupButtons();
    }

    // ── View binding ──────────────────────────────────────────────────────────

    private void bindViews() {
        tilStallName        = findViewById(R.id.tilStallName);
        tilDescription      = findViewById(R.id.tilDescription);
        tilDate             = findViewById(R.id.tilDate);
        tilStartTime        = findViewById(R.id.tilStartTime);
        tilEndTime          = findViewById(R.id.tilEndTime);
        tilVenue            = findViewById(R.id.tilVenue);
        tilPocEmail         = findViewById(R.id.tilPocEmail);

        etStallName         = findViewById(R.id.etStallName);
        etDescription       = findViewById(R.id.etDescription);
        etDate              = findViewById(R.id.etDate);
        etStartTime         = findViewById(R.id.etStartTime);
        etEndTime           = findViewById(R.id.etEndTime);
        etVenue             = findViewById(R.id.etVenue);
        etPocEmail          = findViewById(R.id.etPocEmail);

        btnSubmit           = findViewById(R.id.btnSubmit);
    }

    private void setupDateTimePickers() {
        etDate.setOnClickListener(v -> showDatePicker());
        tilDate.setStartIconOnClickListener(v -> showDatePicker());

        etStartTime.setOnClickListener(v -> showStartTimePicker());
        tilStartTime.setStartIconOnClickListener(v -> showStartTimePicker());

        etEndTime.setOnClickListener(v -> showEndTimePicker());
        tilEndTime.setStartIconOnClickListener(v -> showEndTimePicker());
    }

    private void setupButtons() {
        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        findViewById(R.id.btnCancel).setOnClickListener(v -> finish());
        findViewById(R.id.btnNotifications).setOnClickListener(v ->
                startActivity(new Intent(this, OrganiserNotificationsActivity.class)));
        btnSubmit.setOnClickListener(v -> submitStall());
    }

    // ── Date / time pickers ───────────────────────────────────────────────────

    private void showDatePicker() {
        if (getSupportFragmentManager().findFragmentByTag("STALL_DATE_PICKER") != null) return;

        long currentSelection = MaterialDatePicker.todayInUtcMilliseconds();
        if (dateSet) {
            Calendar cal = Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC"));
            cal.set(selectedYear, selectedMonth, selectedDay, 0, 0, 0);
            cal.set(Calendar.MILLISECOND, 0);
            currentSelection = cal.getTimeInMillis();
        }

        MaterialDatePicker<Long> datePicker = MaterialDatePicker.Builder.datePicker()
                .setTitleText("Select Stall Date")
                .setSelection(currentSelection)
                .setTheme(R.style.CustomDatePickerTheme)
                .build();

        datePicker.addOnPositiveButtonClickListener(selection -> {
            Calendar cal = Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC"));
            cal.setTimeInMillis(selection);
            selectedYear  = cal.get(Calendar.YEAR);
            selectedMonth = cal.get(Calendar.MONTH);
            selectedDay   = cal.get(Calendar.DAY_OF_MONTH);
            dateSet = true;
            etDate.setText(String.format("%02d/%02d/%04d", selectedDay, selectedMonth + 1, selectedYear));
            tilDate.setError(null);
        });

        datePicker.show(getSupportFragmentManager(), "STALL_DATE_PICKER");
    }

    private void showStartTimePicker() {
        if (getSupportFragmentManager().findFragmentByTag("STALL_START_TIME") != null) return;

        Calendar cal = Calendar.getInstance();
        int hour   = startTimeSet ? selectedStartHour   : cal.get(Calendar.HOUR_OF_DAY);
        int minute = startTimeSet ? selectedStartMinute : cal.get(Calendar.MINUTE);

        MaterialTimePicker picker = new MaterialTimePicker.Builder()
                .setTimeFormat(TimeFormat.CLOCK_12H)
                .setHour(hour)
                .setMinute(minute)
                .setTitleText("Select Start Time")
                .setTheme(R.style.CustomTimePickerTheme)
                .build();

        picker.addOnPositiveButtonClickListener(v -> {
            selectedStartHour   = picker.getHour();
            selectedStartMinute = picker.getMinute();
            startTimeSet = true;
            etStartTime.setText(formatTimeDisplay(selectedStartHour, selectedStartMinute));
            tilStartTime.setError(null);
        });

        picker.show(getSupportFragmentManager(), "STALL_START_TIME");
    }

    private void showEndTimePicker() {
        if (getSupportFragmentManager().findFragmentByTag("STALL_END_TIME") != null) return;

        Calendar cal = Calendar.getInstance();
        int hour   = endTimeSet ? selectedEndHour   : cal.get(Calendar.HOUR_OF_DAY);
        int minute = endTimeSet ? selectedEndMinute : cal.get(Calendar.MINUTE);

        MaterialTimePicker picker = new MaterialTimePicker.Builder()
                .setTimeFormat(TimeFormat.CLOCK_12H)
                .setHour(hour)
                .setMinute(minute)
                .setTitleText("Select End Time")
                .setTheme(R.style.CustomTimePickerTheme)
                .build();

        picker.addOnPositiveButtonClickListener(v -> {
            selectedEndHour   = picker.getHour();
            selectedEndMinute = picker.getMinute();
            endTimeSet = true;
            etEndTime.setText(formatTimeDisplay(selectedEndHour, selectedEndMinute));
            tilEndTime.setError(null);
        });

        picker.show(getSupportFragmentManager(), "STALL_END_TIME");
    }

    // ── Form submission ───────────────────────────────────────────────────────

    private void submitStall() {
        if (!validateForm()) return;

        btnSubmit.setEnabled(false);

        // Epoch at midnight (local) for the selected date — used for "is this today?" queries
        LocalDate date    = LocalDate.of(selectedYear, selectedMonth + 1, selectedDay);
        long      dateEpoch = date.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli();

        String startTime24 = String.format("%02d:%02d", selectedStartHour, selectedStartMinute);
        String endTime24   = String.format("%02d:%02d", selectedEndHour, selectedEndMinute);

        OrganiserSession session = OrganiserSession.getInstance();

        Map<String, Object> data = new HashMap<>();
        data.put("stallName",            getText(etStallName));
        data.put("description",          getText(etDescription));
        data.put("dateEpoch",            dateEpoch);
        data.put("startTime",            startTime24);
        data.put("endTime",              endTime24);
        data.put("venue",                getText(etVenue));
        data.put("pointOfContactEmail",  getText(etPocEmail));
        data.put("organiserUid",         session.getUid());
        data.put("organiserEmail",       session.getEmail());
        data.put("organiserName",        session.getUsername());
        data.put("department",           session.getDepartment());
        data.put("status",               "PENDING");
        data.put("createdAt",            System.currentTimeMillis());
        if (session.isDelegateMode()) {
            data.put("delegateStudentUid",  session.getDelegateStudentUid());
            data.put("delegateStudentName", session.getDelegateStudentName());
        }

        repository.createStall(data, new FirestoreStallRepository.OnWriteCallback() {
            @Override
            public void onSuccess(String documentId) {
                Toast.makeText(CreateStallActivity.this,
                        "Stall request submitted for approval!", Toast.LENGTH_SHORT).show();
                finish();
            }

            @Override
            public void onFailure(String message) {
                btnSubmit.setEnabled(true);
                Toast.makeText(CreateStallActivity.this,
                        "Failed to submit stall: " + message, Toast.LENGTH_LONG).show();
            }
        });
    }

    // ── Validation ────────────────────────────────────────────────────────────

    private boolean validateForm() {
        boolean valid = true;

        if (TextUtils.isEmpty(getText(etStallName))) {
            tilStallName.setError("Title is required");
            valid = false;
        } else { tilStallName.setError(null); }

        if (TextUtils.isEmpty(getText(etDescription))) {
            tilDescription.setError("Description is required");
            valid = false;
        } else { tilDescription.setError(null); }

        if (!dateSet) {
            tilDate.setError("Please select a date");
            valid = false;
        } else { tilDate.setError(null); }

        if (!startTimeSet) {
            tilStartTime.setError("Please select a start time");
            valid = false;
        } else { tilStartTime.setError(null); }

        if (!endTimeSet) {
            tilEndTime.setError("Please select an end time");
            valid = false;
        } else { tilEndTime.setError(null); }

        if (startTimeSet && endTimeSet) {
            int startMins = selectedStartHour * 60 + selectedStartMinute;
            int endMins   = selectedEndHour   * 60 + selectedEndMinute;
            if (endMins <= startMins) {
                tilEndTime.setError("End time must be after start time");
                valid = false;
            } else { tilEndTime.setError(null); }
        }

        if (TextUtils.isEmpty(getText(etVenue))) {
            tilVenue.setError("Venue is required");
            valid = false;
        } else { tilVenue.setError(null); }

        String email = getText(etPocEmail);
        if (TextUtils.isEmpty(email)) {
            tilPocEmail.setError("Contact email is required");
            valid = false;
        } else if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            tilPocEmail.setError("Enter a valid email address");
            valid = false;
        } else { tilPocEmail.setError(null); }

        return valid;
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private String formatTimeDisplay(int hour, int minute) {
        String amPm = hour >= 12 ? "PM" : "AM";
        int h12 = hour % 12 == 0 ? 12 : hour % 12;
        return String.format("%02d:%02d %s", h12, minute, amPm);
    }

    private String getText(TextInputEditText et) {
        return et.getText() != null ? et.getText().toString().trim() : "";
    }
}
