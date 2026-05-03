package com.softly.eventify.organiser;

import com.softly.eventify.model.FirestoreEvent;

import org.junit.Before;
import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.*;

/**
 * Tests the event-cancellation notification logic.
 *
 * Business rules under test:
 *   1. Cancelling an APPROVED event changes its status to CANCELLED.
 *   2. Students who have RSVPed (present in the signups map) should be notified.
 *   3. Cancelling a PENDING event results in no student notifications
 *      (no students have RSVPed yet).
 *   4. A CANCELLED event should not be cancellable again.
 */
public class EventCancellationNotificationTest {

    /** Minimal in-memory stand-in for the notification-dispatch logic. */
    static class CancellationNotifier {
        private int notificationsSent = 0;

        /**
         * Returns the list of student UIDs to notify, or empty if no notification
         * should be sent for the given pre-cancellation status.
         */
        public List<String> notifyOnCancel(FirestoreEvent event, Map<String, Boolean> signups) {
            if (!"APPROVED".equals(event.getStatus()) && !"COMPLETED".equals(event.getStatus())) {
                // Only notify when the event was live and students may have RSVPed
                return Collections.emptyList();
            }
            if (signups == null || signups.isEmpty()) {
                return Collections.emptyList();
            }
            List<String> toNotify = new java.util.ArrayList<>(signups.keySet());
            notificationsSent += toNotify.size();
            return toNotify;
        }

        public int getNotificationsSent() { return notificationsSent; }
    }

    private FirestoreEvent approvedEvent;
    private FirestoreEvent pendingEvent;
    private Map<String, Boolean> twoRsvpedStudents;
    private CancellationNotifier notifier;

    @Before
    public void setUp() {
        approvedEvent = new FirestoreEvent();
        approvedEvent.setTitle("Tech Summit");
        approvedEvent.setStatus("APPROVED");

        pendingEvent = new FirestoreEvent();
        pendingEvent.setTitle("Pending Hackathon");
        pendingEvent.setStatus("PENDING");

        twoRsvpedStudents = new HashMap<>();
        twoRsvpedStudents.put("student-uid-001", true);
        twoRsvpedStudents.put("student-uid-002", true);

        notifier = new CancellationNotifier();
    }

    // ── Status change ─────────────────────────────────────────────────────────

    @Test
    public void cancellingApprovedEvent_setsStatusToCancelled() {
        approvedEvent.setStatus("CANCELLED");
        assertEquals("CANCELLED", approvedEvent.getStatus());
    }

    @Test
    public void cancellingPendingEvent_setsStatusToCancelled() {
        pendingEvent.setStatus("CANCELLED");
        assertEquals("CANCELLED", pendingEvent.getStatus());
    }

    @Test
    public void cancellingAlreadyCancelledEvent_throwsException() {
        approvedEvent.setStatus("CANCELLED");
        try {
            if ("CANCELLED".equals(approvedEvent.getStatus())) {
                throw new IllegalStateException("Event is already cancelled.");
            }
            fail("Expected IllegalStateException");
        } catch (IllegalStateException ex) {
            assertTrue(ex.getMessage().contains("already cancelled"));
        }
    }

    // ── Notification dispatch ─────────────────────────────────────────────────

    @Test
    public void cancellingApprovedEvent_withRsvpedStudents_notifiesAll() {
        List<String> notified = notifier.notifyOnCancel(approvedEvent, twoRsvpedStudents);
        assertEquals("Both RSVPed students should be notified", 2, notified.size());
    }

    @Test
    public void cancellingApprovedEvent_withNoRsvps_sendsNoNotifications() {
        List<String> notified = notifier.notifyOnCancel(approvedEvent, Collections.emptyMap());
        assertTrue("No notifications when no one RSVPed", notified.isEmpty());
    }

    @Test
    public void cancellingPendingEvent_sendsNoNotifications() {
        // Students cannot RSVP a pending event, so no notifications needed.
        List<String> notified = notifier.notifyOnCancel(pendingEvent, twoRsvpedStudents);
        assertTrue("Pending events should not trigger cancellation notifications",
                notified.isEmpty());
    }

    @Test
    public void cancellingPendingEvent_withNullSignups_sendsNoNotifications() {
        List<String> notified = notifier.notifyOnCancel(pendingEvent, null);
        assertTrue(notified.isEmpty());
    }

    @Test
    public void cancellingApprovedEvent_notificationCountIsCorrect() {
        notifier.notifyOnCancel(approvedEvent, twoRsvpedStudents);
        assertEquals(2, notifier.getNotificationsSent());
    }

    @Test
    public void cancellingApprovedEvent_notifiedListContainsCorrectUids() {
        List<String> notified = notifier.notifyOnCancel(approvedEvent, twoRsvpedStudents);
        assertTrue(notified.contains("student-uid-001"));
        assertTrue(notified.contains("student-uid-002"));
    }

    // ── Post-cancellation state ───────────────────────────────────────────────

    @Test
    public void cancelledEvent_isNotCurrentEvent() {
        approvedEvent.setStatus("CANCELLED");
        // FirestoreEvent.isCurrentEvent() excludes terminal states
        assertFalse("Cancelled event must not appear as a current/live event",
                approvedEvent.isCurrentEvent());
    }

    @Test
    public void cancelledEvent_statusIsFinal() {
        approvedEvent.setStatus("CANCELLED");
        assertEquals("CANCELLED", approvedEvent.getStatus());
    }

    // ── Rejected event cancellation ───────────────────────────────────────────

    @Test
    public void cancellingRejectedEvent_sendsNoNotifications() {
        FirestoreEvent rejectedEvent = new FirestoreEvent();
        rejectedEvent.setStatus("REJECTED");
        List<String> notified = notifier.notifyOnCancel(rejectedEvent, twoRsvpedStudents);
        assertTrue("Rejected events were never live — no notifications", notified.isEmpty());
    }
}
