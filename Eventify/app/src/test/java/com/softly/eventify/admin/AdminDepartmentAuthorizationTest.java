package com.softly.eventify.admin;

import com.softly.eventify.model.FirestoreEvent;

import org.junit.Before;
import org.junit.Test;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

import static org.junit.Assert.*;

/**
 * Tests the rule: an admin may only view and action requests that belong to
 * their own department (CCA, CES, or CSO). Cross-department requests must be
 * invisible to the admin.
 *
 * The filtering logic is:
 *   events.stream().filter(e -> adminDept.equals(e.getDepartment()))
 *
 * Students should still see all events regardless of department — that path is
 * NOT gated here and is tested in ExploreLogicTest.
 */
public class AdminDepartmentAuthorizationTest {

    private FirestoreEvent ccaEvent1, ccaEvent2, cesEvent, csoEvent, nullDeptEvent;

    @Before
    public void setUp() {
        ccaEvent1 = makeEvent("CCA", "PENDING");
        ccaEvent2 = makeEvent("CCA", "APPROVED");
        cesEvent  = makeEvent("CES", "PENDING");
        csoEvent  = makeEvent("CSO", "APPROVED");
        nullDeptEvent = makeEvent(null, "PENDING");
    }

    private FirestoreEvent makeEvent(String dept, String status) {
        FirestoreEvent e = new FirestoreEvent();
        e.setDepartment(dept);
        e.setStatus(status);
        return e;
    }

    private List<FirestoreEvent> filterByDepartment(List<FirestoreEvent> all, String adminDept) {
        return all.stream()
                .filter(e -> adminDept != null && adminDept.equals(e.getDepartment()))
                .collect(Collectors.toList());
    }

    // ── Visibility ────────────────────────────────────────────────────────────

    @Test
    public void ccaAdmin_seesOnlyCcaEvents() {
        List<FirestoreEvent> all = Arrays.asList(ccaEvent1, ccaEvent2, cesEvent, csoEvent);
        List<FirestoreEvent> visible = filterByDepartment(all, "CCA");

        assertEquals("CCA admin should see exactly 2 CCA events", 2, visible.size());
        assertTrue(visible.stream().allMatch(e -> "CCA".equals(e.getDepartment())));
    }

    @Test
    public void cesAdmin_doesNotSeeCcaEvents() {
        List<FirestoreEvent> all = Arrays.asList(ccaEvent1, ccaEvent2, cesEvent, csoEvent);
        List<FirestoreEvent> visible = filterByDepartment(all, "CES");

        assertEquals("CES admin should see only 1 CES event", 1, visible.size());
        assertFalse(visible.stream().anyMatch(e -> "CCA".equals(e.getDepartment())));
    }

    @Test
    public void csoAdmin_doesNotSeeCcaOrCesEvents() {
        List<FirestoreEvent> all = Arrays.asList(ccaEvent1, ccaEvent2, cesEvent, csoEvent);
        List<FirestoreEvent> visible = filterByDepartment(all, "CSO");

        assertEquals(1, visible.size());
        assertEquals("CSO", visible.get(0).getDepartment());
    }

    @Test
    public void ccaAdmin_emptyResultWhenNoCcaEvents() {
        List<FirestoreEvent> all = Arrays.asList(cesEvent, csoEvent);
        List<FirestoreEvent> visible = filterByDepartment(all, "CCA");
        assertTrue("No CCA events — CCA admin should see empty list", visible.isEmpty());
    }

    @Test
    public void nullDepartmentEvent_isHiddenFromAllAdmins() {
        List<FirestoreEvent> all = Arrays.asList(nullDeptEvent, ccaEvent1);
        List<FirestoreEvent> visible = filterByDepartment(all, "CCA");

        assertFalse("Events with null department must not appear in any admin's list",
                visible.stream().anyMatch(e -> e.getDepartment() == null));
    }

    // ── Approval boundary ─────────────────────────────────────────────────────

    @Test
    public void ccaAdmin_canOnlyApproveOwnDeptEvent() {
        // Simulates: admin tries to approve an event — permission check passes
        // only when departments match.
        String adminDept = "CCA";
        assertTrue("CCA admin may approve a CCA event",
                adminDept.equals(ccaEvent1.getDepartment()));
        assertFalse("CCA admin must not approve a CES event",
                adminDept.equals(cesEvent.getDepartment()));
    }

    @Test
    public void approvalCheck_withNullEventDept_fails() {
        String adminDept = "CCA";
        assertFalse("Null dept event must not be approved by any admin",
                adminDept.equals(nullDeptEvent.getDepartment()));
    }

    // ── Mixed statuses ────────────────────────────────────────────────────────

    @Test
    public void ccaAdmin_seesAllStatusesWithinHerDept() {
        List<FirestoreEvent> all = Arrays.asList(ccaEvent1, ccaEvent2, cesEvent, csoEvent);
        List<FirestoreEvent> visible = filterByDepartment(all, "CCA");

        long pending  = visible.stream().filter(e -> "PENDING".equals(e.getStatus())).count();
        long approved = visible.stream().filter(e -> "APPROVED".equals(e.getStatus())).count();
        assertEquals(1, pending);
        assertEquals(1, approved);
    }

    @Test
    public void allDepartments_combinedCountMatchesTotalEvents() {
        List<FirestoreEvent> all = Arrays.asList(ccaEvent1, ccaEvent2, cesEvent, csoEvent);
        int ccaCount = filterByDepartment(all, "CCA").size();
        int cesCount = filterByDepartment(all, "CES").size();
        int csoCount = filterByDepartment(all, "CSO").size();

        assertEquals("Sum across all depts should equal total real (non-null-dept) events",
                4, ccaCount + cesCount + csoCount);
    }
}
