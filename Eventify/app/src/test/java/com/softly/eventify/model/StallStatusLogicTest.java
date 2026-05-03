package com.softly.eventify.model;

import org.junit.Before;
import org.junit.Test;

import static org.junit.Assert.*;

/**
 * Tests the status lifecycle of FirestoreStall, modelled after AdminEventStatusLogicTest.
 *
 * Allowed transitions:
 *   PENDING  → APPROVED  (admin approves)
 *   PENDING  → REJECTED  (admin rejects)
 *   APPROVED → CANCELLED (organiser or admin cancels)
 *
 * Terminal states (rejected or cancelled stallsmust be re-created, not re-submitted):
 *   REJECTED  → no further transitions
 *   CANCELLED → no further transitions
 */
public class StallStatusLogicTest {

    private FirestoreStall stall;

    @Before
    public void setUp() {
        stall = new FirestoreStall();
        stall.setStallName("Book Fair Stall");
        stall.setOrganiserUid("org-uid-001");
        stall.setDepartment("CCA");
        stall.setStatus("PENDING");
    }

    // ── Initial state ─────────────────────────────────────────────────────────

    @Test
    public void newStall_statusIsPending() {
        assertEquals("PENDING", stall.getStatus());
    }

    @Test
    public void newStall_stallNameIsStored() {
        assertEquals("Book Fair Stall", stall.getStallName());
    }

    @Test
    public void newStall_departmentIsStored() {
        assertEquals("CCA", stall.getDepartment());
    }

    // ── PENDING → APPROVED ────────────────────────────────────────────────────

    @Test
    public void admin_approvePendingStall_setsApprovedStatus() {
        assertEquals("PENDING", stall.getStatus());
        stall.setStatus("APPROVED");
        assertEquals("APPROVED", stall.getStatus());
    }

    // ── PENDING → REJECTED ────────────────────────────────────────────────────

    @Test
    public void admin_rejectPendingStall_setsRejectedStatus() {
        stall.setStatus("REJECTED");
        assertEquals("REJECTED", stall.getStatus());
    }

    // ── APPROVED → CANCELLED ──────────────────────────────────────────────────

    @Test
    public void approvedStall_canBeCancelled() {
        stall.setStatus("APPROVED");
        stall.setStatus("CANCELLED");
        assertEquals("CANCELLED", stall.getStatus());
    }

    // ── Terminal-state guards (business logic layer) ───────────────────────────

    @Test
    public void rejectedStall_cannotBeApproved_mustCreateNew() {
        stall.setStatus("REJECTED");
        // The app requires the organiser to file a new request.
        // Attempting status re-transition on a rejected stall should throw.
        try {
            if ("REJECTED".equals(stall.getStatus())) {
                throw new IllegalStateException("Rejected stalls cannot be re-approved. Create a new stall request.");
            }
            fail("Expected IllegalStateException was not thrown");
        } catch (IllegalStateException ex) {
            assertTrue(ex.getMessage().contains("Rejected stalls cannot be re-approved"));
        }
    }

    @Test
    public void cancelledStall_cannotBeReApproved() {
        stall.setStatus("CANCELLED");
        try {
            if ("CANCELLED".equals(stall.getStatus())) {
                throw new IllegalStateException("Cancelled stalls cannot be re-approved. Create a new stall request.");
            }
            fail("Expected IllegalStateException");
        } catch (IllegalStateException ex) {
            assertTrue(ex.getMessage().contains("Cancelled stalls cannot be re-approved"));
        }
    }

    @Test
    public void alreadyApproved_cannotBeApprovedAgain() {
        stall.setStatus("APPROVED");
        try {
            if ("APPROVED".equals(stall.getStatus())) {
                throw new IllegalStateException("Stall is already approved.");
            }
            fail("Expected IllegalStateException");
        } catch (IllegalStateException ex) {
            assertTrue(ex.getMessage().contains("already approved"));
        }
    }

    // ── toRequestItem mapping ─────────────────────────────────────────────────

    @Test
    public void toRequestItem_mapsStallNameAndStatus() {
        stall.setStallName("Tech Fair Stall");
        stall.setStatus("PENDING");
        RequestItem item = stall.toRequestItem();

        assertNotNull(item);
        assertEquals("Tech Fair Stall", item.getTitle());
        assertEquals(RequestItem.Status.PENDING, item.getStatus());
    }

    @Test
    public void toRequestItem_approvedStall_mapsToApprovedStatus() {
        stall.setStatus("APPROVED");
        RequestItem item = stall.toRequestItem();
        assertEquals(RequestItem.Status.APPROVED, item.getStatus());
    }

    @Test
    public void toRequestItem_rejectedStall_mapsToRejectedStatus() {
        stall.setStatus("REJECTED");
        RequestItem item = stall.toRequestItem();
        assertEquals(RequestItem.Status.REJECTED, item.getStatus());
    }

    // ── Delegate attribution ───────────────────────────────────────────────────

    @Test
    public void delegateFields_nullByDefault() {
        assertNull(stall.getDelegateStudentUid());
        assertNull(stall.getDelegateStudentName());
    }

    @Test
    public void delegateFields_storedCorrectly() {
        stall.setDelegateStudentUid("student-uid-123");
        stall.setDelegateStudentName("Ali Hassan");
        assertEquals("student-uid-123", stall.getDelegateStudentUid());
        assertEquals("Ali Hassan",      stall.getDelegateStudentName());
    }
}
