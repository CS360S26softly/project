package com.softly.eventify.admin;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.firestore.ListenerRegistration;
import com.softly.eventify.R;
import com.softly.eventify.admin.adapter.AdminEventRequestAdapter;
import com.softly.eventify.model.FirestoreEvent;
import com.softly.eventify.service.FirestoreEventRepository;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * Admin fragment showing events scheduled for today, populated via a real-time Firestore listener.
 */
public class DailyFragment extends Fragment {

    private TextView  tvDateLabel, tvDateSub, tvEmpty;
    private RecyclerView rvDailyEvents;
    private AdminEventRequestAdapter adapter;

    private LocalDate selectedDate = LocalDate.now();
    private List<FirestoreEvent> allApprovedEvents = new ArrayList<>();
    private ListenerRegistration eventsListener;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.admin_fragment_daily, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        tvDateLabel   = view.findViewById(R.id.tvDateLabel);
        tvDateSub     = view.findViewById(R.id.tvDateSub);
        tvEmpty       = view.findViewById(R.id.tvEmpty);
        rvDailyEvents = view.findViewById(R.id.rvDailyEvents);

        adapter = new AdminEventRequestAdapter();
        adapter.setOnItemClickListener(event -> {
            Intent intent = new Intent(requireContext(), AdminEventDetailActivity.class);
            intent.putExtra(AdminEventDetailActivity.EXTRA_EVENT_ID, event.getId());
            startActivity(intent);
        });
        rvDailyEvents.setLayoutManager(new LinearLayoutManager(requireContext()));
        rvDailyEvents.setAdapter(adapter);

        view.findViewById(R.id.ivPrevDay).setOnClickListener(v -> {
            selectedDate = selectedDate.minusDays(1);
            updateDateHeader();
            filterForSelectedDate();
        });
        view.findViewById(R.id.ivNextDay).setOnClickListener(v -> {
            selectedDate = selectedDate.plusDays(1);
            updateDateHeader();
            filterForSelectedDate();
        });

        updateDateHeader();
        attachEventsListener();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (eventsListener != null) { eventsListener.remove(); eventsListener = null; }
    }

    // ── Date header ───────────────────────────────────────────────────────────

    private void updateDateHeader() {
        LocalDate today    = LocalDate.now();
        LocalDate tomorrow = today.plusDays(1);
        LocalDate yesterday = today.minusDays(1);

        String label;
        if (selectedDate.equals(today))     label = "Today";
        else if (selectedDate.equals(tomorrow))  label = "Tomorrow";
        else if (selectedDate.equals(yesterday)) label = "Yesterday";
        else label = selectedDate.format(DateTimeFormatter.ofPattern("EEEE"));

        tvDateLabel.setText(label);
        tvDateSub.setText(selectedDate.format(DateTimeFormatter.ofPattern("MMMM d, yyyy")));
    }

    // ── Firestore ─────────────────────────────────────────────────────────────

    private void attachEventsListener() {
        eventsListener = FirestoreEventRepository.getInstance()
                .listenToApprovedEvents(new FirestoreEventRepository.OnEventsLoadedCallback() {
                    @Override public void onSuccess(List<FirestoreEvent> events) {
                        if (getContext() == null) return;
                        allApprovedEvents = new ArrayList<>(events);
                        filterForSelectedDate();
                    }
                    @Override public void onFailure(String message) {
                        if (getContext() == null) return;
                        showEmpty(true);
                    }
                });
    }

    private void filterForSelectedDate() {
        List<FirestoreEvent> filtered = new ArrayList<>();
        ZoneId zone = ZoneId.systemDefault();

        for (FirestoreEvent event : allApprovedEvents) {
            if (event.getDateEpoch() <= 0) continue;
            LocalDate startDate = Instant.ofEpochMilli(event.getDateEpoch())
                    .atZone(zone).toLocalDate();
            LocalDate endDate = event.getEndDateEpoch() > 0
                    ? Instant.ofEpochMilli(event.getEndDateEpoch()).atZone(zone).toLocalDate()
                    : startDate;

            if (!selectedDate.isBefore(startDate) && !selectedDate.isAfter(endDate)) {
                filtered.add(event);
            }
        }

        adapter.setEvents(filtered);
        showEmpty(filtered.isEmpty());
    }

    private void showEmpty(boolean empty) {
        tvEmpty.setVisibility(empty ? View.VISIBLE : View.GONE);
        rvDailyEvents.setVisibility(empty ? View.GONE : View.VISIBLE);
    }
}
