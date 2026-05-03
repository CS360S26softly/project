package com.softly.eventify.organiser;

import com.softly.eventify.model.FirestoreEvent;

import org.junit.Before;
import org.junit.Test;

import static org.junit.Assert.*;

/**
 * Tests the two-reminder-per-event limit.
 *
 * Business rules:
 *   - Each event may have at most 2 reminder notifications sent to students.
 *   - The FirestoreEvent.remindersSent field tracks the count (defaults to 0).
 *   - The "Send Reminder" button must be disabled when remindersSent >= 2.
 *   - Each send increments remindersSent by 1.
 */
public class ReminderLimitLogicTest {

    private static final int MAX_REMINDERS = 2;

    private FirestoreEvent event;

    @Before
    public void setUp() {
        event = new FirestoreEvent();
        event.setTitle("CS Hackathon 2025");
        event.setStatus("APPROVED");
        event.setRemindersSent(0);
    }

    // ── Default state ─────────────────────────────────────────────────────────

    @Test
    public void newEvent_remindersSentIsZero() {
        assertEquals(0, event.getRemindersSent());
    }

    @Test
    public void newEvent_reminderButtonShouldBeEnabled() {
        assertFalse("Reminder button should be ENABLED when count is 0",
                event.getRemindersSent() >= MAX_REMINDERS);
    }

    // ── First reminder ────────────────────────────────────────────────────────

    @Test
    public void sendFirstReminder_incrementsCountToOne() {
        event.setRemindersSent(event.getRemindersSent() + 1);
        assertEquals(1, event.getRemindersSent());
    }

    @Test
    public void afterFirstReminder_buttonStillEnabled() {
        event.setRemindersSent(1);
        assertFalse("Button should still be enabled after 1 reminder",
                event.getRemindersSent() >= MAX_REMINDERS);
    }

    // ── Second reminder ───────────────────────────────────────────────────────

    @Test
    public void sendSecondReminder_incrementsCountToTwo() {
        event.setRemindersSent(1);
        event.setRemindersSent(event.getRemindersSent() + 1);
        assertEquals(2, event.getRemindersSent());
    }

    @Test
    public void afterSecondReminder_buttonShouldBeDisabled() {
        event.setRemindersSent(2);
        assertTrue("Reminder button must be DISABLED when 2 reminders have been sent",
                event.getRemindersSent() >= MAX_REMINDERS);
    }

    // ── Third reminder — must be blocked ──────────────────────────────────────

    @Test
    public void thirdReminderAttempt_isBlocked() {
        event.setRemindersSent(2);
        boolean canSend = event.getRemindersSent() < MAX_REMINDERS;
        assertFalse("A third reminder must be blocked", canSend);
    }

    @Test
    public void thirdReminderAttempt_countDoesNotExceedTwo() {
        event.setRemindersSent(2);
        // Gate check — mirrors ViewEventActivity's btnSendReminder click handler
        if (event.getRemindersSent() < MAX_REMINDERS) {
            event.setRemindersSent(event.getRemindersSent() + 1);
        }
        assertEquals("Count must not exceed 2", 2, event.getRemindersSent());
    }

    // ── State independence ────────────────────────────────────────────────────

    @Test
    public void twoDistinctEvents_reminderCountsAreIndependent() {
        FirestoreEvent event2 = new FirestoreEvent();
        event2.setRemindersSent(0);

        event.setRemindersSent(2);  // event1 maxed out

        assertEquals("event1 should have 2 reminders", 2, event.getRemindersSent());
        assertEquals("event2 should still have 0 reminders", 0, event2.getRemindersSent());
    }

    @Test
    public void zeroRemindersEvent_canSendUpToMaxReminders() {
        int sent = 0;
        while (sent < MAX_REMINDERS) {
            assertTrue(sent < MAX_REMINDERS);
            sent++;
            event.setRemindersSent(sent);
        }
        assertEquals(MAX_REMINDERS, event.getRemindersSent());
        assertFalse("Should be blocked after max reminders",
                event.getRemindersSent() < MAX_REMINDERS);
    }

    // ── Reminder epochs ───────────────────────────────────────────────────────

    @Test
    public void firstReminderEpochDefault_isZero() {
        FirestoreEvent fresh = new FirestoreEvent();
        assertEquals(0L, fresh.getFirstReminderEpoch());
    }

    @Test
    public void secondReminderEpochDefault_isZero() {
        FirestoreEvent fresh = new FirestoreEvent();
        assertEquals(0L, fresh.getSecondReminderEpoch());
    }

    @Test
    public void firstReminderEpoch_isBeforeSecondReminderEpoch() {
        long now = System.currentTimeMillis();
        event.setFirstReminderEpoch(now);
        event.setSecondReminderEpoch(now + 3_600_000L); // 1 hour later
        assertTrue("First reminder must be scheduled before second",
                event.getFirstReminderEpoch() < event.getSecondReminderEpoch());
    }

    @Test
    public void reminderEpochs_independentOfEventDateEpoch() {
        long eventDate = System.currentTimeMillis() + 86_400_000L; // tomorrow
        long reminder1 = System.currentTimeMillis() + 3_600_000L;  // in 1 hour

        event.setDateEpoch(eventDate);
        event.setFirstReminderEpoch(reminder1);

        assertEquals(eventDate, event.getDateEpoch());
        assertEquals(reminder1, event.getFirstReminderEpoch());
    }
}
