package com.softly.eventify;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import com.softly.eventify.model.FirestoreEvent;

import org.junit.Test;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * US-04 — Sort Events by Date
 *
 * Verifies the sort comparator used in ExploreFragment.toCardItems():
 * events are ordered by dateEpoch ascending; events with dateEpoch == 0 go to the end.
 */
public class SortByDateLogicTest {

    // ── Helpers ───────────────────────────────────────────────────────────────

    private static long toEpoch(int year, int month, int day, int hour, int minute) {
        return LocalDateTime.of(year, month, day, hour, minute)
                .atZone(ZoneId.systemDefault())
                .toInstant()
                .toEpochMilli();
    }

    private static FirestoreEvent event(String title, long dateEpoch) {
        FirestoreEvent e = new FirestoreEvent();
        e.setTitle(title);
        e.setDateEpoch(dateEpoch);
        return e;
    }

    /**
     * Mirrors the sort comparator in ExploreFragment.toCardItems():
     * ascending by dateEpoch; zero-epoch events go last.
     */
    private static List<FirestoreEvent> sortByDate(List<FirestoreEvent> input) {
        List<FirestoreEvent> sorted = new ArrayList<>(input);
        Collections.sort(sorted, (a, b) -> {
            long da = a.getDateEpoch(), db = b.getDateEpoch();
            if (da == 0 && db == 0) return 0;
            if (da == 0) return 1;
            if (db == 0) return -1;
            return Long.compare(da, db);
        });
        return sorted;
    }

    // ── Tests ─────────────────────────────────────────────────────────────────

    @Test
    public void sortByDate_ascending_earliestEventFirst() {
        List<FirestoreEvent> events = new ArrayList<>();
        events.add(event("March Event",    toEpoch(2026, 3, 15, 19, 0)));
        events.add(event("January Event",  toEpoch(2026, 1,  5, 10, 0)));
        events.add(event("February Event", toEpoch(2026, 2, 20, 14, 0)));

        List<FirestoreEvent> sorted = sortByDate(events);

        assertEquals("January Event",  sorted.get(0).getTitle());
        assertEquals("February Event", sorted.get(1).getTitle());
        assertEquals("March Event",    sorted.get(2).getTitle());
    }

    @Test
    public void sortByDate_zeroDatesGoToEnd() {
        List<FirestoreEvent> events = new ArrayList<>();
        events.add(event("No Date",     0));
        events.add(event("April Event", toEpoch(2026, 4, 10, 12, 0)));
        events.add(event("March Event", toEpoch(2026, 3,  5, 12, 0)));

        List<FirestoreEvent> sorted = sortByDate(events);

        assertEquals("March Event", sorted.get(0).getTitle());
        assertEquals("April Event", sorted.get(1).getTitle());
        assertEquals("No Date",     sorted.get(2).getTitle());
    }

    @Test
    public void sortByDate_multipleZeroDates_allGoToEnd() {
        List<FirestoreEvent> events = new ArrayList<>();
        events.add(event("No Date A", 0));
        events.add(event("No Date B", 0));
        events.add(event("Real Event", toEpoch(2026, 5, 1, 9, 0)));

        List<FirestoreEvent> sorted = sortByDate(events);

        assertEquals("Real Event", sorted.get(0).getTitle());
        assertEquals(0L, sorted.get(1).getDateEpoch());
        assertEquals(0L, sorted.get(2).getDateEpoch());
    }

    @Test
    public void sortByDate_allZeroDates_returnsSameSizeList() {
        List<FirestoreEvent> events = new ArrayList<>();
        events.add(event("Event A", 0));
        events.add(event("Event B", 0));

        List<FirestoreEvent> sorted = sortByDate(events);

        assertEquals(2, sorted.size());
    }

    @Test
    public void sortByDate_emptyList_returnsEmpty() {
        List<FirestoreEvent> sorted = sortByDate(new ArrayList<>());
        assertTrue(sorted.isEmpty());
    }

    @Test
    public void sortByDate_singleEvent_returnsSingleEvent() {
        List<FirestoreEvent> events = new ArrayList<>();
        events.add(event("Solo Event", toEpoch(2026, 5, 1, 12, 0)));

        List<FirestoreEvent> sorted = sortByDate(events);

        assertEquals(1, sorted.size());
        assertEquals("Solo Event", sorted.get(0).getTitle());
    }

    @Test
    public void sortByDate_doesNotMutateOriginalList() {
        List<FirestoreEvent> events = new ArrayList<>();
        FirestoreEvent later   = event("Later",   toEpoch(2026, 6, 1, 12, 0));
        FirestoreEvent earlier = event("Earlier", toEpoch(2026, 1, 1, 12, 0));
        events.add(later);
        events.add(earlier);

        sortByDate(events); // should not modify events

        assertEquals("Later",   events.get(0).getTitle());
        assertEquals("Earlier", events.get(1).getTitle());
    }

    @Test
    public void sortByDate_acrossYears_ordersCorrectly() {
        List<FirestoreEvent> events = new ArrayList<>();
        events.add(event("2027 Event", toEpoch(2027, 1, 1, 10, 0)));
        events.add(event("2025 Event", toEpoch(2025, 6, 1, 10, 0)));
        events.add(event("2026 Event", toEpoch(2026, 3, 1, 10, 0)));

        List<FirestoreEvent> sorted = sortByDate(events);

        assertEquals("2025 Event", sorted.get(0).getTitle());
        assertEquals("2026 Event", sorted.get(1).getTitle());
        assertEquals("2027 Event", sorted.get(2).getTitle());
    }
}
