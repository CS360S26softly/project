// File: softly-engg-project/Eventify/app/src/test/java/com/softly/eventify/model/OrganiserTest.java
package com.softly.eventify.model;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;

import com.softly.eventify.model.enums.Department;

import org.junit.Test;

public class OrganiserTest {

    @Test
    public void organiserProfileFields_updateCorrectly() {
        Organiser organiser = new Organiser(
                "test@lums.edu.pk",
                "SPADES",
                "hashed-password",
                Department.CCA
        );

        organiser.setEmail("spades@lums.edu.pk");
        organiser.setUsername("SPADES Society");
        organiser.setPassword("updated-password");
        organiser.setImageUrl("https://eventify.lums.edu.pk/org/spades.png");
        organiser.setDepartment(Department.CSO);

        assertNotNull(organiser.getId());
        assertEquals("spades@lums.edu.pk", organiser.getEmail());
        assertEquals("SPADES Society", organiser.getUsername());
        assertEquals("updated-password", organiser.getPassword());
        assertEquals("https://eventify.lums.edu.pk/org/spades.png", organiser.getImageUrl());
        assertEquals(Department.CSO, organiser.getDepartment());
    }
}
