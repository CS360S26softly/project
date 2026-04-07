package com.softly.eventify.organiser;

import static org.junit.Assert.assertEquals;

import com.softly.eventify.model.FirestoreEvent;

import org.junit.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * US-15 — View Event Analytics
 *
 * Tests the aggregation logic from AnalyticsFragment.renderStats():
 * total events, total RSVPs, published (APPROVED) count, pending count,
 * and average fill-rate across approved/completed events.
 */
public class AnalyticsLogicTest {

    // ── Inner helper class ────────────────────────────────────────────────────

    private static class AnalyticsStats {
        final int    totalEvents;
        final int    totalRsvps;
        final String fillRate;
        final int    published;
        final int    pending;

        AnalyticsStats(int totalEvents, int totalRsvps, String fillRate,
                       int published, int pending) {
            this.totalEvents = totalEvents;
            this.totalRsvps  = totalRsvps;
            this.fillRate    = fillRate;
            this.published   = published;
            this.pending     = pending;
        }
    }

    /**
     * Mirrors AnalyticsFragment.renderStats() — pure computation, no Android deps.
     */
    private static AnalyticsStats compute(List<FirestoreEvent> all) {
        int totalEvents = all.size();
        int published   = (int) all.stream()
                .filter(e -> "APPROVED".equals(e.getStatus())).count();
        int pending     = (int) all.stream()
                .filter(e -> "PENDING".equals(e.getStatus())).count();
        int totalRsvps  = all.stream().mapToInt(FirestoreEvent::getSignupsCount).sum();

        List<FirestoreEvent> fillable = all.stream()
                .filter(e -> "APPROVED".equals(e.getStatus())
                          || "COMPLETED".equals(e.getStatus()))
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

        return new AnalyticsStats(totalEvents, totalRsvps, fillRateStr, published, pending);
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private static FirestoreEvent makeEvent(String status, int signups, int capacity) {
        FirestoreEvent e = new FirestoreEvent();
        e.setStatus(status);
        e.setSignupsCount(signups);
        e.setCapacity(capacity);
        return e;
    }

    // ── Tests ─────────────────────────────────────────────────────────────────

    @Test
    public void totalEvents_countsAllRegardlessOfStatus() {
        List<FirestoreEvent> events = new ArrayList<>();
        events.add(makeEvent("APPROVED",  50, 100));
        events.add(makeEvent("PENDING",    0,  80));
        events.add(makeEvent("COMPLETED", 80,  80));

        assertEquals(3, compute(events).totalEvents);
    }

    @Test
    public void totalRsvps_sumsSignupsAcrossAllStatuses() {
        List<FirestoreEvent> events = new ArrayList<>();
        events.add(makeEvent("APPROVED",  30, 100));
        events.add(makeEvent("PENDING",    5,  50));
        events.add(makeEvent("COMPLETED", 20,  20));

        assertEquals(55, compute(events).totalRsvps);
    }

    @Test
    public void published_countsOnlyApprovedEvents() {
        List<FirestoreEvent> events = new ArrayList<>();
        events.add(makeEvent("APPROVED",  50, 100));
        events.add(makeEvent("APPROVED",  30,  60));
        events.add(makeEvent("PENDING",    0,  80));
        events.add(makeEvent("COMPLETED", 60,  60));

        assertEquals(2, compute(events).published);
    }

    @Test
    public void pending_countsOnlyPendingEvents() {
        List<FirestoreEvent> events = new ArrayList<>();
        events.add(makeEvent("PENDING",  0, 100));
        events.add(makeEvent("PENDING",  0,  50));
        events.add(makeEvent("APPROVED", 40, 50));

        assertEquals(2, compute(events).pending);
    }

    @Test
    public void fillRate_averageAcrossApprovedAndCompletedEvents() {
        List<FirestoreEvent> events = new ArrayList<>();
        events.add(makeEvent("APPROVED",  100, 100)); // 100%
        events.add(makeEvent("COMPLETED",  50, 100)); // 50%

        // average = (100 + 50) / 2 = 75%
        assertEquals("75%", compute(events).fillRate);
    }

    @Test
    public void fillRate_excludesPendingEvents() {
        List<FirestoreEvent> events = new ArrayList<>();
        events.add(makeEvent("PENDING",  10, 100)); // should be excluded
        events.add(makeEvent("APPROVED", 80, 100)); // 80%

        assertEquals("80%", compute(events).fillRate);
    }

    @Test
    public void fillRate_excludesEventsWithZeroCapacity() {
        List<FirestoreEvent> events = new ArrayList<>();
        events.add(makeEvent("APPROVED",  0,   0));  // capacity == 0, excluded
        events.add(makeEvent("APPROVED", 60, 100));  // 60%

        assertEquals("60%", compute(events).fillRate);
    }

    @Test
    public void fillRate_noApprovedOrCompletedEvents_returnsDash() {
        List<FirestoreEvent> events = new ArrayList<>();
        events.add(makeEvent("PENDING",  0, 50));
        events.add(makeEvent("REJECTED", 0, 50));

        assertEquals("—", compute(events).fillRate);
    }

    @Test
    public void fillRate_completedEventsContributeToAverage() {
        List<FirestoreEvent> events = new ArrayList<>();
        events.add(makeEvent("COMPLETED", 80, 100)); // 80%

        assertEquals("80%", compute(events).fillRate);
    }

    @Test
    public void allStats_emptyList_returnsZeroesAndDash() {
        AnalyticsStats stats = compute(new ArrayList<>());

        assertEquals(0,   stats.totalEvents);
        assertEquals(0,   stats.totalRsvps);
        assertEquals(0,   stats.published);
        assertEquals(0,   stats.pending);
        assertEquals("—", stats.fillRate);
    }

    @Test
    public void mixedStatusList_eachCountIsIndependent() {
        List<FirestoreEvent> events = new ArrayList<>();
        events.add(makeEvent("APPROVED",  40,  80)); // published
        events.add(makeEvent("APPROVED",  60, 100)); // published
        events.add(makeEvent("PENDING",    0,  50)); // pending
        events.add(makeEvent("COMPLETED", 80, 100)); // not pending, not published
        events.add(makeEvent("REJECTED",   0,  60)); // neither

        AnalyticsStats stats = compute(events);

        assertEquals(5,   stats.totalEvents);
        assertEquals(180, stats.totalRsvps);
        assertEquals(2,   stats.published);
        assertEquals(1,   stats.pending);
    }
}
