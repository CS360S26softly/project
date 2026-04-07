// File: softly-engg-project/Eventify/app/src/test/java/com/softly/eventify/model/StudentTest.java
package com.softly.eventify.model;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import com.softly.eventify.model.enums.Category;
import com.softly.eventify.model.enums.Department;

import org.junit.Before;
import org.junit.Test;

import java.time.LocalDateTime;

public class StudentTest {

    private Student student;
    private Event event;

    @Before
    public void setUp() {
        Organiser organiser = new Organiser(
                "test@lums.edu.pk",
                "SPADES",
                "hashed-password",
                Department.CCA
        );

        student = new Student("test@lums.edu.pk", "Ayesha Khan", "student-password");
        event = new Event.Builder(
                "Startup Weekend Lahore",
                LocalDateTime.of(2026, 3, 8, 18, 30),
                organiser
        )
                .venue("SDSB Auditorium")
                .category(Category.BUSINESS)
                .pointOfContactEmail("test@lums.edu.pk")
                .build();
    }

    @Test
    public void studentProfileFields_updateCorrectly() {
        student.setImageUrl("https://eventify.lums.edu.pk/profile/ayesha.png");
        student.setUsername("Ayesha");
        student.setEmail("ayesha@lums.edu.pk");
        student.setPassword("new-password");

        assertNotNull(student.getId());
        assertEquals("https://eventify.lums.edu.pk/profile/ayesha.png", student.getImageUrl());
        assertEquals("Ayesha", student.getUsername());
        assertEquals("ayesha@lums.edu.pk", student.getEmail());
        assertEquals("new-password", student.getPassword());
    }

    @Test
    public void interestAndLikeCollections_remainUniqueAndReadOnly() {
        student.addInterest(Category.TECHNOLOGY);
        student.addInterest(Category.TECHNOLOGY);
        student.likeEvent(event);
        student.likeEvent(event);

        assertTrue(student.hasInterest(Category.TECHNOLOGY));
        assertTrue(student.hasLiked(event));
        assertEquals(1, student.getInterests().size());
        assertEquals(1, student.getLikedEvents().size());

        try {
            student.getInterests().add(Category.BUSINESS);
            fail("Interests list should be read-only.");
        } catch (UnsupportedOperationException expected) {
            assertEquals(1, student.getInterests().size());
        }

        try {
            student.getLikedEvents().clear();
            fail("Liked events list should be read-only.");
        } catch (UnsupportedOperationException expected) {
            assertEquals(1, student.getLikedEvents().size());
        }

        student.removeInterest(Category.TECHNOLOGY);
        student.unlikeEvent(event);

        assertFalse(student.hasInterest(Category.TECHNOLOGY));
        assertFalse(student.hasLiked(event));
    }
}
