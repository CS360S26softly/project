package com.softly.eventify.organiser;

import com.softly.eventify.model.FirestoreEvent;
import com.softly.eventify.model.FirestorePRRequest;
import com.softly.eventify.model.FirestoreStall;
import com.softly.eventify.model.FirestoreVenueBooking;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import static org.junit.Assert.*;

/**
 * Tests the delegate (manager) access feature:
 *
 *   - An organiser grants named students full access to their account.
 *   - A delegate student switches to the organiser's portal via OrganiserSession.
 *   - Any request (event/stall/venue/PR) the delegate submits is tagged with
 *     delegateStudentUid + delegateStudentName — visible only to the organiser.
 *   - The public-facing side (student explore) never exposes this attribution.
 */
public class DelegateAccessLogicTest {

    private static final String ORGANISER_UID  = "org-uid-001";
    private static final String DELEGATE_UID   = "student-uid-999";
    private static final String DELEGATE_NAME  = "Novera Shahid";

    private OrganiserSession session;

    @Before
    public void setUp() {
        session = OrganiserSession.getInstance();
        session.set(ORGANISER_UID, "spades@lums.edu.pk", "SPADES", "CCA");
        session.clearDelegate();
    }

    @After
    public void tearDown() {
        session.clear();
    }

    // ── isDelegateMode ────────────────────────────────────────────────────────

    @Test
    public void freshSession_isNotInDelegateMode() {
        assertFalse("Normal organiser login must not be in delegate mode",
                session.isDelegateMode());
    }

    @Test
    public void afterSetDelegate_isDelegateModeIsTrue() {
        session.setDelegate(DELEGATE_UID, DELEGATE_NAME);
        assertTrue(session.isDelegateMode());
    }

    @Test
    public void afterClearDelegate_isDelegateModeIsFalse() {
        session.setDelegate(DELEGATE_UID, DELEGATE_NAME);
        session.clearDelegate();
        assertFalse(session.isDelegateMode());
    }

    @Test
    public void afterFullClear_isDelegateModeIsFalse() {
        session.setDelegate(DELEGATE_UID, DELEGATE_NAME);
        session.clear();
        assertFalse(session.isDelegateMode());
    }

    // ── Delegate field getters ────────────────────────────────────────────────

    @Test
    public void setDelegate_storesUidAndName() {
        session.setDelegate(DELEGATE_UID, DELEGATE_NAME);
        assertEquals(DELEGATE_UID,  session.getDelegateStudentUid());
        assertEquals(DELEGATE_NAME, session.getDelegateStudentName());
    }

    @Test
    public void clearDelegate_nullsUidAndName() {
        session.setDelegate(DELEGATE_UID, DELEGATE_NAME);
        session.clearDelegate();
        assertNull(session.getDelegateStudentUid());
        assertNull(session.getDelegateStudentName());
    }

    @Test
    public void organiserUid_remainsIntactAfterSetDelegate() {
        session.setDelegate(DELEGATE_UID, DELEGATE_NAME);
        assertEquals("Organiser UID must not be overwritten by delegate UID",
                ORGANISER_UID, session.getUid());
    }

    // ── Delegate tagging on FirestoreEvent ────────────────────────────────────

    @Test
    public void delegateMode_eventTaggedWithDelegateFields() {
        session.setDelegate(DELEGATE_UID, DELEGATE_NAME);

        FirestoreEvent event = new FirestoreEvent();
        if (session.isDelegateMode()) {
            event.setDelegateStudentUid(session.getDelegateStudentUid());
            event.setDelegateStudentName(session.getDelegateStudentName());
        }

        assertEquals(DELEGATE_UID,  event.getDelegateStudentUid());
        assertEquals(DELEGATE_NAME, event.getDelegateStudentName());
    }

    @Test
    public void normalMode_eventHasNoDelegateFields() {
        // session.isDelegateMode() == false → tagging block is skipped
        FirestoreEvent event = new FirestoreEvent();
        assertNull("No delegate uid on direct organiser submission",
                event.getDelegateStudentUid());
        assertNull("No delegate name on direct organiser submission",
                event.getDelegateStudentName());
    }

    // ── Delegate tagging on FirestoreStall ───────────────────────────────────

    @Test
    public void delegateMode_stallTaggedWithDelegateFields() {
        session.setDelegate(DELEGATE_UID, DELEGATE_NAME);

        FirestoreStall stall = new FirestoreStall();
        if (session.isDelegateMode()) {
            stall.setDelegateStudentUid(session.getDelegateStudentUid());
            stall.setDelegateStudentName(session.getDelegateStudentName());
        }

        assertEquals(DELEGATE_UID,  stall.getDelegateStudentUid());
        assertEquals(DELEGATE_NAME, stall.getDelegateStudentName());
    }

    // ── Delegate tagging on FirestoreVenueBooking ────────────────────────────

    @Test
    public void delegateMode_venueBookingTaggedWithDelegateFields() {
        session.setDelegate(DELEGATE_UID, DELEGATE_NAME);

        FirestoreVenueBooking booking = new FirestoreVenueBooking();
        if (session.isDelegateMode()) {
            booking.setDelegateStudentUid(session.getDelegateStudentUid());
            booking.setDelegateStudentName(session.getDelegateStudentName());
        }

        assertEquals(DELEGATE_UID,  booking.getDelegateStudentUid());
        assertEquals(DELEGATE_NAME, booking.getDelegateStudentName());
    }

    // ── Delegate tagging on FirestorePRRequest ───────────────────────────────

    @Test
    public void delegateMode_prRequestTaggedWithDelegateFields() {
        session.setDelegate(DELEGATE_UID, DELEGATE_NAME);

        FirestorePRRequest pr = new FirestorePRRequest();
        if (session.isDelegateMode()) {
            pr.setDelegateStudentUid(session.getDelegateStudentUid());
            pr.setDelegateStudentName(session.getDelegateStudentName());
        }

        assertEquals(DELEGATE_UID,  pr.getDelegateStudentUid());
        assertEquals(DELEGATE_NAME, pr.getDelegateStudentName());
    }

    // ── "Submitted via" attribution (organiser-only visibility) ───────────────

    @Test
    public void delegateName_returnedFromEventGetter_forOrganiserDisplay() {
        FirestoreEvent event = new FirestoreEvent();
        event.setDelegateStudentUid(DELEGATE_UID);
        event.setDelegateStudentName(DELEGATE_NAME);

        String delegateName = event.getDelegateStudentName();
        assertNotNull(delegateName);
        assertFalse(delegateName.isEmpty());
        assertEquals("Submitted via " + DELEGATE_NAME,
                "Submitted via " + delegateName);
    }

    @Test
    public void noDelegateOnEvent_submittedViaTextShouldBeHidden() {
        FirestoreEvent event = new FirestoreEvent();
        // No delegate fields set — direct organiser submission
        String delegateName = event.getDelegateStudentName();
        assertTrue("Delegate attribution should be hidden when name is null/empty",
                delegateName == null || delegateName.isEmpty());
    }

    // ── Session switch: switching from one organiser to another ───────────────

    @Test
    public void switchingOrganisers_previousDelegateFlagCleared() {
        session.setDelegate(DELEGATE_UID, DELEGATE_NAME);
        assertTrue(session.isDelegateMode());

        // Student goes back to student portal → OrganiserSession.clear() is called
        session.clear();
        assertFalse("Delegate state must be cleared after session clear",
                session.isDelegateMode());
    }
}
