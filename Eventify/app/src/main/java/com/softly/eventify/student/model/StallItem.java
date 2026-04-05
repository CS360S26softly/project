package com.softly.eventify.student.model;

/** Display model for a single stall on the Happening Today screen. */
public class StallItem {
    public final String stallName;
    public final String organizationName;
    public final String description;
    public final String location;
    public final String hours;

    public StallItem(String stallName, String organizationName,
                     String description, String location, String hours) {
        this.stallName        = stallName;
        this.organizationName = organizationName;
        this.description      = description;
        this.location         = location;
        this.hours            = hours;
    }
}
