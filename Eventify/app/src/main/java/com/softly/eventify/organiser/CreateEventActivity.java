package com.softly.eventify.organiser;

import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.os.Bundle;
import android.text.TextUtils;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.softly.eventify.R;
import com.softly.eventify.model.Event;
import com.softly.eventify.model.Organiser;
import com.softly.eventify.model.enums.Category;
import com.softly.eventify.model.enums.Department;
import com.softly.eventify.service.EventService;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Calendar;

public class CreateEventActivity extends AppCompatActivity {

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("hh:mm a");

    // Views
    private TextInputLayout tilEventTitle, tilDescription, tilDate, tilTime,
            tilVenue, tilCapacity, tilImageUrl, tilPocEmail;
    private TextInputEditText etEventTitle, etDescription, etDate, etTime,
            etVenue, etCapacity, etImageUrl, etPocEmail;
    private AutoCompleteTextView actvCategory, actvDepartment,
            actvFirstReminder, actvSecondReminder;

    // State
    private int selectedYear, selectedMonth, selectedDay;
    private int selectedHour, selectedMinute;
    private boolean dateSet = false;
    private boolean timeSet = false;

    private final EventService eventService = new EventService();

    // TODO: Replace with actual authenticated organiser once login is implemented.
    private final Organiser currentOrganiser = new Organiser(
            "organiser@lums.edu.pk",
            "Demo Organiser",
            "placeholder",
            Department.CCA
    );

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.organiser_activity_create_event);

        bindViews();
        setupDropdowns();
        setupDateTimePickers();
        setupButtons();
    }

    private void bindViews() {
        tilEventTitle    = findViewById(R.id.tilEventTitle);
        tilDescription   = findViewById(R.id.tilDescription);
        tilDate          = findViewById(R.id.tilDate);
        tilTime          = findViewById(R.id.tilTime);
        tilVenue         = findViewById(R.id.tilVenue);
        tilCapacity      = findViewById(R.id.tilCapacity);
        tilImageUrl      = findViewById(R.id.tilImageUrl);
        tilPocEmail      = findViewById(R.id.tilPocEmail);

        etEventTitle     = findViewById(R.id.etEventTitle);
        etDescription    = findViewById(R.id.etDescription);
        etDate           = findViewById(R.id.etDate);
        etTime           = findViewById(R.id.etTime);
        etVenue          = findViewById(R.id.etVenue);
        etCapacity       = findViewById(R.id.etCapacity);
        etImageUrl       = findViewById(R.id.etImageUrl);
        etPocEmail       = findViewById(R.id.etPocEmail);

        actvCategory      = findViewById(R.id.actvCategory);
        actvDepartment    = findViewById(R.id.actvDepartment);
        actvFirstReminder = findViewById(R.id.actvFirstReminder);
        actvSecondReminder = findViewById(R.id.actvSecondReminder);
    }

    private void setupDropdowns() {
        String[] categories = getResources().getStringArray(R.array.categories);
        String[] departments = getResources().getStringArray(R.array.departments);
        String[] reminders   = getResources().getStringArray(R.array.reminder_options);

        actvCategory.setAdapter(
                new ArrayAdapter<>(this, R.layout.list_item_dropdown, categories));
        actvDepartment.setAdapter(
                new ArrayAdapter<>(this, R.layout.list_item_dropdown, departments));
        actvFirstReminder.setAdapter(
                new ArrayAdapter<>(this, R.layout.list_item_dropdown, reminders));
        actvSecondReminder.setAdapter(
                new ArrayAdapter<>(this, R.layout.list_item_dropdown, reminders));
    }

    private void setupDateTimePickers() {
        etDate.setOnClickListener(v -> showDatePicker());
        etTime.setOnClickListener(v -> showTimePicker());
        // Also trigger via the TextInputLayout's start icon click area
        tilDate.setStartIconOnClickListener(v -> showDatePicker());
        tilTime.setStartIconOnClickListener(v -> showTimePicker());
    }

    private void showDatePicker() {
        Calendar cal = Calendar.getInstance();
        int year  = dateSet ? selectedYear  : cal.get(Calendar.YEAR);
        int month = dateSet ? selectedMonth : cal.get(Calendar.MONTH);
        int day   = dateSet ? selectedDay   : cal.get(Calendar.DAY_OF_MONTH);

        new DatePickerDialog(this, (view, y, m, d) -> {
            selectedYear = y;
            selectedMonth = m;
            selectedDay = d;
            dateSet = true;
            etDate.setText(String.format("%02d/%02d/%04d", d, m + 1, y));
            tilDate.setError(null);
        }, year, month, day).show();
    }

    private void showTimePicker() {
        Calendar cal = Calendar.getInstance();
        int hour   = timeSet ? selectedHour   : cal.get(Calendar.HOUR_OF_DAY);
        int minute = timeSet ? selectedMinute : cal.get(Calendar.MINUTE);

        new TimePickerDialog(this, (view, h, m) -> {
            selectedHour = h;
            selectedMinute = m;
            timeSet = true;
            // Format as 12-hour with AM/PM
            String amPm = h >= 12 ? "PM" : "AM";
            int displayHour = h % 12 == 0 ? 12 : h % 12;
            etTime.setText(String.format("%02d:%02d %s", displayHour, m, amPm));
            tilTime.setError(null);
        }, hour, minute, false).show();
    }

    private void setupButtons() {
        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        findViewById(R.id.btnCancel).setOnClickListener(v -> finish());
        findViewById(R.id.btnSubmit).setOnClickListener(v -> submitEvent());
    }

    private void submitEvent() {
        if (!validateForm()) return;

        LocalDateTime eventDateTime = buildEventDateTime();
        LocalDateTime firstReminder  = computeReminder(eventDateTime, actvFirstReminder.getText().toString());
        LocalDateTime secondReminder = computeReminder(eventDateTime, actvSecondReminder.getText().toString());

        Category category   = categoryFromDisplay(actvCategory.getText().toString());
        Department department = departmentFromDisplay(actvDepartment.getText().toString());

        String imageUrl = getText(etImageUrl);

        try {
            Event event = eventService.createEvent(
                    getText(etEventTitle),
                    getText(etDescription),
                    eventDateTime,
                    getText(etVenue),
                    Integer.parseInt(getText(etCapacity)),
                    category,
                    department,
                    currentOrganiser,
                    getText(etPocEmail),
                    imageUrl.isEmpty() ? null : imageUrl,
                    firstReminder,
                    secondReminder
            );

            Toast.makeText(this,
                    "Event submitted for approval!", Toast.LENGTH_LONG).show();
            finish();

        } catch (IllegalArgumentException e) {
            Toast.makeText(this, e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private boolean validateForm() {
        boolean valid = true;

        if (TextUtils.isEmpty(getText(etEventTitle))) {
            tilEventTitle.setError("Event title is required");
            valid = false;
        } else { tilEventTitle.setError(null); }

        if (TextUtils.isEmpty(getText(etDescription))) {
            tilDescription.setError("Description is required");
            valid = false;
        } else { tilDescription.setError(null); }

        if (!dateSet) {
            tilDate.setError("Please select a date");
            valid = false;
        } else { tilDate.setError(null); }

        if (!timeSet) {
            tilTime.setError("Please select a time");
            valid = false;
        } else { tilTime.setError(null); }

        if (TextUtils.isEmpty(getText(etVenue))) {
            tilVenue.setError("Venue is required");
            valid = false;
        } else { tilVenue.setError(null); }

        String capacityStr = getText(etCapacity);
        if (TextUtils.isEmpty(capacityStr)) {
            tilCapacity.setError("Capacity is required");
            valid = false;
        } else if (Integer.parseInt(capacityStr) <= 0) {
            tilCapacity.setError("Capacity must be greater than 0");
            valid = false;
        } else { tilCapacity.setError(null); }

        if (TextUtils.isEmpty(actvCategory.getText())) {
            tilCategory().setError("Please select a category");
            valid = false;
        } else { tilCategory().setError(null); }

        if (TextUtils.isEmpty(actvDepartment.getText())) {
            tilDepartment().setError("Please select a department");
            valid = false;
        } else { tilDepartment().setError(null); }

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

    private LocalDateTime buildEventDateTime() {
        return LocalDateTime.of(
                selectedYear, selectedMonth + 1, selectedDay,
                selectedHour, selectedMinute
        );
    }

    /**
     * Computes an absolute LocalDateTime from an event date and a relative reminder string.
     * Returns null if no reminder is selected.
     */
    private LocalDateTime computeReminder(LocalDateTime eventDate, String option) {
        if (option == null) return null;
        switch (option) {
            case "Day of event":       return eventDate.toLocalDate().atTime(8, 0);
            case "1 day before":       return eventDate.minusDays(1);
            case "2 days before":      return eventDate.minusDays(2);
            case "3 days before":      return eventDate.minusDays(3);
            case "1 week before":      return eventDate.minusWeeks(1);
            default:                   return null;
        }
    }

    private Category categoryFromDisplay(String display) {
        switch (display) {
            case "Technology":          return Category.TECHNOLOGY;
            case "Arts & Culture":      return Category.ARTS_AND_CULTURE;
            case "Career Development":  return Category.CAREER_DEVELOPMENT;
            case "Social Impact":       return Category.SOCIAL_IMPACT;
            case "Business":            return Category.BUSINESS;
            case "Sports":              return Category.SPORTS;
            default:                    return Category.ACADEMIC;
        }
    }

    private Department departmentFromDisplay(String display) {
        switch (display) {
            case "CES": return Department.CES;
            case "CSO": return Department.CSO;
            default:    return Department.CCA;
        }
    }

    // Small helpers to avoid clutter
    private String getText(TextInputEditText et) {
        return et.getText() != null ? et.getText().toString().trim() : "";
    }

    private TextInputLayout tilCategory() {
        return findViewById(R.id.tilCategory);
    }

    private TextInputLayout tilDepartment() {
        return findViewById(R.id.tilDepartment);
    }
}
