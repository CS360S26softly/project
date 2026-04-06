package com.softly.eventify.student;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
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
import com.softly.eventify.student.model.EventDetailItem;
import com.softly.eventify.student.util.NotificationPrefs;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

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

    /** All Firestore events — populated on first search, refreshed lazily */
    private List<FirestoreEvent> allEventsCache = null;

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
        rvDayEvents.setAdapter(eventAdapter);

        // Search results list
        rvSearchResults.setLayoutManager(new LinearLayoutManager(requireContext()));
        searchAdapter = new CalendarEventMiniAdapter(requireContext(), this::openEvent);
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
        // Invalidate cache so next search reflects any new events
        allEventsCache = null;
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

        if (allEventsCache != null) {
            applySearchFilter(query, allEventsCache);
        } else {
            tvSearchResultsLabel.setText("Searching…");
            FirestoreEventRepository.getInstance().getAllEvents(
                    new FirestoreEventRepository.OnEventsLoadedCallback() {
                        @Override public void onSuccess(List<FirestoreEvent> events) {
                            if (getContext() == null) return;
                            allEventsCache = events;
                            applySearchFilter(query, events);
                        }
                        @Override public void onFailure(String message) {
                            if (getContext() == null) return;
                            tvSearchResultsLabel.setText("Could not load events.");
                        }
                    });
        }
    }

    private void applySearchFilter(String query, List<FirestoreEvent> events) {
        String lq = query.toLowerCase(Locale.getDefault());
        List<EventDetailItem> results = new ArrayList<>();
        for (FirestoreEvent e : events) {
            if (matches(e, lq)) results.add(toDetailItem(e));
        }
        // Sort by date ascending
        results.sort((a, b) -> {
            if (a.date.isEmpty() && b.date.isEmpty()) return 0;
            if (a.date.isEmpty()) return 1;
            if (b.date.isEmpty()) return -1;
            return a.dateTime.compareTo(b.dateTime);
        });

        int count = results.size();
        tvSearchResultsLabel.setText(count == 0 ? "No events found for " + query + "" : count + " event" + (count == 1 ? "" : "s") + " found");
        searchAdapter.setItems(results);
    }

    private boolean matches(FirestoreEvent e, String lq) {
        return contains(e.getTitle(), lq)
                || contains(e.getVenue(), lq)
                || contains(e.getOrganiserName(), lq)
                || contains(e.getDepartment(), lq)
                || contains(e.getDescription(), lq);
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
            rebuildGrid();
            return;
        }

        FirestoreEventRepository.getInstance()
                .getEventsByIds(new ArrayList<>(rsvpIds),
                        new FirestoreEventRepository.OnEventsLoadedCallback() {
                            @Override public void onSuccess(List<FirestoreEvent> events) {
                                if (getContext() == null) return;
                                eventsByDate.clear();
                                for (FirestoreEvent e : events) {
                                    if (e.getDateEpoch() <= 0) continue;
                                    LocalDate date = Instant.ofEpochMilli(e.getDateEpoch())
                                            .atZone(ZoneId.systemDefault()).toLocalDate();
                                    eventsByDate.computeIfAbsent(date, k -> new ArrayList<>())
                                            .add(toDetailItem(e));
                                }
                                rebuildGrid();
                            }
                            @Override public void onFailure(String message) {
                                eventsByDate.clear();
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

    // ── Conversion ────────────────────────────────────────────────────────────

    private EventDetailItem toDetailItem(FirestoreEvent fe) {
        DateTimeFormatter dateFmt = DateTimeFormatter.ofPattern("MMMM d, yyyy");
        DateTimeFormatter timeFmt = DateTimeFormatter.ofPattern("hh:mm a");
        DateTimeFormatter fullFmt = DateTimeFormatter.ofPattern("MMM d, yyyy - hh:mm a");

        String date = "", time = "", dateTime = "";
        if (fe.getDateEpoch() > 0) {
            LocalDateTime ldt = Instant.ofEpochMilli(fe.getDateEpoch())
                    .atZone(ZoneId.systemDefault()).toLocalDateTime();
            date     = ldt.format(dateFmt);
            time     = ldt.format(timeFmt);
            dateTime = ldt.format(fullFmt);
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

}
