package com.softly.eventify.model;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import com.softly.eventify.model.RequestItem.Status;
import com.softly.eventify.model.RequestItem.Type;

import org.junit.Test;

import java.time.LocalDateTime;

public class FirestoreEventTest {

    @Test
    public void gettersSettersAndDateHelpers_returnExpectedValues() {
        FirestoreEvent event = new FirestoreEvent();
        LocalDateTime eventDateTime = LocalDateTime.now().plusDays(10).withHour(18).withMinute(30).withSecond(0).withNano(0);
        long epochMillis = FirestoreEvent.toEpochMillis(eventDateTime);

        event.setId("evt-tech-symposium");
        event.setTitle("Startup Weekend Lahore");
        event.setDescription("A 54-hour entrepreneurship sprint for campus founders.");
        event.setVenue("SDSB Auditorium");
        event.setDateEpoch(epochMillis);
        event.setCapacity(160);
        event.setCategory("BUSINESS");
        event.setDepartment("SDSB");
        event.setStatus("APPROVED");
        event.setImageUrl("https://eventify.lums.edu.pk/posters/startup-weekend.jpg");
        event.setPointOfContactEmail("test@lums.edu.pk");
        event.setRating(4.5);
        event.setSignupsCount(150);
        event.setOrganiserUid("organiser-123");
        event.setOrganiserEmail("test@lums.edu.pk");
        event.setOrganiserName("SPADES");
        event.setFirstReminderEpoch(epochMillis - 86_400_000L);
        event.setSecondReminderEpoch(epochMillis - 172_800_000L);
        event.setCreatedAt(epochMillis - 604_800_000L);

        assertEquals("evt-tech-symposium", event.getId());
        assertEquals("Startup Weekend Lahore", event.getTitle());
        assertEquals("A 54-hour entrepreneurship sprint for campus founders.", event.getDescription());
        assertEquals("SDSB Auditorium", event.getVenue());
        assertEquals(epochMillis, event.getDateEpoch());
        assertEquals(160, event.getCapacity());
        assertEquals("BUSINESS", event.getCategory());
        assertEquals("SDSB", event.getDepartment());
        assertEquals("APPROVED", event.getStatus());
        assertEquals("https://eventify.lums.edu.pk/posters/startup-weekend.jpg", event.getImageUrl());
        assertEquals("test@lums.edu.pk", event.getPointOfContactEmail());
        assertEquals(4.5, event.getRating(), 0.0);
        assertEquals(150, event.getSignupsCount());
        assertEquals("organiser-123", event.getOrganiserUid());
        assertEquals("test@lums.edu.pk", event.getOrganiserEmail());
        assertEquals("SPADES", event.getOrganiserName());
        assertTrue(event.getFormattedDate().contains(String.valueOf(eventDateTime.getYear())));
        assertTrue(event.getFormattedDate().contains("18:30") || event.getFormattedDate().contains("06:30"));
        assertTrue(event.getFormattedDateShort().contains(String.valueOf(eventDateTime.getYear())));
        assertFalse(event.isDatePassed());
        assertTrue(event.isCurrentEvent());
        assertEquals(eventDateTime, FirestoreEvent.fromEpochMillis(epochMillis));
    }

    @Test
    public void toRequestItem_mapsEventFieldsIntoDashboardItem() {
        FirestoreEvent event = new FirestoreEvent();
        event.setId("evt-001");
        event.setTitle("Tech Symposium");
        event.setVenue("SDSB Auditorium");
        event.setDateEpoch(FirestoreEvent.toEpochMillis(LocalDateTime.of(2026, 4, 14, 16, 0)));
        event.setStatus("APPROVED");
        event.setSignupsCount(120);
        event.setCapacity(200);

        RequestItem item = event.toRequestItem();

        assertNotNull(item);
        assertEquals("evt-001", item.getId());
        assertEquals(Type.EVENT, item.getType());
        assertEquals(Status.APPROVED, item.getStatus());
        assertEquals("Tech Symposium", item.getTitle());
        assertEquals("SDSB Auditorium", item.getVenue());
        assertEquals(120, item.getSignups());
        assertEquals(200, item.getCapacity());
    }

    @Test
    public void terminalStatuses_areNotCurrentEvents() {
        FirestoreEvent event = new FirestoreEvent();

        event.setStatus("COMPLETED");
        assertFalse(event.isCurrentEvent());

        event.setStatus("REJECTED");
        assertFalse(event.isCurrentEvent());

        event.setStatus("CANCELLED");
        assertFalse(event.isCurrentEvent());
    }
}
