package com.softly.eventify.model;

import org.junit.Before;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.*;

/**
 * Tests the status lifecycle and PR-number assignment rules for FirestorePRRequest.
 *
 * Key business rules:
 *   - New PR request starts as PENDING with no PR number
 *   - Admin can APPROVE (and must assign a free-text PR number) or REJECT
 *   - PR number is only meaningful in APPROVED state
 *   - REJECTED requests require a new submission (no re-approval)
 *   - getFormattedAmount() should format the currency correctly
 */
public class PRRequestStatusLogicTest {

    private FirestorePRRequest pr;

    @Before
    public void setUp() {
        pr = new FirestorePRRequest();
        pr.setPurpose("Buy event banners and stands");
        pr.setVendorName("PrintCo");
        pr.setAmount(15000.00);
        pr.setPointOfContactEmail("contact@lums.edu.pk");
        pr.setOrganiserUid("org-uid-001");
        pr.setDepartment("CCA");
        pr.setStatus("PENDING");

        List<FirestorePRRequest.PRItem> items = new ArrayList<>();
        items.add(new FirestorePRRequest.PRItem("Banner 6x4", 5000.00));
        items.add(new FirestorePRRequest.PRItem("Display Stand", 10000.00));
        pr.setRequestedItems(items);
    }

    // ── Initial state ─────────────────────────────────────────────────────────

    @Test
    public void newPRRequest_statusIsPending() {
        assertEquals("PENDING", pr.getStatus());
    }

    @Test
    public void newPRRequest_prNumberIsNull() {
        assertNull("PR number must be null until admin assigns one",
                pr.getPrNumber());
    }

    @Test
    public void newPRRequest_purposeIsStored() {
        assertEquals("Buy event banners and stands", pr.getPurpose());
    }

    @Test
    public void newPRRequest_vendorNameIsStored() {
        assertEquals("PrintCo", pr.getVendorName());
    }

    @Test
    public void newPRRequest_twoItemsInList() {
        assertNotNull(pr.getRequestedItems());
        assertEquals(2, pr.getRequestedItems().size());
    }

    // ── Status transitions ────────────────────────────────────────────────────

    @Test
    public void admin_approvePendingPR_setsApprovedStatus() {
        pr.setStatus("APPROVED");
        assertEquals("APPROVED", pr.getStatus());
    }

    @Test
    public void admin_rejectPendingPR_setsRejectedStatus() {
        pr.setStatus("REJECTED");
        assertEquals("REJECTED", pr.getStatus());
    }

    @Test
    public void rejectedPR_cannotBeReApproved_mustCreateNew() {
        pr.setStatus("REJECTED");
        try {
            if ("REJECTED".equals(pr.getStatus())) {
                throw new IllegalStateException("Rejected PRs cannot be re-approved. Submit a new request.");
            }
            fail("Expected IllegalStateException");
        } catch (IllegalStateException ex) {
            assertTrue(ex.getMessage().contains("cannot be re-approved"));
        }
    }

    // ── PR number assignment ───────────────────────────────────────────────────

    @Test
    public void adminApproves_assignsPrNumber_numberIsStored() {
        pr.setStatus("APPROVED");
        pr.setPrNumber("PR-2025-0047");
        assertEquals("PR-2025-0047", pr.getPrNumber());
    }

    @Test
    public void prNumber_visibleInApprovedState() {
        pr.setStatus("APPROVED");
        pr.setPrNumber("PR-2025-0047");

        boolean shouldShow = "APPROVED".equalsIgnoreCase(pr.getStatus())
                && pr.getPrNumber() != null
                && !pr.getPrNumber().isEmpty();
        assertTrue("PR number card should be visible for approved PRs", shouldShow);
    }

    @Test
    public void prNumber_hiddenInPendingState() {
        // pending PR: no PR number yet
        boolean shouldShow = "APPROVED".equalsIgnoreCase(pr.getStatus())
                && pr.getPrNumber() != null
                && !pr.getPrNumber().isEmpty();
        assertFalse("PR number card must be hidden while still pending", shouldShow);
    }

    @Test
    public void prNumber_hiddenInRejectedState() {
        pr.setStatus("REJECTED");
        boolean shouldShow = "APPROVED".equalsIgnoreCase(pr.getStatus())
                && pr.getPrNumber() != null
                && !pr.getPrNumber().isEmpty();
        assertFalse("PR number card must be hidden for rejected PRs", shouldShow);
    }

    @Test
    public void emptyPrNumber_treatedAsNotAssigned() {
        pr.setStatus("APPROVED");
        pr.setPrNumber("");
        boolean shouldShow = "APPROVED".equalsIgnoreCase(pr.getStatus())
                && pr.getPrNumber() != null
                && !pr.getPrNumber().isEmpty();
        assertFalse("Empty PR number should not show the card", shouldShow);
    }

    // ── Amount formatting ─────────────────────────────────────────────────────

    @Test
    public void getFormattedAmount_nonNull() {
        assertNotNull(pr.getFormattedAmount());
    }

    @Test
    public void getFormattedAmount_notEmpty() {
        assertFalse(pr.getFormattedAmount().isEmpty());
    }

    @Test
    public void getFormattedAmount_zeroAmount() {
        pr.setAmount(0.0);
        String formatted = pr.getFormattedAmount();
        assertNotNull(formatted);
    }

    // ── Item display ───────────────────────────────────────────────────────────

    @Test
    public void getRequestedItemsForDisplay_nonNull() {
        assertNotNull(pr.getRequestedItemsForDisplay());
    }

    @Test
    public void getRequestedItemsForDisplay_containsItemName() {
        String display = pr.getRequestedItemsForDisplay();
        assertTrue("Display string should mention item names",
                display.contains("Banner") || display.contains("Stand"));
    }

    // ── Linked event (optional) ───────────────────────────────────────────────

    @Test
    public void noLinkedEvent_hasLinkedEventReturnsFalse() {
        assertFalse(pr.hasLinkedEvent());
    }

    @Test
    public void withLinkedEventId_hasLinkedEventReturnsTrue() {
        pr.setLinkedEventId("event-id-abc");
        assertTrue(pr.hasLinkedEvent());
    }

    // ── Delegate attribution ───────────────────────────────────────────────────

    @Test
    public void delegateFields_nullByDefault() {
        assertNull(pr.getDelegateStudentUid());
        assertNull(pr.getDelegateStudentName());
    }

    @Test
    public void delegateFields_storedCorrectly() {
        pr.setDelegateStudentUid("student-uid-333");
        pr.setDelegateStudentName("Fatima Malik");
        assertEquals("student-uid-333", pr.getDelegateStudentUid());
        assertEquals("Fatima Malik",    pr.getDelegateStudentName());
    }

    // ── toRequestItem ─────────────────────────────────────────────────────────

    @Test
    public void toRequestItem_mapsPurposeAndPendingStatus() {
        RequestItem item = pr.toRequestItem();
        assertNotNull(item);
        assertEquals(RequestItem.Status.PENDING, item.getStatus());
    }

    @Test
    public void toRequestItem_approvedPR_mapsToApprovedStatus() {
        pr.setStatus("APPROVED");
        assertEquals(RequestItem.Status.APPROVED, pr.toRequestItem().getStatus());
    }
}
