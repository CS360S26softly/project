// File: softly-engg-project/Eventify/app/src/test/java/com/softly/eventify/model/AdminTest.java
package com.softly.eventify.model;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;

import com.softly.eventify.model.enums.Category;
import com.softly.eventify.model.enums.Department;
import com.softly.eventify.model.enums.EventStatus;

import org.junit.Before;
import org.junit.Test;

import java.time.LocalDateTime;

public class AdminTest {

    private Admin admin;
    private Event pendingEvent;

    @Before
    public void setUp() {
        Organiser organiser = new Organiser(
                "test@lums.edu.pk",
                "SPADES",
                "hashed-password",
                Department.CCA
        );

        admin = new Admin("admin@lums.edu.pk", "Campus Admin", "admin-password", Department.CCA);
        pendingEvent = new Event.Builder(
                "Startup Weekend Lahore",
                LocalDateTime.of(2026, 3, 8, 18, 30),
                organiser
        )
                .venue("SDSB Auditorium")
                .category(Category.BUSINESS)
                .department(Department.CSO)
                .pointOfContactEmail("test@lums.edu.pk")
                .build();
    }

    @Test
    public void adminProfileFields_updateCorrectly() {
        admin.setEmail("qa.admin@lums.edu.pk");
        admin.setUsername("QA Admin");
        admin.setPassword("updated-password");
        admin.setImageUrl("https://eventify.lums.edu.pk/admin/profile.png");
        admin.setDepartment(Department.CES);

        assertNotNull(admin.getId());
        assertEquals("qa.admin@lums.edu.pk", admin.getEmail());
        assertEquals("QA Admin", admin.getUsername());
        assertEquals("updated-password", admin.getPassword());
        assertEquals("https://eventify.lums.edu.pk/admin/profile.png", admin.getImageUrl());
        assertEquals(Department.CES, admin.getDepartment());
    }

    @Test
    public void approveAndFinishEvent_updateStatusInSequence() {
        admin.approveEvent(pendingEvent);
        assertEquals(EventStatus.APPROVED, pendingEvent.getStatus());

        admin.finishEvent(pendingEvent);
        assertEquals(EventStatus.COMPLETED, pendingEvent.getStatus());
    }

    @Test(expected = IllegalStateException.class)
    public void rejectEvent_requiresPendingStatus() {
        pendingEvent.setStatus(EventStatus.APPROVED);
        admin.rejectEvent(pendingEvent);
    }
}
