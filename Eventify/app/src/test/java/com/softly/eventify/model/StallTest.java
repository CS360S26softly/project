// File: softly-engg-project/Eventify/app/src/test/java/com/softly/eventify/model/StallTest.java
package com.softly.eventify.model;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import com.softly.eventify.model.enums.Department;

import org.junit.Before;
import org.junit.Test;

import java.time.LocalDateTime;

public class StallTest {

    private Stall stall;

    @Before
    public void setUp() {
        Organiser organiser = new Organiser(
                "test@lums.edu.pk",
                "SPADES",
                "hashed-password",
                Department.CCA
        );

        stall = new Stall(
                "SPADES Merch Booth",
                organiser,
                "Selling t-shirts, mugs, and stickers for new members.",
                LocalDateTime.of(2026, 3, 8, 0, 0),
                LocalDateTime.of(2026, 3, 8, 10, 0),
                LocalDateTime.of(2026, 3, 8, 16, 0),
                "SDSB Auditorium",
                "test@lums.edu.pk"
        );
    }

    @Test
    public void stallFieldsAndTimingHelpers_workWithRealisticData() {
        stall.setStallName("SPADES Welcome Booth");
        stall.setDescription("Club registrations and society merchandise.");
        stall.setVenue("Academic Block Entrance");
        stall.setPointOfContactEmail("spades@lums.edu.pk");

        assertNotNull(stall.getId());
        assertEquals("SPADES Welcome Booth", stall.getStallName());
        assertEquals("Club registrations and society merchandise.", stall.getDescription());
        assertEquals("Academic Block Entrance", stall.getVenue());
        assertEquals("spades@lums.edu.pk", stall.getPointOfContactEmail());
        assertEquals(360, stall.getDurationMinutes());
        assertTrue(stall.isOngoing(LocalDateTime.of(2026, 3, 8, 12, 0)));
        assertFalse(stall.isOngoing(LocalDateTime.of(2026, 3, 8, 17, 0)));
    }
}
