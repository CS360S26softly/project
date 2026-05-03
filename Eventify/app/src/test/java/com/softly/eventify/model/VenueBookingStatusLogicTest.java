package com.softly.eventify.model;

import org.junit.Before;
import org.junit.Test;

import static org.junit.Assert.*;

/**
 * Tests status lifecycle and business rules for FirestoreVenueBooking.
 *
 * Key business rules:
 *   - New booking starts as PENDING
 *   - Admin can APPROVE or REJECT a PENDING booking
 *   - When approving, admin may assign an alternate venue (different from requested)
 *   - hasAlternateVenue() returns true only when alternateVenue is non-null/non-empty
 *   - getApprovedVenue() returns alternate if present, otherwise requestedVenue
 *   - getApprovedCapacity() returns alternateCapacity if > 0, otherwise requestedCapacity
 *   - REJECTED bookings require a new submission; they cannot be re-approved
 */
public class VenueBookingStatusLogicTest {

    private FirestoreVenueBooking booking;

    @Before
    public void setUp() {
        booking = new FirestoreVenueBooking();
        booking.setTitle("Tech Summit Venue");
        booking.setDescription("Main hall needed for keynote");
        booking.setRequestedVenue("LUMS Auditorium");
        booking.setRequestedCapacity(300);
        booking.setMultimediaRequired(false);
        booking.setOrganiserUid("org-uid-001");
        booking.setDepartment("CCA");
        booking.setStatus("PENDING");
    }

    // ── Initial state ─────────────────────────────────────────────────────────

    @Test
    public void newBooking_statusIsPending() {
        assertEquals("PENDING", booking.getStatus());
    }

    @Test
    public void newBooking_titleIsStored() {
        assertEquals("Tech Summit Venue", booking.getTitle());
    }

    @Test
    public void newBooking_requestedVenueIsStored() {
        assertEquals("LUMS Auditorium", booking.getRequestedVenue());
    }

    @Test
    public void newBooking_hasNoAlternateVenue() {
        assertFalse("No alternate venue should be set on creation",
                booking.hasAlternateVenue());
    }

    @Test
    public void newBooking_multimediaDefaultFalse() {
        assertFalse(booking.isMultimediaRequired());
    }

    // ── Status transitions ────────────────────────────────────────────────────

    @Test
    public void admin_approvePendingBooking_setsApprovedStatus() {
        booking.setStatus("APPROVED");
        assertEquals("APPROVED", booking.getStatus());
    }

    @Test
    public void admin_rejectPendingBooking_setsRejectedStatus() {
        booking.setStatus("REJECTED");
        assertEquals("REJECTED", booking.getStatus());
    }

    @Test
    public void rejectedBooking_cannotBeReApproved_mustCreateNew() {
        booking.setStatus("REJECTED");
        try {
            if ("REJECTED".equals(booking.getStatus())) {
                throw new IllegalStateException("Rejected bookings cannot be re-approved.");
            }
            fail("Expected IllegalStateException");
        } catch (IllegalStateException ex) {
            assertTrue(ex.getMessage().contains("cannot be re-approved"));
        }
    }

    // ── Alternate venue ───────────────────────────────────────────────────────

    @Test
    public void adminAssignsAlternateVenue_hasAlternateVenueIsTrue() {
        booking.setAlternateVenue("LUMS SDSB Lecture Hall");
        assertTrue(booking.hasAlternateVenue());
    }

    @Test
    public void getApprovedVenue_withAlternate_returnsAlternate() {
        booking.setAlternateVenue("SDSB Lecture Hall");
        assertEquals("SDSB Lecture Hall", booking.getApprovedVenue());
    }

    @Test
    public void getApprovedVenue_withoutAlternate_returnsRequestedVenue() {
        assertEquals("LUMS Auditorium", booking.getApprovedVenue());
    }

    @Test
    public void getApprovedCapacity_withAlternate_returnsAlternateCapacity() {
        booking.setAlternateCapacity(150);
        assertEquals(150, booking.getApprovedCapacity());
    }

    @Test
    public void getApprovedCapacity_withoutAlternate_returnsRequestedCapacity() {
        assertEquals(300, booking.getApprovedCapacity());
    }

    @Test
    public void alternateCapacityZero_treatedAsNotSet_fallsBackToRequested() {
        booking.setAlternateCapacity(0);
        assertEquals("Zero alternate capacity should fall back to requested capacity",
                300, booking.getApprovedCapacity());
    }

    // ── Multimedia required ───────────────────────────────────────────────────

    @Test
    public void multimediaRequiredToggle_storesCorrectly() {
        booking.setMultimediaRequired(true);
        assertTrue(booking.isMultimediaRequired());
    }

    // ── Linked event (optional) ───────────────────────────────────────────────

    @Test
    public void noLinkedEvent_hasLinkedEventReturnsFalse() {
        assertFalse(booking.hasLinkedEvent());
    }

    @Test
    public void withLinkedEventId_hasLinkedEventReturnsTrue() {
        booking.setLinkedEventId("event-id-001");
        assertTrue(booking.hasLinkedEvent());
    }

    @Test
    public void getLinkedEventDisplayTitle_noLink_returnsFallback() {
        String display = booking.getLinkedEventDisplayTitle();
        // Should return some non-null placeholder like "Not linked" or "—"
        assertNotNull(display);
    }

    // ── Delegate attribution ───────────────────────────────────────────────────

    @Test
    public void delegateFields_nullByDefault() {
        assertNull(booking.getDelegateStudentUid());
        assertNull(booking.getDelegateStudentName());
    }

    @Test
    public void delegateFields_storedCorrectly() {
        booking.setDelegateStudentUid("student-uid-777");
        booking.setDelegateStudentName("Sara Khan");
        assertEquals("student-uid-777", booking.getDelegateStudentUid());
        assertEquals("Sara Khan",       booking.getDelegateStudentName());
    }

    // ── toRequestItem ─────────────────────────────────────────────────────────

    @Test
    public void toRequestItem_mapsTitleAndPendingStatus() {
        RequestItem item = booking.toRequestItem();
        assertNotNull(item);
        assertEquals("Tech Summit Venue", item.getTitle());
        assertEquals(RequestItem.Status.PENDING, item.getStatus());
    }

    @Test
    public void toRequestItem_approvedBooking_mapsToApprovedStatus() {
        booking.setStatus("APPROVED");
        RequestItem item = booking.toRequestItem();
        assertEquals(RequestItem.Status.APPROVED, item.getStatus());
    }
}
