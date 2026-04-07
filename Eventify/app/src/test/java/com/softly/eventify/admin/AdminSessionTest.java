package com.softly.eventify.admin;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.lang.reflect.Field;

/**
 * US-24 — Admin Login
 * Tests AdminSession singleton state management, mirroring the pattern used for
 * OrganiserAuthManager (sign-in / session / sign-out cycle).
 */
public class AdminSessionTest {

    @Before
    @After
    public void resetSingleton() throws Exception {
        Field instanceField = AdminSession.class.getDeclaredField("instance");
        instanceField.setAccessible(true);
        instanceField.set(null, null);
    }

    @Test
    public void newSession_notLoggedIn() {
        assertFalse(AdminSession.getInstance().isLoggedIn());
    }

    @Test
    public void set_populatesAllFields() {
        AdminSession.getInstance().set("uid-001", "admin@lums.edu.pk", "Campus Admin", "CCA");

        assertEquals("uid-001",          AdminSession.getInstance().getUid());
        assertEquals("admin@lums.edu.pk", AdminSession.getInstance().getEmail());
        assertEquals("Campus Admin",      AdminSession.getInstance().getName());
        assertEquals("CCA",               AdminSession.getInstance().getDepartment());
    }

    @Test
    public void set_makesSessionLoggedIn() {
        assertFalse(AdminSession.getInstance().isLoggedIn());

        AdminSession.getInstance().set("uid-001", "admin@lums.edu.pk", "Campus Admin", "CCA");

        assertTrue(AdminSession.getInstance().isLoggedIn());
    }

    @Test
    public void clear_resetsAllFieldsAndLoggedInState() {
        AdminSession.getInstance().set("uid-001", "admin@lums.edu.pk", "Campus Admin", "CCA");
        AdminSession.getInstance().clear();

        assertNull(AdminSession.getInstance().getUid());
        assertNull(AdminSession.getInstance().getEmail());
        assertNull(AdminSession.getInstance().getName());
        assertNull(AdminSession.getInstance().getDepartment());
        assertFalse(AdminSession.getInstance().isLoggedIn());
    }

    @Test
    public void setProfileImageUrl_updatesAndRetrievesUrl() {
        AdminSession.getInstance().setProfileImageUrl("https://eventify.lums.edu.pk/admin/avatar.png");

        assertEquals(
                "https://eventify.lums.edu.pk/admin/avatar.png",
                AdminSession.getInstance().getProfileImageUrl()
        );
    }

    @Test
    public void clear_afterProfileImageSet_resetsImageUrlToNull() {
        AdminSession.getInstance().set("uid-001", "admin@lums.edu.pk", "Admin", "CCA");
        AdminSession.getInstance().setProfileImageUrl("https://eventify.lums.edu.pk/admin/avatar.png");
        AdminSession.getInstance().clear();

        assertNull(AdminSession.getInstance().getProfileImageUrl());
    }

    @Test
    public void getInitial_returnsFirstLetterOfName() {
        AdminSession.getInstance().set("uid-001", "admin@lums.edu.pk", "Campus Admin", "CCA");

        assertEquals("C", AdminSession.getInstance().getInitial());
    }

    @Test
    public void getInitial_withNullName_returnsDefaultA() {
        // name is never set — should fall back to "A"
        assertEquals("A", AdminSession.getInstance().getInitial());
    }

    @Test
    public void getInitial_withEmptyName_returnsDefaultA() {
        AdminSession.getInstance().set("uid-001", "admin@lums.edu.pk", "", "CCA");

        assertEquals("A", AdminSession.getInstance().getInitial());
    }

    @Test
    public void set_thenClear_thenSet_sessionIsRestored() {
        AdminSession.getInstance().set("uid-001", "admin@lums.edu.pk", "Admin One", "CCA");
        AdminSession.getInstance().clear();
        AdminSession.getInstance().set("uid-002", "admin2@lums.edu.pk", "Admin Two", "CSO");

        assertTrue(AdminSession.getInstance().isLoggedIn());
        assertEquals("uid-002",          AdminSession.getInstance().getUid());
        assertEquals("admin2@lums.edu.pk", AdminSession.getInstance().getEmail());
        assertEquals("Admin Two",         AdminSession.getInstance().getName());
        assertEquals("CSO",               AdminSession.getInstance().getDepartment());
    }
}
