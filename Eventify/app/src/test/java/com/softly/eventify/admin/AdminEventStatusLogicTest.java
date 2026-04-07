package com.softly.eventify.admin;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import com.softly.eventify.model.Admin;
import com.softly.eventify.model.Event;
import com.softly.eventify.model.FirestoreEvent;
import com.softly.eventify.model.Organiser;
import com.softly.eventify.model.RequestItem;
import com.softly.eventify.model.enums.Department;
import com.softly.eventify.model.enums.EventStatus;

import org.junit.Before;
import org.junit.Test;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * US-20 — Approve or Reject Events
 *
 * Tests:
 *   (a) Admin domain model: happy-path approve and reject transitions.
 *   (b) Admin dashboard event-list filtering (Pending tab vs All tab).
 *   (c) FirestoreEvent → RequestItem conversion used in the admin request adapter.
 */
public class AdminEventStatusLogicTest {

    private Admin admin;
    private Organiser organiser;

    @Before
    public void setUp() {
        admin     = new Admin("admin@lums.edu.pk", "Campus Admin", "admin-pass", Department.CCA);
        organiser = new Organiser("org@lums.edu.pk", "SPADES", "pass", Department.CCA);
    }

    // ── Domain model: happy-path approve / reject ─────────────────────────────

    @Test
    public void admin_approveEvent_fromPending_setsApprovedStatus() {
        Event event = pendingEvent("Observatory Session");

        admin.approveEvent(event);

        assertEquals(EventStatus.APPROVED, event.getStatus());
    }

    @Test
    public void admin_rejectEvent_fromPending_setsRejectedStatus() {
        Event event = pendingEvent("Startup Weekend");

        admin.rejectEvent(event);

        assertEquals(EventStatus.REJECTED, event.getStatus());
    }

    @Test(expected = IllegalStateException.class)
    public void admin_approveEvent_alreadyApproved_throwsIllegalState() {
        Event event = pendingEvent("NSTC Session");
        admin.approveEvent(event);   // first approval is fine
        admin.approveEvent(event);   // second call must throw
    }

    @Test(expected = IllegalStateException.class)
    public void admin_rejectEvent_alreadyApproved_throwsIllegalState() {
        Event event = pendingEvent("LSS");
        admin.approveEvent(event);   // move to APPROVED
        admin.rejectEvent(event);    // cannot reject an approved event
    }

    @Test
    public void admin_finishEvent_fromApproved_setsCompletedStatus() {
        Event event = pendingEvent("PaFi");
        admin.approveEvent(event);

        admin.finishEvent(event);

        assertEquals(EventStatus.COMPLETED, event.getStatus());
    }

    // ── Dashboard event-list filtering ────────────────────────────────────────

    @Test
    public void filterPendingTab_returnsOnlyPendingEvents() {
        List<FirestoreEvent> all = new ArrayList<>();
        all.add(firestoreEvent("Startup Weekend",     "PENDING"));
        all.add(firestoreEvent("Observatory Session", "APPROVED"));
        all.add(firestoreEvent("NSTC Session",        "PENDING"));
        all.add(firestoreEvent("LSS",                 "COMPLETED"));

        List<FirestoreEvent> pending = all.stream()
                .filter(e -> "PENDING".equalsIgnoreCase(e.getStatus()))
                .collect(Collectors.toList());

        assertEquals(2, pending.size());
        assertTrue(pending.stream().allMatch(e -> "PENDING".equalsIgnoreCase(e.getStatus())));
    }

    @Test
    public void filterPendingTab_noPendingEvents_returnsEmptyList() {
        List<FirestoreEvent> all = new ArrayList<>();
        all.add(firestoreEvent("Event A", "APPROVED"));
        all.add(firestoreEvent("Event B", "COMPLETED"));

        List<FirestoreEvent> pending = all.stream()
                .filter(e -> "PENDING".equalsIgnoreCase(e.getStatus()))
                .collect(Collectors.toList());

        assertTrue(pending.isEmpty());
    }

    @Test
    public void allEventsTab_includesEveryEvent() {
        List<FirestoreEvent> all = new ArrayList<>();
        all.add(firestoreEvent("Event A", "APPROVED"));
        all.add(firestoreEvent("Event B", "PENDING"));
        all.add(firestoreEvent("Event C", "REJECTED"));

        // "All" tab shows every event without filtering
        assertEquals(3, all.size());
    }

    @Test
    public void pendingTabCount_matchesPendingEventsInAllTab() {
        List<FirestoreEvent> all = new ArrayList<>();
        all.add(firestoreEvent("Event A", "PENDING"));
        all.add(firestoreEvent("Event B", "APPROVED"));
        all.add(firestoreEvent("Event C", "PENDING"));

        long pendingCount = all.stream()
                .filter(e -> "PENDING".equalsIgnoreCase(e.getStatus()))
                .count();

        assertEquals(2, pendingCount);
    }

    // ── FirestoreEvent → RequestItem conversion ───────────────────────────────

    @Test
    public void firestoreEvent_toRequestItem_pendingStatus_mapsCorrectly() {
        FirestoreEvent event = firestoreEvent("NSTC Session", "PENDING");
        event.setVenue("SSE Seminar Hall");
        event.setSignupsCount(58);
        event.setCapacity(100);

        RequestItem item = event.toRequestItem();

        assertEquals(RequestItem.Status.PENDING, item.getStatus());
        assertEquals(RequestItem.Type.EVENT,     item.getType());
        assertEquals("NSTC Session",             item.getTitle());
        assertEquals(58,                         item.getSignups());
        assertEquals(100,                        item.getCapacity());
    }

    @Test
    public void firestoreEvent_toRequestItem_approvedStatus_mapsCorrectly() {
        FirestoreEvent event = firestoreEvent("Startup Weekend", "APPROVED");
        event.setSignupsCount(150);
        event.setCapacity(160);

        RequestItem item = event.toRequestItem();

        assertEquals(RequestItem.Status.APPROVED, item.getStatus());
        assertEquals(150,                         item.getSignups());
        assertEquals(160,                         item.getCapacity());
    }

    @Test
    public void firestoreEvent_toRequestItem_unknownStatus_defaultsToPending() {
        FirestoreEvent event = firestoreEvent("Unknown Event", "BOGUS_STATUS");

        RequestItem item = event.toRequestItem();

        // FirestoreEvent.toRequestItem() falls back to PENDING on unknown status
        assertEquals(RequestItem.Status.PENDING, item.getStatus());
    }

    @Test
    public void firestoreEvent_toRequestItem_nullTitle_usesEmptyString() {
        FirestoreEvent event = new FirestoreEvent();
        event.setStatus("PENDING");
        // title intentionally left null

        RequestItem item = event.toRequestItem();

        assertEquals("", item.getTitle());
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private Event pendingEvent(String title) {
        return new Event.Builder(
                title,
                LocalDateTime.of(2026, 3, 15, 18, 0),
                organiser
        ).build();
    }

    private static FirestoreEvent firestoreEvent(String title, String status) {
        FirestoreEvent e = new FirestoreEvent();
        e.setTitle(title);
        e.setStatus(status);
        return e;
    }
}
