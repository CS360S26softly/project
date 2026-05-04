package com.softly.eventify.student;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.FileProvider;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.firestore.ListenerRegistration;
import com.softly.eventify.R;
import com.softly.eventify.model.FirestoreEvent;
import com.softly.eventify.model.enums.Category;
import com.softly.eventify.service.FirestoreEventRepository;
import com.softly.eventify.student.adapter.CalendarDayAdapter;
import com.softly.eventify.student.adapter.CalendarEventMiniAdapter;
import com.softly.eventify.student.dialog.ReviewDialog;
import com.softly.eventify.student.model.EventDetailItem;
import com.softly.eventify.student.util.NotificationPrefs;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TimeZone;

/**
 * Student calendar fragment that visualizes RSVP events by day and supports ICS export/search.
 * It merges Firestore event data with locally persisted calendar-link metadata.
 *
 * Outstanding issue: exports are generated on-device and may vary across calendar apps.
 */
public class CalendarFragment extends Fragment {

    private YearMonth currentMonth;
    private LocalDate selectedDate;

    private CalendarDayAdapter dayAdapter;
    private CalendarEventMiniAdapter eventAdapter;
    private CalendarEventMiniAdapter searchAdapter;

    private TextView tvMonthYear;
    private TextView tvSelectedDayLabel;
    private TextView tvNotifBadge;
    private TextView tvSearchResultsLabel;
    private RecyclerView rvGrid;
    private RecyclerView rvDayEvents;
    private RecyclerView rvSearchResults;
    private View layoutCalendar;
    private View layoutSearchResults;

    /** Map from LocalDate → list of RSVPed events on that day */
    private final Map<LocalDate, List<EventDetailItem>> eventsByDate = new HashMap<>();

    /** Flat list of all RSVPed/attended events — used by search */
    private List<EventDetailItem> rsvpFlatList = new ArrayList<>();

    /** Raw Firestore events for the RSVPed set — used by ICS export (need epoch timestamps) */
    private List<FirestoreEvent> rsvpEventsRaw = new ArrayList<>();

    private ListenerRegistration notifListener;

    @Nullable @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.student_fragment_calendar, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        currentMonth = YearMonth.now();
        selectedDate = LocalDate.now();

        tvMonthYear          = view.findViewById(R.id.tvMonthYear);
        tvSelectedDayLabel   = view.findViewById(R.id.tvSelectedDayLabel);
        tvNotifBadge         = view.findViewById(R.id.tvNotifBadge);
        tvSearchResultsLabel = view.findViewById(R.id.tvSearchResultsLabel);
        rvGrid               = view.findViewById(R.id.rvCalendarGrid);
        rvDayEvents          = view.findViewById(R.id.rvDayEvents);
        rvSearchResults      = view.findViewById(R.id.rvSearchResults);
        layoutCalendar       = view.findViewById(R.id.layoutCalendar);
        layoutSearchResults  = view.findViewById(R.id.layoutSearchResults);

        // Calendar grid — 7 columns
        rvGrid.setLayoutManager(new GridLayoutManager(requireContext(), 7));
        dayAdapter = new CalendarDayAdapter(requireContext(), date -> {
            selectedDate = date;
            refreshDayEvents();
            dayAdapter.setSelectedDate(date);
        });
        rvGrid.setAdapter(dayAdapter);

        // Events for selected day
        rvDayEvents.setLayoutManager(new LinearLayoutManager(requireContext()));
        eventAdapter = new CalendarEventMiniAdapter(requireContext(), this::openEvent);
        eventAdapter.setOnReviewClickListener(this::openReviewDialog);
        rvDayEvents.setAdapter(eventAdapter);

        // Search results list
        rvSearchResults.setLayoutManager(new LinearLayoutManager(requireContext()));
        searchAdapter = new CalendarEventMiniAdapter(requireContext(), this::openEvent);
        searchAdapter.setOnReviewClickListener(this::openReviewDialog);
        rvSearchResults.setAdapter(searchAdapter);

        // Month navigation
        view.findViewById(R.id.btnPrevMonth).setOnClickListener(v -> {
            currentMonth = currentMonth.minusMonths(1);
            rebuildGrid();
        });
        view.findViewById(R.id.btnNextMonth).setOnClickListener(v -> {
            currentMonth = currentMonth.plusMonths(1);
            rebuildGrid();
        });

