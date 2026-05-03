package com.softly.eventify.organiser;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.softly.eventify.R;
import com.softly.eventify.model.FirestoreEvent;
import com.softly.eventify.service.FirestoreEventRepository;
import com.softly.eventify.view.BarChartView;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Organiser analytics fragment that visualises event performance (signups, ratings) using BarChartView.
 */
public class AnalyticsFragment extends Fragment {

    private TextView     tvTotalEvents, tvTotalRsvps, tvFillRate, tvPublished, tvPending;
    private BarChartView barChartView;
    private LinearLayout eventPerformanceContainer;

    private final FirestoreEventRepository repository = FirestoreEventRepository.getInstance();

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.organiser_fragment_analytics, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        view.findViewById(R.id.btnHeaderNotification).setOnClickListener(v ->
                startActivity(new Intent(requireContext(), OrganiserNotificationsActivity.class)));

        tvTotalEvents            = view.findViewById(R.id.tvTotalEvents);
        tvTotalRsvps             = view.findViewById(R.id.tvTotalRsvps);
        tvFillRate               = view.findViewById(R.id.tvFillRate);
        tvPublished              = view.findViewById(R.id.tvPublished);
        tvPending                = view.findViewById(R.id.tvPending);
        barChartView             = view.findViewById(R.id.barChartView);
        eventPerformanceContainer = view.findViewById(R.id.eventPerformanceContainer);

        loadAnalytics();
    }

    @Override
    public void onResume() {
        super.onResume();
        loadAnalytics();
    }

    // ── Data loading ──────────────────────────────────────────────────────────

    private void loadAnalytics() {
        String uid = OrganiserSession.getInstance().getUid();
        if (uid == null) return;

        repository.getOrganiserEvents(uid, new FirestoreEventRepository.OnEventsLoadedCallback() {
            @Override
            public void onSuccess(List<FirestoreEvent> events) {
                if (!isAdded()) return;
                renderStats(events);

                // Only show approved/completed events in chart and performance list
                List<FirestoreEvent> chartEvents = events.stream()
                        .filter(e -> "APPROVED".equals(e.getStatus())
                                || "COMPLETED".equals(e.getStatus()))
                        .sorted(Comparator.comparingInt(FirestoreEvent::getSignupsCount).reversed())
                        .collect(Collectors.toList());

                renderBarChart(chartEvents);
                renderPerformanceList(chartEvents);
            }

            @Override
            public void onFailure(String message) {
                // Leave the views at their default empty state
            }
        });
    }

    // ── Summary stats ─────────────────────────────────────────────────────────

    private void renderStats(List<FirestoreEvent> all) {
        int totalEvents = all.size();
        int published   = (int) all.stream().filter(e -> "APPROVED".equals(e.getStatus())).count();
        int pending     = (int) all.stream().filter(e -> "PENDING".equals(e.getStatus())).count();
        int totalRsvps  = all.stream().mapToInt(FirestoreEvent::getSignupsCount).sum();

        // Average fill rate across approved/completed events
        List<FirestoreEvent> fillable = all.stream()
                .filter(e -> "APPROVED".equals(e.getStatus()) || "COMPLETED".equals(e.getStatus()))
                .filter(e -> e.getCapacity() > 0)
                .collect(Collectors.toList());
        String fillRateStr = "—";
        if (!fillable.isEmpty()) {
            double avg = fillable.stream()
                    .mapToDouble(e -> (double) e.getSignupsCount() / e.getCapacity() * 100)
                    .average()
                    .orElse(0);
            fillRateStr = String.format("%.0f%%", avg);
        }

        tvTotalEvents.setText(String.valueOf(totalEvents));
        tvTotalRsvps.setText(String.valueOf(totalRsvps));
        tvFillRate.setText(fillRateStr);
        tvPublished.setText(String.valueOf(published));
        tvPending.setText(String.valueOf(pending));
    }

    // ── Bar chart ──────────────────────────────────────────────────────────────

    private void renderBarChart(List<FirestoreEvent> events) {
        if (events.isEmpty()) {
            barChartView.setData(new ArrayList<>());
            return;
        }
        List<BarChartView.Entry> entries = new ArrayList<>();
        int limit = Math.min(events.size(), 5);
        for (int i = 0; i < limit; i++) {
            FirestoreEvent e = events.get(i);
            entries.add(new BarChartView.Entry(truncate(e.getTitle(), 12), e.getSignupsCount()));
        }
        barChartView.setData(entries);
    }

    // ── Performance list ───────────────────────────────────────────────────────

    private void renderPerformanceList(List<FirestoreEvent> events) {
        eventPerformanceContainer.removeAllViews();
        LayoutInflater inflater = LayoutInflater.from(requireContext());

        for (FirestoreEvent event : events) {
            View item = inflater.inflate(
                    R.layout.organiser_item_performance, eventPerformanceContainer, false);

            ((TextView) item.findViewById(R.id.tvPerfEventName)).setText(event.getTitle());
            ((TextView) item.findViewById(R.id.tvPerfCapacity))
                    .setText(event.getSignupsCount() + "/" + event.getCapacity());

            ProgressBar pb = item.findViewById(R.id.progressBar);
            pb.setMax(Math.max(event.getCapacity(), 1));
            pb.setProgress(event.getSignupsCount());

            eventPerformanceContainer.addView(item);
        }
    }

    // ── Helper ────────────────────────────────────────────────────────────────

    private String truncate(String s, int maxLen) {
        if (s == null) return "";
        return s.length() <= maxLen ? s : s.substring(0, maxLen - 1) + "…";
    }
}
