package com.softly.eventify.student.model;

/** Display model for a single stall on the Happening Today screen. */
public class StallItem {
    public final String stallName;
    public final String description;
    public final String location;
    public final String hours;

    public StallItem(String stallName, String description, String location, String hours) {
        this.stallName   = stallName;
        this.description = description;
        this.location    = location;
        this.hours       = hours;
    }
}