        // Search bar
        TextInputEditText etSearch = view.findViewById(R.id.etSearch);
        etSearch.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int st, int c, int a) {}
            @Override public void onTextChanged(CharSequence s, int st, int b, int c) {}
            @Override public void afterTextChanged(Editable s) {
                String q = s.toString().trim();
                if (q.isEmpty()) {
                    showCalendarMode();
                } else {
                    showSearchMode(q);
                }
            }
        });

        // Export to Google Calendar
        view.findViewById(R.id.btnExportCalendar).setOnClickListener(v -> exportToCalendar());

        // Header buttons
        view.findViewById(R.id.btnBookmark).setOnClickListener(v ->
                ((MainActivity) requireActivity()).showLiked());
        view.findViewById(R.id.btnNotification).setOnClickListener(v ->
                startActivity(new Intent(requireContext(), NotificationsActivity.class)));

        // Live unread badge
        notifListener = FirestoreEventRepository.getInstance()
                .listenToNotifications(new FirestoreEventRepository.OnNotificationsLoadedCallback() {
                    @Override public void onSuccess(
                            List<com.softly.eventify.model.FirestoreNotification> notifications) {
                        if (getContext() == null) return;
                        int unread = NotificationPrefs.countUnread(requireContext(), notifications);
                        if (tvNotifBadge != null) {
                            tvNotifBadge.setVisibility(unread > 0 ? View.VISIBLE : View.GONE);
                            if (unread > 0)
                                tvNotifBadge.setText(unread > 99 ? "99+" : String.valueOf(unread));
                        }
                    }
                    @Override public void onFailure(String message) {}
                });
    }

    @Override public void onResume() {
        super.onResume();
        loadRsvpedEvents();
    }

    @Override public void onDestroyView() {
        super.onDestroyView();
        if (notifListener != null) { notifListener.remove(); notifListener = null; }
    }

    // ── Mode switching ────────────────────────────────────────────────────────

    private void showCalendarMode() {
        layoutCalendar.setVisibility(View.VISIBLE);
        layoutSearchResults.setVisibility(View.GONE);
    }

    private void showSearchMode(String query) {
        layoutCalendar.setVisibility(View.GONE);
        layoutSearchResults.setVisibility(View.VISIBLE);
        applySearchFilter(query);
    }

    private void applySearchFilter(String query) {
        String lq = query.toLowerCase(Locale.getDefault());
        List<EventDetailItem> results = new ArrayList<>();
        for (EventDetailItem item : rsvpFlatList) {
            if (matchesItem(item, lq)) results.add(item);
        }
        // Sort by date ascending
        results.sort((a, b) -> {
            if (a.date.isEmpty() && b.date.isEmpty()) return 0;
            if (a.date.isEmpty()) return 1;
            if (b.date.isEmpty()) return -1;
            return a.dateTime.compareTo(b.dateTime);
        });

        int count = results.size();
        tvSearchResultsLabel.setText(count == 0
                ? "No RSVPed events found for \"" + query + "\""
                : count + " event" + (count == 1 ? "" : "s") + " found");
        searchAdapter.setItems(results);
    }

    private boolean matchesItem(EventDetailItem item, String lq) {
        return contains(item.title, lq)
                || contains(item.venue, lq)
                || contains(item.organizer, lq)
                || contains(item.organizerDept, lq)
                || contains(item.description, lq);
    }

    private boolean contains(String field, String query) {
        return field != null && field.toLowerCase(Locale.getDefault()).contains(query);
    }

    // ── Data loading ──────────────────────────────────────────────────────────

    private void loadRsvpedEvents() {
        Set<String> rsvpIds = SessionManager.isInitialized()
                ? SessionManager.getRsvpedEventIds()
                : null;

        if (rsvpIds == null || rsvpIds.isEmpty()) {
            eventsByDate.clear();
            rsvpFlatList = new ArrayList<>();
            rsvpEventsRaw = new ArrayList<>();
            rebuildGrid();
            return;
        }

        FirestoreEventRepository.getInstance()
                .getEventsByIds(new ArrayList<>(rsvpIds),
                        new FirestoreEventRepository.OnEventsLoadedCallback() {
                            @Override public void onSuccess(List<FirestoreEvent> events) {
                                if (getContext() == null) return;
                                eventsByDate.clear();
                                rsvpFlatList = new ArrayList<>();
                                rsvpEventsRaw = new ArrayList<>(events);
                                for (FirestoreEvent e : events) {
                                    EventDetailItem item = toDetailItem(e);
                                    rsvpFlatList.add(item);
                                    if (e.getDateEpoch() <= 0) continue;
                                    LocalDate startDate = Instant.ofEpochMilli(e.getDateEpoch())
                                            .atZone(ZoneId.systemDefault()).toLocalDate();
                                    LocalDate endDate = e.getEndDateEpoch() > 0 
                                            ? Instant.ofEpochMilli(e.getEndDateEpoch()).atZone(ZoneId.systemDefault()).toLocalDate()
                                            : startDate;
                                    
                                    for (LocalDate date = startDate; !date.isAfter(endDate); date = date.plusDays(1)) {
                                        eventsByDate.computeIfAbsent(date, k -> new ArrayList<>())
                                                .add(item);
                                    }
                                }
                                rebuildGrid();
                            }
                            @Override public void onFailure(String message) {
                                eventsByDate.clear();
                                rsvpFlatList = new ArrayList<>();
                                rsvpEventsRaw = new ArrayList<>();
                                rebuildGrid();
                            }
                        });
    }

    // ── Grid management ───────────────────────────────────────────────────────

    private void rebuildGrid() {
        if (tvMonthYear == null) return;

        DateTimeFormatter monthFmt = DateTimeFormatter.ofPattern("MMMM yyyy");
        tvMonthYear.setText(currentMonth.format(monthFmt));

        int firstDow = currentMonth.atDay(1).getDayOfWeek().getValue() % 7; // Sun=0..Sat=6
        int daysInMonth = currentMonth.lengthOfMonth();

        List<LocalDate> cells = new ArrayList<>();
        for (int i = 0; i < firstDow; i++) cells.add(null);
        for (int d = 1; d <= daysInMonth; d++) cells.add(currentMonth.atDay(d));

        dayAdapter.setData(cells, eventsByDate.keySet(), selectedDate);
        refreshDayEvents();
    }

    private void refreshDayEvents() {
        if (tvSelectedDayLabel == null) return;

        if (selectedDate == null) {
            tvSelectedDayLabel.setText("Select a day");
            eventAdapter.setItems(new ArrayList<>());
            return;
        }

        DateTimeFormatter labelFmt = DateTimeFormatter.ofPattern("EEEE, MMMM d");
        tvSelectedDayLabel.setText(selectedDate.format(labelFmt));

        List<EventDetailItem> eventsOnDay =
                eventsByDate.getOrDefault(selectedDate, new ArrayList<>());
        eventAdapter.setItems(eventsOnDay);
    }

    // ── Navigation ────────────────────────────────────────────────────────────

    private void openEvent(EventDetailItem item) {
        Intent intent = new Intent(requireContext(), EventDetailActivity.class);
        if (item.eventId != null) {
            intent.putExtra(EventDetailActivity.EXTRA_EVENT_ID, item.eventId);
        } else {
            intent.putExtra(EventDetailActivity.EXTRA_EVENT_TITLE, item.title);
        }
        startActivity(intent);
    }

    private void openReviewDialog(String eventId) {
        ReviewDialog dialog = ReviewDialog.newInstance(eventId);
        dialog.setOnReviewSubmittedListener(id -> {
            eventAdapter.notifyDataSetChanged();
            searchAdapter.notifyDataSetChanged();
        });
        dialog.show(getChildFragmentManager(), "review");
    }

    // ── Conversion ────────────────────────────────────────────────────────────

    private EventDetailItem toDetailItem(FirestoreEvent fe) {
        DateTimeFormatter timeFmt = DateTimeFormatter.ofPattern("hh:mm a");

        String date = fe.getFormattedDateShort();
        String dateTime = fe.getFormattedDate();
        String time = "";

        if (fe.getDateEpoch() > 0) {
            LocalDateTime ldt = Instant.ofEpochMilli(fe.getDateEpoch())
                    .atZone(ZoneId.systemDefault()).toLocalDateTime();
            time = ldt.format(timeFmt);
        }

        Category cat = Category.ACADEMIC;
        try { if (fe.getCategory() != null) cat = Category.valueOf(fe.getCategory()); }
        catch (IllegalArgumentException ignored) {}

        boolean isCompleted = "COMPLETED".equals(fe.getStatus());

        return new EventDetailItem(
                fe.getId(),
                fe.getTitle()         != null ? fe.getTitle()         : "",
                fe.getOrganiserName() != null ? fe.getOrganiserName() : "",
                fe.getDepartment()    != null ? fe.getDepartment()    : "",
                dateTime, date, time,
                fe.getVenue()         != null ? fe.getVenue()         : "",
                fe.getSignupsCount(),
                fe.getCapacity(),
                formatCategory(fe.getCategory()),
                cat,
                isCompleted ? "Completed" : null,
                fe.getDescription()   != null ? fe.getDescription()   : "",
                (float) fe.getRating()
        );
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

    // ── Google Calendar export (ICS) ──────────────────────────────────────────

    private void exportToCalendar() {
        if (rsvpEventsRaw.isEmpty()) {
            Toast.makeText(requireContext(),
                    "No RSVPed events to export", Toast.LENGTH_SHORT).show();
            return;
        }

        try {
            SimpleDateFormat sdf = new SimpleDateFormat("yyyyMMdd'T'HHmmss'Z'", Locale.US);
            sdf.setTimeZone(TimeZone.getTimeZone("UTC"));

            StringBuilder ics = new StringBuilder();
            ics.append("BEGIN:VCALENDAR\r\n");
            ics.append("VERSION:2.0\r\n");
            ics.append("PRODID:-//Eventify//EN\r\n");
            ics.append("CALSCALE:GREGORIAN\r\n");
            ics.append("METHOD:PUBLISH\r\n");

            for (FirestoreEvent e : rsvpEventsRaw) {
                long start = e.getDateEpoch();
                long end   = e.getEndDateEpoch() > 0 ? e.getEndDateEpoch() : (start > 0 ? start + 2 * 60 * 60 * 1000L : 0);

                ics.append("BEGIN:VEVENT\r\n");
                ics.append("UID:").append(e.getId()).append("@eventify\r\n");
                if (start > 0) {
                    ics.append("DTSTART:").append(sdf.format(new Date(start))).append("\r\n");
                    ics.append("DTEND:").append(sdf.format(new Date(end))).append("\r\n");
                }
                ics.append("SUMMARY:").append(escapeIcs(e.getTitle())).append("\r\n");
                if (e.getVenue() != null && !e.getVenue().isEmpty()) {
                    ics.append("LOCATION:").append(escapeIcs(e.getVenue())).append("\r\n");
                }
                if (e.getOrganiserName() != null && !e.getOrganiserName().isEmpty()) {
                    String desc = "Organiser: " + e.getOrganiserName();
                    if (e.getDescription() != null && !e.getDescription().isEmpty()) {
                        desc += "\\n" + e.getDescription();
                    }
                    ics.append("DESCRIPTION:").append(escapeIcs(desc)).append("\r\n");
                } else if (e.getDescription() != null && !e.getDescription().isEmpty()) {
                    ics.append("DESCRIPTION:").append(escapeIcs(e.getDescription())).append("\r\n");
                }
                ics.append("END:VEVENT\r\n");
            }

            ics.append("END:VCALENDAR\r\n");

            // Write to cache file
            File icsFile = new File(requireContext().getCacheDir(), "eventify_events.ics");
            try (FileOutputStream fos = new FileOutputStream(icsFile)) {
                fos.write(ics.toString().getBytes(StandardCharsets.UTF_8));
            }

            // Share via FileProvider so other apps can read it
            Uri uri = FileProvider.getUriForFile(
                    requireContext(),
                    requireContext().getPackageName() + ".fileprovider",
                    icsFile);

            Intent shareIntent = new Intent(Intent.ACTION_SEND);
            shareIntent.setType("text/calendar");
            shareIntent.putExtra(Intent.EXTRA_STREAM, uri);
            shareIntent.putExtra(Intent.EXTRA_SUBJECT, "My Eventify Events");
            shareIntent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(Intent.createChooser(shareIntent, "Export to Google Calendar"));

        } catch (IOException ex) {
            Toast.makeText(requireContext(),
                    "Export failed: " + ex.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    /** Escapes special characters for ICS property values. */
    private String escapeIcs(String s) {
        if (s == null) return "";
        return s.replace("\\", "\\\\")
                .replace(";", "\\;")
                .replace(",", "\\,")
                .replace("\r\n", "\\n")
                .replace("\n", "\\n")
                .replace("\r", "\\n");
    }

}
