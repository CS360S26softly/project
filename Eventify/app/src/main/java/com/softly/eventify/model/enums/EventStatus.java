package com.softly.eventify.model.enums;

/** Lifecycle states of an event, from initial submission through completion or cancellation. */
public enum EventStatus {
    PENDING,
    APPROVED,
    REJECTED,
    COMPLETED,
    CANCELLED
}
