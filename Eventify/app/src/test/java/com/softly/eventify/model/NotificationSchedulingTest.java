package com.softly.eventify.model;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import com.softly.eventify.model.enums.Department;

import org.junit.Before;
import org.junit.Test;

import java.time.LocalDateTime;

/**
 * US-16 — Schedule Event Notifications
 *
 * Tests:
 *   (a) FirestoreEvent reminder-epoch fields (firstReminderEpoch / secondReminderEpoch)
 *       used to schedule push notifications before an event.
 *   (b) Notification domain model lifecycle (initial UNREAD state, markRead, text updates).
 */
public class NotificationSchedulingTest {

    private Organiser organiser;

    @Before
    public void setUp() {
        organiser = new Organiser("org@lums.edu.pk", "SPADES", "pass", Department.CCA);
    }

    // ── FirestoreEvent reminder-epoch fields ──────────────────────────────────

    @Test
    public void firestoreEvent_reminderFields_defaultToZero() {
        FirestoreEvent event = new FirestoreEvent();

        assertEquals(0L, event.getFirstReminderEpoch());
        assertEquals(0L, event.getSecondReminderEpoch());
    }

    @Test
    public void firestoreEvent_setFirstReminderEpoch_isRetrievable() {
        long epoch = 1_700_000_000_000L;
        FirestoreEvent event = new FirestoreEvent();
        event.setFirstReminderEpoch(epoch);

        assertEquals(epoch, event.getFirstReminderEpoch());
    }

    @Test
    public void firestoreEvent_setSecondReminderEpoch_isRetrievable() {
        long epoch = 1_710_000_000_000L;
        FirestoreEvent event = new FirestoreEvent();
        event.setSecondReminderEpoch(epoch);

        assertEquals(epoch, event.getSecondReminderEpoch());
    }

    @Test
    public void firestoreEvent_firstReminderIsBeforeSecondReminder() {
        FirestoreEvent event = new FirestoreEvent();
        // First reminder: 2 days before; second reminder: 1 day before
        long twoDaysBefore = 1_700_000_000_000L;
        long oneDayBefore  = 1_700_086_400_000L; // +24 h
        event.setFirstReminderEpoch(twoDaysBefore);
        event.setSecondReminderEpoch(oneDayBefore);

        assertTrue(event.getSecondReminderEpoch() > event.getFirstReminderEpoch());
    }

    @Test
    public void firestoreEvent_reminderFieldsAreIndependentOfDateEpoch() {
        FirestoreEvent event = new FirestoreEvent();
        long eventDate   = 1_720_000_000_000L;
        long firstRemind = eventDate - 172_800_000L; // 2 days before
        event.setDateEpoch(eventDate);
        event.setFirstReminderEpoch(firstRemind);

        assertEquals(eventDate,   event.getDateEpoch());
        assertEquals(firstRemind, event.getFirstReminderEpoch());
        assertTrue(event.getFirstReminderEpoch() < event.getDateEpoch());
    }

    // ── Notification domain model ─────────────────────────────────────────────

    @Test
    public void notification_isUnreadByDefault() {
        Event event = new Event.Builder(
                "NSTC Session",
                LocalDateTime.of(2026, 4, 15, 10, 0),
                organiser
        ).build();

        Notification notification = new Notification(
                "Reminder: NSTC Session starts in 24 hours.",
                event,
                LocalDateTime.of(2026, 4, 14, 10, 0)
        );

        assertTrue(notification.isUnread());
        assertEquals(Notification.Status.UNREAD, notification.getStatus());
    }

    @Test
    public void notification_markRead_changesStatusToRead() {
        Event event = new Event.Builder(
                "Observatory Session",
                LocalDateTime.of(2026, 3, 15, 19, 0),
                organiser
        ).build();

        Notification notification = new Notification(
                "Stargazing event tonight — doors open at 7 PM.",
                event,
                LocalDateTime.of(2026, 3, 15, 9, 0)
        );

        notification.markRead();

        assertFalse(notification.isUnread());
        assertEquals(Notification.Status.READ, notification.getStatus());
    }

    @Test
    public void notification_idIsGeneratedAndNonNull() {
        Event event = new Event.Builder(
                "Startup Weekend",
                LocalDateTime.of(2026, 3, 8, 18, 30),
                organiser
        ).build();

        Notification notification = new Notification("Register now!", event,
                LocalDateTime.of(2026, 3, 6, 10, 0));

        assertNotNull(notification.getId());
    }

    @Test
    public void notification_reminderTextIsStoredAndUpdatable() {
        Event event = new Event.Builder(
                "LSS",
                LocalDateTime.of(2026, 8, 1, 9, 0),
                organiser
        ).build();

        Notification notification = new Notification(
                "Leadership Summit starts tomorrow.",
                event,
                LocalDateTime.of(2026, 7, 31, 10, 0)
        );

        assertEquals("Leadership Summit starts tomorrow.", notification.getNotificationText());

        notification.setNotificationText("Reminder: Leadership Summit in a few hours.");
        assertEquals("Reminder: Leadership Summit in a few hours.", notification.getNotificationText());
    }

    @Test
    public void notification_eventReferenceIsPreserved() {
        Event event = new Event.Builder(
                "Startup Weekend",
                LocalDateTime.of(2026, 3, 8, 18, 30),
                organiser
        ).build();

        Notification notification = new Notification(
                "Only 10 spots left!",
                event,
                LocalDateTime.of(2026, 3, 5, 10, 0)
        );

        assertEquals(event, notification.getEvent());
        assertEquals("Startup Weekend", notification.getEvent().getTitle());
    }

    @Test
    public void notification_schedulingTime_isPreserved() {
        Event event = new Event.Builder(
                "PaFi",
                LocalDateTime.of(2025, 12, 26, 10, 0),
                organiser
        ).build();

        LocalDateTime scheduledAt = LocalDateTime.of(2025, 12, 25, 8, 0);
        Notification notification = new Notification("PaFi starts tomorrow!", event, scheduledAt);

        assertEquals(scheduledAt, notification.getTime());
    }
}
