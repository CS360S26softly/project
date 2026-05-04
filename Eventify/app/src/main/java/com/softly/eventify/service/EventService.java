package com.softly.eventify.service;

import com.softly.eventify.model.Event;
import com.softly.eventify.model.Organiser;
import com.softly.eventify.model.enums.Category;
import com.softly.eventify.model.enums.Department;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

/**
 * In-memory domain service for creating and editing {@link com.softly.eventify.model.Event} objects.
 * This class is mainly used in logic/unit tests and legacy non-Firestore flows.
 *
 * Outstanding issue: production flows now use Firestore repositories, so this service should remain
 * consistent with repository-side validation rules to avoid behavior drift.
 */
public class EventService {

    private final List<Event> events = new ArrayList<>();

    /**
     * Creates a new event submitted by an organiser.
     * Status is always PENDING until an admin approves it.
     */
    public Event createEvent(
            String title,
            String description,
            LocalDateTime date,
            String venue,
            int capacity,
            Category category,
            Department department,
            Organiser organiser,
            String pointOfContactEmail,
            String imageUrl,
            LocalDateTime firstNotificationReminder,
            LocalDateTime secondNotificationReminder
    ) {
        validateRequiredFields(title, description, date, venue, capacity,
                category, department, organiser, pointOfContactEmail);

        Event event = new Event.Builder(title, date, organiser)
                .description(description)
                .venue(venue)
                .capacity(capacity)
                .category(category)
                .department(department)
                .pointOfContactEmail(pointOfContactEmail)
                .imageUrl(imageUrl)
                .firstNotificationReminder(firstNotificationReminder)
                .secondNotificationReminder(secondNotificationReminder)
                .build();

        events.add(event);
        return event;
    }

    /**
     * Edits an existing event. Only the owning organiser may edit.
     * CANCELLED and FINISHED events are locked.
     */
    public Event editEvent(
            UUID eventId,
            Organiser requestingOrganiser,
            String title,
            String description,
            LocalDateTime date,
            String venue,
            int capacity,
            Category category,
            Department department,
            String pointOfContactEmail,
            String imageUrl,
            LocalDateTime firstNotificationReminder,
            LocalDateTime secondNotificationReminder
    ) {
        Event event = findEventById(eventId);

        if (!event.getOrganiser().getId().equals(requestingOrganiser.getId())) {
            throw new SecurityException("Only the event's organiser may edit this event.");
        }

        switch (event.getStatus()) {
            case CANCELLED:
                throw new IllegalStateException("Cannot edit a cancelled event.");
            case COMPLETED:
                throw new IllegalStateException("Cannot edit a completed event.");
            default:
                break;
        }

        validateRequiredFields(title, description, date, venue, capacity,
                category, department, requestingOrganiser, pointOfContactEmail);

        event.setTitle(title);
        event.setDescription(description);
        event.setDate(date);
        event.setVenue(venue);
        event.setCapacity(capacity);
        event.setCategory(category);
        event.setDepartment(department);
        event.setPointOfContactEmail(pointOfContactEmail);
        event.setImageUrl(imageUrl);
        event.setFirstNotificationReminder(firstNotificationReminder);
        event.setSecondNotificationReminder(secondNotificationReminder);

        return event;
    }

    public List<Event> getAllEvents() {
        return Collections.unmodifiableList(events);
    }

    private Event findEventById(UUID eventId) {
        return events.stream()
                .filter(e -> e.getId().equals(eventId))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Event not found: " + eventId));
    }

    private void validateRequiredFields(
            String title, String description, LocalDateTime date,
            String venue, int capacity, Category category,
            Department department, Organiser organiser, String pointOfContactEmail
    ) {
        if (title == null || title.trim().isEmpty())
            throw new IllegalArgumentException("Event title is required.");
        if (description == null || description.trim().isEmpty())
            throw new IllegalArgumentException("Event description is required.");
        if (date == null)
            throw new IllegalArgumentException("Event date is required.");
        if (date.isBefore(LocalDateTime.now()))
            throw new IllegalArgumentException("Event date must be in the future.");
        if (venue == null || venue.trim().isEmpty())
            throw new IllegalArgumentException("Venue is required.");
        if (capacity <= 0)
            throw new IllegalArgumentException("Capacity must be greater than zero.");
        if (category == null)
            throw new IllegalArgumentException("Category is required.");
        if (department == null)
            throw new IllegalArgumentException("Department is required.");
        if (organiser == null)
            throw new IllegalArgumentException("Organiser is required.");
        if (pointOfContactEmail == null || pointOfContactEmail.trim().isEmpty())
            throw new IllegalArgumentException("Point of contact email is required.");
    }
}
