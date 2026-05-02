package com.softly.eventify.organiser;

import android.net.Uri;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.bumptech.glide.Glide;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.datepicker.MaterialDatePicker;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.google.android.material.timepicker.MaterialTimePicker;
import com.google.android.material.timepicker.TimeFormat;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;
import com.softly.eventify.R;
import com.softly.eventify.model.FirestoreEvent;
import com.softly.eventify.service.FirestoreEventRepository;

import java.time.LocalDateTime;
import java.util.Calendar;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Organiser activity for creating new events with date/time pickers, image upload, and Firestore persistence.
 */
public class CreateEventActivity extends AppCompatActivity {

    public static final String EXTRA_EVENT_ID = "extra_event_id";

    // ── Views ─────────────────────────────────────────────────────────────────

    private TextInputLayout   tilEventTitle, tilDescription, tilDate, tilTime,
                               tilEndDate, tilEndTime, tilVenue, tilCapacity, tilPocEmail;
    private TextInputEditText etEventTitle, etDescription, etDate, etTime,
                               etEndDate, etEndTime, etVenue, etCapacity, etPocEmail;
    private AutoCompleteTextView actvCategory, actvDepartment,
                                  actvFirstReminder, actvSecondReminder;
    private MaterialButton btnSubmit, btnChooseImage, btnRemoveImage;
    private ImageView      ivEventImagePreview;
    private TextView       tvUploadStatus;

    // ── Image state ───────────────────────────────────────────────────────────

    private Uri    selectedImageUri  = null;   // URI of newly picked image (not yet uploaded)
    private String pendingImageUrl   = null;   // existing or freshly uploaded download URL

    // ── Activity result launcher ──────────────────────────────────────────────

    private ActivityResultLauncher<String> imagePickerLauncher;

    // ── State ─────────────────────────────────────────────────────────────────

    private int  selectedYear, selectedMonth, selectedDay;
    private int  selectedHour, selectedMinute;
    private boolean dateSet = false;
    private boolean timeSet = false;

    private int  endYear, endMonth, endDay;
    private int  endHour, endMinute;
    private boolean endDateSet = false;
    private boolean endTimeSet = false;

    private boolean editMode  = false;
    private String  eventId   = null;

    private String originalVenue    = null;
    private long   originalDateEpoch = 0;
    private String originalStatus   = "PENDING";

    private final FirestoreEventRepository repository = FirestoreEventRepository.getInstance();

    // ── Lifecycle ─────────────────────────────────────────────────────────────

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        imagePickerLauncher = registerForActivityResult(
                new ActivityResultContracts.GetContent(),
                uri -> {
                    if (uri != null) {
                        selectedImageUri = uri;
                        Glide.with(this).load(uri).centerCrop().into(ivEventImagePreview);
                        btnRemoveImage.setVisibility(View.VISIBLE);
                        tvUploadStatus.setVisibility(View.GONE);
                    }
                }
        );

        setContentView(R.layout.organiser_activity_create_event);

        bindViews();
        setupDropdowns();
        setupDateTimePickers();
        setupButtons();

        eventId  = getIntent().getStringExtra(EXTRA_EVENT_ID);
        editMode = eventId != null;

