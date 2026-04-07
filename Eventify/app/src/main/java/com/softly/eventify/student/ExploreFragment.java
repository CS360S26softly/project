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
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.chip.ChipGroup;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.firestore.ListenerRegistration;
import com.softly.eventify.R;
import com.softly.eventify.model.FirestoreEvent;
import com.softly.eventify.model.enums.Category;
import com.softly.eventify.service.FirestoreEventRepository;
import com.softly.eventify.student.adapter.EventCardAdapter;
import com.softly.eventify.student.model.EventCardItem;
import com.softly.eventify.student.util.NotificationPrefs;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class ExploreFragment extends Fragment {

    private EventCardAdapter adapter;
    private List<EventCardItem> allEvents = new ArrayList<>();

    private List<Category> userInterests = new ArrayList<>();
    private String activeFilter = null;
    private String searchQuery  = "";

    private ListenerRegistration eventsListener;
    private ListenerRegistration notifListener;

    private TextView tvNotifBadge;
    /** Cached list from the last Firestore snapshot — used to recompute badge in onResume. */
    private List<com.softly.eventify.model.FirestoreNotification> cachedNotifications = new ArrayList<>();

    public static ExploreFragment newInstance(ArrayList<String> interestNames) {
        ExploreFragment f = new ExploreFragment();
        Bundle args = new Bundle();
        args.putStringArrayList(MainActivity.EXTRA_INTERESTS, interestNames);
        f.setArguments(args);
        return f;
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getArguments() != null) {
            List<String> names = getArguments().getStringArrayList(MainActivity.EXTRA_INTERESTS);
            if (names != null) {
                for (String name : names) {
                    try { userInterests.add(Category.valueOf(name)); }
                    catch (IllegalArgumentException ignored) {}
                }
            }
        }
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.student_fragment_explore, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        tvNotifBadge = view.findViewById(R.id.tvNotifBadge);

        // Today card
        view.findViewById(R.id.cardToday).setOnClickListener(v ->
                ((MainActivity) requireActivity()).showHappeningToday());

        // RecyclerView
        RecyclerView rv = view.findViewById(R.id.rvEvents);
        adapter = new EventCardAdapter(requireContext());
        adapter.setOnEventClickListener((eventId, title) -> {
            Intent intent = new Intent(requireContext(), EventDetailActivity.class);
            if (eventId != null) {
                intent.putExtra(EventDetailActivity.EXTRA_EVENT_ID, eventId);
            } else {
                intent.putExtra(EventDetailActivity.EXTRA_EVENT_TITLE, title);
            }
            startActivity(intent);
        });
        rv.setLayoutManager(new LinearLayoutManager(requireContext()));
        rv.setAdapter(adapter);

        // Search
        TextInputEditText etSearch = view.findViewById(R.id.etSearch);
        etSearch.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                searchQuery = s.toString().trim().toLowerCase();
                applyFilter();
            }
            @Override public void afterTextChanged(Editable s) {}
        });

        // Hide "Your Interests" chip if the user has no interests set
        com.google.android.material.chip.Chip chipYourInterests =
                view.findViewById(R.id.chipYourInterests);
        if (userInterests.isEmpty()) {
            chipYourInterests.setVisibility(View.GONE);
        }

        // Filter chips
        ChipGroup chipGroup = view.findViewById(R.id.chipGroupFilter);
        chipGroup.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.isEmpty()) return;
            int id = checkedIds.get(0);
            if      (id == R.id.chipAll)           activeFilter = null;
            else if (id == R.id.chipYourInterests) activeFilter = "interests";
            else if (id == R.id.chipTechnology)    activeFilter = Category.TECHNOLOGY.name();
            else if (id == R.id.chipArts)          activeFilter = Category.ARTS_AND_CULTURE.name();
            else if (id == R.id.chipCareer)        activeFilter = Category.CAREER_DEVELOPMENT.name();
            else if (id == R.id.chipSocialImpact)  activeFilter = Category.SOCIAL_IMPACT.name();
            else if (id == R.id.chipBusiness)      activeFilter = Category.BUSINESS.name();
            else if (id == R.id.chipSports)        activeFilter = Category.SPORTS.name();
            else if (id == R.id.chipAcademic)      activeFilter = Category.ACADEMIC.name();
            applyFilter();
        });

        // Header buttons
        view.findViewById(R.id.btnBookmark).setOnClickListener(v ->
                ((MainActivity) requireActivity()).showLiked());
        view.findViewById(R.id.btnNotification).setOnClickListener(v ->
                startActivity(new Intent(requireContext(), NotificationsActivity.class)));

        // Attach Firestore listeners
        attachEventsListener();
        attachNotifBadgeListener();
    }

    @Override
    public void onResume() {
        super.onResume();
        // Refresh user interests in case they were updated in ProfileFragment
        userInterests = SessionManager.getInterests();
        if (getView() != null) {
            com.google.android.material.chip.Chip chipYourInterests =
                    getView().findViewById(R.id.chipYourInterests);
            if (chipYourInterests != null) {
                if (userInterests.isEmpty()) {
                    chipYourInterests.setVisibility(View.GONE);
                    if ("interests".equals(activeFilter)) {
                        activeFilter = null;
                        com.google.android.material.chip.ChipGroup chipGroup = 
                                getView().findViewById(R.id.chipGroupFilter);
                        if (chipGroup != null) {
                            chipGroup.check(R.id.chipAll);
                        }
                    }
                } else {
                    chipYourInterests.setVisibility(View.VISIBLE);
                }
            }
        }
        applyFilter();

        // Refresh badge whenever we come back (user may have read notifications)
        updateBadge();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (eventsListener != null) { eventsListener.remove(); eventsListener = null; }
        if (notifListener  != null) { notifListener.remove();  notifListener  = null; }
    }

    // ── Firestore ─────────────────────────────────────────────────────────────

    private void attachEventsListener() {
        eventsListener = FirestoreEventRepository.getInstance()
                .listenToApprovedEvents(new FirestoreEventRepository.OnEventsLoadedCallback() {
                    @Override public void onSuccess(List<FirestoreEvent> events) {
                        allEvents = toCardItems(events);
                        applyFilter();
                    }
                    @Override public void onFailure(String message) {
                        // silently keep the empty list — no crash
                    }
                });
    }

    private void attachNotifBadgeListener() {
        notifListener = FirestoreEventRepository.getInstance()
                .listenToNotifications(new FirestoreEventRepository.OnNotificationsLoadedCallback() {
                    @Override public void onSuccess(
                            List<com.softly.eventify.model.FirestoreNotification> notifications) {
                        if (getContext() == null) return;
                        cachedNotifications = notifications;
                        int unread = NotificationPrefs.countUnread(requireContext(), notifications);
                        updateBadgeCount(unread);
                    }
                    @Override public void onFailure(String message) {}
                });
    }

    /** Called in onResume to re-derive badge after NotificationsActivity may have cleared reads. */
    private void updateBadge() {
        if (tvNotifBadge == null || getContext() == null) return;
        int unread = NotificationPrefs.countUnread(requireContext(), cachedNotifications);
        updateBadgeCount(unread);
    }

    private void updateBadgeCount(int count) {
        if (tvNotifBadge == null) return;
        if (count > 0) {
            tvNotifBadge.setVisibility(View.VISIBLE);
            tvNotifBadge.setText(count > 99 ? "99+" : String.valueOf(count));
        } else {
            tvNotifBadge.setVisibility(View.GONE);
        }
    }

    // ── Conversion ────────────────────────────────────────────────────────────

    private List<EventCardItem> toCardItems(List<FirestoreEvent> events) {
        // Sort by event date ascending (earliest first); events with no date go to the end
        List<FirestoreEvent> sorted = new ArrayList<>(events);
        Collections.sort(sorted, (a, b) -> {
            long da = a.getDateEpoch(), db = b.getDateEpoch();
            if (da == 0 && db == 0) return 0;
            if (da == 0) return 1;
            if (db == 0) return -1;
            return Long.compare(da, db);
        });

        List<EventCardItem> cards = new ArrayList<>();
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("MMM d, yyyy - hh:mm a");
        events = sorted;
        for (FirestoreEvent e : events) {
            Category cat = parseCategory(e.getCategory());
            String catLabel = formatCategory(e.getCategory());
            String dateTime = "";
            if (e.getDateEpoch() > 0) {
                LocalDateTime ldt = Instant.ofEpochMilli(e.getDateEpoch())
                        .atZone(ZoneId.systemDefault()).toLocalDateTime();
                dateTime = ldt.format(fmt);
            }
            boolean almostFull = e.getCapacity() > 0
                    && e.getSignupsCount() >= (int)(e.getCapacity() * 0.85);
            String statusLabel = almostFull ? "Almost Full" : null;

            cards.add(new EventCardItem(
                    e.getId(),
                    e.getTitle(),
                    "by " + (e.getOrganiserName() != null ? e.getOrganiserName() : ""),
                    dateTime,
                    e.getVenue() != null ? e.getVenue() : "",
                    e.getSignupsCount(),
                    catLabel,
                    cat,
                    statusLabel,
                    e.getImageUrl()
            ));
        }
        return cards;
    }

    private Category parseCategory(String raw) {
        if (raw == null) return Category.ACADEMIC;
        try { return Category.valueOf(raw); }
        catch (IllegalArgumentException e) { return Category.ACADEMIC; }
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

    // ── Filter ────────────────────────────────────────────────────────────────

    private void applyFilter() {
        List<EventCardItem> filtered = new ArrayList<>();
        for (EventCardItem item : allEvents) {
            boolean passesCategory;
            if (activeFilter == null) {
                passesCategory = true;
            } else if (activeFilter.equals("interests")) {
                passesCategory = userInterests.isEmpty() || userInterests.contains(item.category);
            } else {
                passesCategory = item.category.name().equals(activeFilter);
            }

            boolean passesSearch = searchQuery.isEmpty()
                    || item.title.toLowerCase().contains(searchQuery)
                    || item.organizer.toLowerCase().contains(searchQuery)
                    || item.venue.toLowerCase().contains(searchQuery);

            if (passesCategory && passesSearch) filtered.add(item);
        }
        adapter.setItems(filtered);
    }
}