        if (editMode) {
            loadEventForEditing();
        }
    }

    // ── View binding ──────────────────────────────────────────────────────────

    private void bindViews() {
        tilEventTitle    = findViewById(R.id.tilEventTitle);
        tilDescription   = findViewById(R.id.tilDescription);
        tilDate          = findViewById(R.id.tilDate);
        tilTime          = findViewById(R.id.tilTime);
        tilEndDate       = findViewById(R.id.tilEndDate);
        tilEndTime       = findViewById(R.id.tilEndTime);
        tilVenue         = findViewById(R.id.tilVenue);
        tilCapacity      = findViewById(R.id.tilCapacity);
        tilPocEmail      = findViewById(R.id.tilPocEmail);

        etEventTitle     = findViewById(R.id.etEventTitle);
        etDescription    = findViewById(R.id.etDescription);
        etDate           = findViewById(R.id.etDate);
        etTime           = findViewById(R.id.etTime);
        etEndDate        = findViewById(R.id.etEndDate);
        etEndTime        = findViewById(R.id.etEndTime);
        etVenue          = findViewById(R.id.etVenue);
        etCapacity       = findViewById(R.id.etCapacity);
        etPocEmail       = findViewById(R.id.etPocEmail);

        actvCategory       = findViewById(R.id.actvCategory);
        actvDepartment     = findViewById(R.id.actvDepartment);
        actvFirstReminder  = findViewById(R.id.actvFirstReminder);
        actvSecondReminder = findViewById(R.id.actvSecondReminder);

        btnSubmit        = findViewById(R.id.btnSubmit);
        btnChooseImage   = findViewById(R.id.btnChooseImage);
        btnRemoveImage   = findViewById(R.id.btnRemoveImage);
        ivEventImagePreview = findViewById(R.id.ivEventImagePreview);
        tvUploadStatus   = findViewById(R.id.tvUploadStatus);
    }

    private void setupDropdowns() {
        String[] categories  = getResources().getStringArray(R.array.categories);
        String[] departments = getResources().getStringArray(R.array.departments);
        String[] reminders   = getResources().getStringArray(R.array.reminder_options);
        actvCategory.setAdapter(new ArrayAdapter<>(this, R.layout.list_item_dropdown, categories));
        actvDepartment.setAdapter(new ArrayAdapter<>(this, R.layout.list_item_dropdown, departments));
        actvFirstReminder.setAdapter(new ArrayAdapter<>(this, R.layout.list_item_dropdown, reminders));
        actvSecondReminder.setAdapter(new ArrayAdapter<>(this, R.layout.list_item_dropdown, reminders));
    }

    private void setupDateTimePickers() {
        etDate.setOnClickListener(v -> showDatePicker());
        etTime.setOnClickListener(v -> showTimePicker());
        tilDate.setStartIconOnClickListener(v -> showDatePicker());
        tilTime.setStartIconOnClickListener(v -> showTimePicker());
        etEndDate.setOnClickListener(v -> showEndDatePicker());
        etEndTime.setOnClickListener(v -> showEndTimePicker());
        tilEndDate.setStartIconOnClickListener(v -> showEndDatePicker());
        tilEndTime.setStartIconOnClickListener(v -> showEndTimePicker());
    }

    private void setupButtons() {
        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        findViewById(R.id.btnCancel).setOnClickListener(v -> finish());
        btnSubmit.setOnClickListener(v -> submitEvent());
        btnChooseImage.setOnClickListener(v -> imagePickerLauncher.launch("image/*"));
        btnRemoveImage.setOnClickListener(v -> clearImage());
    }

    private void clearImage() {
        selectedImageUri = null;
        pendingImageUrl  = null;
        ivEventImagePreview.setImageDrawable(null);
        ivEventImagePreview.setBackground(getDrawable(R.drawable.bg_image_picker));
        btnRemoveImage.setVisibility(View.GONE);
        tvUploadStatus.setVisibility(View.GONE);
    }

    // ── Edit-mode: load existing event ────────────────────────────────────────

    private void loadEventForEditing() {
        btnSubmit.setEnabled(false);
        btnSubmit.setText("Save Changes");

        repository.getEventById(eventId, new FirestoreEventRepository.OnEventLoadedCallback() {
            @Override
            public void onSuccess(FirestoreEvent event) {
                prefillForm(event);
                btnSubmit.setEnabled(true);
            }

            @Override
            public void onFailure(String message) {
                Toast.makeText(CreateEventActivity.this,
                        "Failed to load event: " + message, Toast.LENGTH_LONG).show();
                finish();
            }
        });
    }

    private void prefillForm(FirestoreEvent event) {
        etEventTitle.setText(event.getTitle());
        etDescription.setText(event.getDescription());
        etVenue.setText(event.getVenue());
        etPocEmail.setText(event.getPointOfContactEmail());
        if (event.getCapacity() > 0) {
            etCapacity.setText(String.valueOf(event.getCapacity()));
        }

        // Load existing event image
        String existingUrl = event.getImageUrl();
        if (existingUrl != null && !existingUrl.isEmpty()) {
            pendingImageUrl = existingUrl;
            Glide.with(this)
                    .load(existingUrl)
                    .centerCrop()
                    .placeholder(R.drawable.bg_image_picker)
                    .into(ivEventImagePreview);
            btnRemoveImage.setVisibility(View.VISIBLE);
        }

        if (event.getCategory() != null) {
            actvCategory.setText(categoryToDisplay(event.getCategory()), false);
        }
        if (event.getDepartment() != null) {
            actvDepartment.setText(event.getDepartment(), false);
        }

        if (event.getDateEpoch() > 0) {
            LocalDateTime dt = FirestoreEvent.fromEpochMillis(event.getDateEpoch());
            selectedYear   = dt.getYear();
            selectedMonth  = dt.getMonthValue() - 1;
            selectedDay    = dt.getDayOfMonth();
            selectedHour   = dt.getHour();
            selectedMinute = dt.getMinute();
            dateSet = true;
            timeSet = true;
            etDate.setText(String.format("%02d/%02d/%04d", selectedDay, selectedMonth + 1, selectedYear));
            String amPm = selectedHour >= 12 ? "PM" : "AM";
            int displayHour = selectedHour % 12 == 0 ? 12 : selectedHour % 12;
            etTime.setText(String.format("%02d:%02d %s", displayHour, selectedMinute, amPm));
        }

        if (event.getEndDateEpoch() > 0) {
            LocalDateTime endDt = FirestoreEvent.fromEpochMillis(event.getEndDateEpoch());
            endYear   = endDt.getYear();
            endMonth  = endDt.getMonthValue() - 1;
            endDay    = endDt.getDayOfMonth();
            endHour   = endDt.getHour();
            endMinute = endDt.getMinute();
            endDateSet = true;
            endTimeSet = true;
            etEndDate.setText(String.format("%02d/%02d/%04d", endDay, endMonth + 1, endYear));
            String amPm = endHour >= 12 ? "PM" : "AM";
            int displayHour = endHour % 12 == 0 ? 12 : endHour % 12;
            etEndTime.setText(String.format("%02d:%02d %s", displayHour, endMinute, amPm));
        }

        originalVenue      = event.getVenue();
        originalDateEpoch  = event.getDateEpoch();
        originalStatus     = event.getStatus() != null ? event.getStatus() : "PENDING";
    }

    // ── Date / time pickers ───────────────────────────────────────────────────

    private void showDatePicker() {
        if (getSupportFragmentManager().findFragmentByTag("DATE_PICKER") != null) {
            return;
        }
        long currentSelection = MaterialDatePicker.todayInUtcMilliseconds();
        if (dateSet) {
            Calendar cal = Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC"));
            cal.set(selectedYear, selectedMonth, selectedDay, 0, 0, 0);
            cal.set(Calendar.MILLISECOND, 0);
            currentSelection = cal.getTimeInMillis();
        }

        MaterialDatePicker<Long> datePicker = MaterialDatePicker.Builder.datePicker()
                .setTitleText("Select Event Date")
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

        datePicker.show(getSupportFragmentManager(), "DATE_PICKER");
    }

    private void showTimePicker() {
        if (getSupportFragmentManager().findFragmentByTag("TIME_PICKER") != null) {
            return;
        }
        Calendar cal = Calendar.getInstance();
        int hour = timeSet ? selectedHour : cal.get(Calendar.HOUR_OF_DAY);
        int minute = timeSet ? selectedMinute : cal.get(Calendar.MINUTE);

        MaterialTimePicker picker = new MaterialTimePicker.Builder()
                .setTimeFormat(TimeFormat.CLOCK_12H)
                .setHour(hour)
                .setMinute(minute)
                .setTitleText("Select Event Time")
                .setTheme(R.style.CustomTimePickerTheme)
                .build();

        picker.addOnPositiveButtonClickListener(v -> {
            selectedHour   = picker.getHour();
            selectedMinute = picker.getMinute();
            timeSet = true;
            String amPm = selectedHour >= 12 ? "PM" : "AM";
            int displayHour = selectedHour % 12 == 0 ? 12 : selectedHour % 12;
            etTime.setText(String.format("%02d:%02d %s", displayHour, selectedMinute, amPm));
            tilTime.setError(null);
        });

        picker.show(getSupportFragmentManager(), "TIME_PICKER");
    }

    private void showEndDatePicker() {
        if (getSupportFragmentManager().findFragmentByTag("END_DATE_PICKER") != null) {
            return;
        }
        long currentSelection = MaterialDatePicker.todayInUtcMilliseconds();
        if (endDateSet) {
            Calendar cal = Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC"));
            cal.set(endYear, endMonth, endDay, 0, 0, 0);
            cal.set(Calendar.MILLISECOND, 0);
            currentSelection = cal.getTimeInMillis();
        }

        MaterialDatePicker<Long> datePicker = MaterialDatePicker.Builder.datePicker()
                .setTitleText("Select End Date")
                .setSelection(currentSelection)
                .setTheme(R.style.CustomDatePickerTheme)
                .build();

        datePicker.addOnPositiveButtonClickListener(selection -> {
            Calendar cal = Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC"));
            cal.setTimeInMillis(selection);
            endYear  = cal.get(Calendar.YEAR);
            endMonth = cal.get(Calendar.MONTH);
            endDay   = cal.get(Calendar.DAY_OF_MONTH);
            endDateSet = true;
            etEndDate.setText(String.format("%02d/%02d/%04d", endDay, endMonth + 1, endYear));
            tilEndDate.setError(null);
        });

        datePicker.show(getSupportFragmentManager(), "END_DATE_PICKER");
    }

    private void showEndTimePicker() {
        if (getSupportFragmentManager().findFragmentByTag("END_TIME_PICKER") != null) {
            return;
        }
        Calendar cal = Calendar.getInstance();
        int hour = endTimeSet ? endHour : cal.get(Calendar.HOUR_OF_DAY);
        int minute = endTimeSet ? endMinute : cal.get(Calendar.MINUTE);

        MaterialTimePicker picker = new MaterialTimePicker.Builder()
                .setTimeFormat(TimeFormat.CLOCK_12H)
                .setHour(hour)
                .setMinute(minute)
                .setTitleText("Select End Time")
                .setTheme(R.style.CustomTimePickerTheme)
                .build();

        picker.addOnPositiveButtonClickListener(v -> {
            endHour   = picker.getHour();
            endMinute = picker.getMinute();
            endTimeSet = true;
            String amPm = endHour >= 12 ? "PM" : "AM";
            int displayHour = endHour % 12 == 0 ? 12 : endHour % 12;
            etEndTime.setText(String.format("%02d:%02d %s", displayHour, endMinute, amPm));
            tilEndTime.setError(null);
        });

        picker.show(getSupportFragmentManager(), "END_TIME_PICKER");
    }

    // ── Form submission ───────────────────────────────────────────────────────

    private void submitEvent() {
        if (!validateForm()) return;

        LocalDateTime eventDateTime = buildEventDateTime();
        String        newVenue      = getText(etVenue);

        if (editMode && "APPROVED".equals(originalStatus)) {
            long newEpoch      = FirestoreEvent.toEpochMillis(eventDateTime);
            boolean dateChanged  = Math.abs(newEpoch - originalDateEpoch) > 60_000;
            boolean venueChanged = !newVenue.equals(originalVenue);

            if (dateChanged || venueChanged) {
                new AlertDialog.Builder(this)
                        .setTitle("Status will be reset")
                        .setMessage("Changing the date or venue will reset this event's status to Pending. "
                                + "It will be removed from the student portal until an admin approves it again.\n\nDo you want to continue?")
                        .setPositiveButton("Continue", (d, w) -> persistEvent(eventDateTime, newVenue, "PENDING"))
                        .setNegativeButton("Cancel", null)
                        .show();
                return;
            }
        }

        String statusToSave = resolveStatus(eventDateTime, newVenue);
        persistEvent(eventDateTime, newVenue, statusToSave);
    }

    private String resolveStatus(LocalDateTime eventDateTime, String newVenue) {
        if (editMode) {
            long newEpoch    = FirestoreEvent.toEpochMillis(eventDateTime);
            boolean dateChanged  = Math.abs(newEpoch - originalDateEpoch) > 60_000;
            boolean venueChanged = !newVenue.equals(originalVenue);
            if ("APPROVED".equals(originalStatus) && (dateChanged || venueChanged)) {
                return "PENDING";
            }
            return originalStatus;
        }
        return "PENDING";
    }

    private void persistEvent(LocalDateTime eventDateTime, String venue, String status) {
        btnSubmit.setEnabled(false);

        if (selectedImageUri != null) {
            tvUploadStatus.setVisibility(View.VISIBLE);
            tvUploadStatus.setText("Uploading image...");
            uploadImageThenSave(eventDateTime, venue, status);
        } else {
            doSaveEvent(eventDateTime, venue, status, pendingImageUrl);
        }
    }

    private void uploadImageThenSave(LocalDateTime eventDateTime, String venue, String status) {
        String imageId = editMode ? eventId : UUID.randomUUID().toString();
        StorageReference ref = FirebaseStorage.getInstance()
                .getReference("events/" + imageId + "/poster.jpg");

        ref.putFile(selectedImageUri)
                .addOnSuccessListener(taskSnapshot ->
                        ref.getDownloadUrl()
                                .addOnSuccessListener(uri -> {
                                    selectedImageUri = null;
                                    pendingImageUrl  = uri.toString();
                                    tvUploadStatus.setText("Image uploaded.");
                                    doSaveEvent(eventDateTime, venue, status, pendingImageUrl);
                                })
                                .addOnFailureListener(e -> {
                                    btnSubmit.setEnabled(true);
                                    tvUploadStatus.setText("Upload failed: " + e.getMessage());
                                })
                )
                .addOnFailureListener(e -> {
                    btnSubmit.setEnabled(true);
                    tvUploadStatus.setText("Upload failed: " + e.getMessage());
                });
    }

    private void doSaveEvent(LocalDateTime eventDateTime, String venue, String status,
                             @Nullable String imageUrl) {
        long dateEpoch = FirestoreEvent.toEpochMillis(eventDateTime);
        long endDateEpoch = FirestoreEvent.toEpochMillis(buildEndEventDateTime());

        LocalDateTime firstReminder  = computeReminder(eventDateTime, actvFirstReminder.getText().toString());
        LocalDateTime secondReminder = computeReminder(eventDateTime, actvSecondReminder.getText().toString());

        OrganiserSession session = OrganiserSession.getInstance();

        Map<String, Object> data = new HashMap<>();
        data.put("title",               getText(etEventTitle));
        data.put("description",         getText(etDescription));
        data.put("venue",               venue);
        data.put("dateEpoch",           dateEpoch);
        data.put("endDateEpoch",        endDateEpoch);
        data.put("capacity",            Integer.parseInt(getText(etCapacity)));
        data.put("category",            categoryFromDisplay(actvCategory.getText().toString()));
        data.put("department",          actvDepartment.getText().toString().trim());
        data.put("status",              status);
        data.put("imageUrl",            imageUrl);
        data.put("pointOfContactEmail", getText(etPocEmail));
        data.put("rating",              editMode ? null : 0.0);
        data.put("signupsCount",        editMode ? null : 0);
        data.put("organiserUid",        session.getUid());
        data.put("organiserEmail",      session.getEmail());
        data.put("organiserName",       session.getUsername());
        data.put("firstReminderEpoch",  firstReminder  != null ? FirestoreEvent.toEpochMillis(firstReminder)  : 0L);
        data.put("secondReminderEpoch", secondReminder != null ? FirestoreEvent.toEpochMillis(secondReminder) : 0L);

        data.values().removeIf(v -> v == null);

        if (!editMode) {
            data.put("createdAt", System.currentTimeMillis());
            data.put("rating", 0.0);
            data.put("signupsCount", 0);
        }

        if (editMode) {
            repository.updateEvent(eventId, data, new FirestoreEventRepository.OnWriteCallback() {
                @Override public void onSuccess(String id) {
                    Toast.makeText(CreateEventActivity.this,
                            "Event updated successfully.", Toast.LENGTH_SHORT).show();
                    finish();
                }
                @Override public void onFailure(String message) {
                    btnSubmit.setEnabled(true);
                    Toast.makeText(CreateEventActivity.this,
                            "Failed to update event: " + message, Toast.LENGTH_LONG).show();
                }
            });
        } else {
            repository.createEvent(data, new FirestoreEventRepository.OnWriteCallback() {
                @Override public void onSuccess(String id) {
                    Toast.makeText(CreateEventActivity.this,
                            "Event submitted for approval!", Toast.LENGTH_SHORT).show();
                    finish();
                }
                @Override public void onFailure(String message) {
                    btnSubmit.setEnabled(true);
                    Toast.makeText(CreateEventActivity.this,
                            "Failed to submit event: " + message, Toast.LENGTH_LONG).show();
                }
            });
        }
    }

    // ── Validation ────────────────────────────────────────────────────────────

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
            tilDate.setError("Please select a start date");
            valid = false;
        } else { tilDate.setError(null); }

        if (!timeSet) {
            tilTime.setError("Please select a start time");
            valid = false;
        } else { tilTime.setError(null); }

        if (!endDateSet) {
            tilEndDate.setError("Please select an end date");
            valid = false;
        } else { tilEndDate.setError(null); }

        if (!endTimeSet) {
            tilEndTime.setError("Please select an end time");
            valid = false;
        } else { tilEndTime.setError(null); }

        if (dateSet && timeSet && endDateSet && endTimeSet) {
            LocalDateTime start = buildEventDateTime();
            LocalDateTime end = buildEndEventDateTime();
            if (!end.isAfter(start)) {
                tilEndTime.setError("End time must be after start time");
                valid = false;
            } else {
                tilEndTime.setError(null);
            }
        }

        if (TextUtils.isEmpty(getText(etVenue))) {
            tilVenue.setError("Venue is required");
            valid = false;
        } else { tilVenue.setError(null); }

        String capacityStr = getText(etCapacity);
        if (TextUtils.isEmpty(capacityStr)) {
            tilCapacity.setError("Capacity is required");
            valid = false;
        } else {
            try {
                if (Integer.parseInt(capacityStr) <= 0) {
                    tilCapacity.setError("Capacity must be greater than 0");
                    valid = false;
                } else { tilCapacity.setError(null); }
            } catch (NumberFormatException e) {
                tilCapacity.setError("Enter a valid number");
                valid = false;
            }
        }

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

    // ── Helpers ───────────────────────────────────────────────────────────────

    private LocalDateTime buildEventDateTime() {
        return LocalDateTime.of(
                selectedYear, selectedMonth + 1, selectedDay,
                selectedHour, selectedMinute
        );
    }

    private LocalDateTime buildEndEventDateTime() {
        return LocalDateTime.of(
                endYear, endMonth + 1, endDay,
                endHour, endMinute
        );
    }

    private LocalDateTime computeReminder(LocalDateTime eventDate, String option) {
        if (option == null) return null;
        switch (option) {
            case "Day of event":  return eventDate.toLocalDate().atTime(8, 0);
            case "1 day before":  return eventDate.minusDays(1);
            case "2 days before": return eventDate.minusDays(2);
            case "3 days before": return eventDate.minusDays(3);
            case "1 week before": return eventDate.minusWeeks(1);
            default:              return null;
        }
    }

    private String categoryFromDisplay(String display) {
        switch (display) {
            case "Technology":         return "TECHNOLOGY";
            case "Arts & Culture":     return "ARTS_AND_CULTURE";
            case "Career Development": return "CAREER_DEVELOPMENT";
            case "Social Impact":      return "SOCIAL_IMPACT";
            case "Business":           return "BUSINESS";
            case "Sports":             return "SPORTS";
            default:                   return "ACADEMIC";
        }
    }

    private String categoryToDisplay(String category) {
        switch (category) {
            case "TECHNOLOGY":         return "Technology";
            case "ARTS_AND_CULTURE":   return "Arts & Culture";
            case "CAREER_DEVELOPMENT": return "Career Development";
            case "SOCIAL_IMPACT":      return "Social Impact";
            case "BUSINESS":           return "Business";
            case "SPORTS":             return "Sports";
            default:                   return "Academic";
        }
    }

    private String getText(TextInputEditText et) {
        return et.getText() != null ? et.getText().toString().trim() : "";
    }

    private TextInputLayout tilCategory()   { return findViewById(R.id.tilCategory); }
    private TextInputLayout tilDepartment() { return findViewById(R.id.tilDepartment); }
}
