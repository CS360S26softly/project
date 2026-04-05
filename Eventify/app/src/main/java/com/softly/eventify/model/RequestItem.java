package com.softly.eventify.model;

public class RequestItem {

    public enum Type { EVENT, STALL, PR }

    public enum Status { APPROVED, PENDING, REJECTED, COMPLETED, CANCELLED }

    private final Type type;
    private final Status status;
    private final String title;
    private final String date;
    private final String venue;
    private final int signups;
    private final int capacity;

    public RequestItem(Type type, Status status, String title,
                       String date, String venue, int signups, int capacity) {
        this.type = type;
        this.status = status;
        this.title = title;
        this.date = date;
        this.venue = venue;
        this.signups = signups;
        this.capacity = capacity;
    }

    public Type getType() { return type; }
    public Status getStatus() { return status; }
    public String getTitle() { return title; }
    public String getDate() { return date; }
    public String getVenue() { return venue; }
    public int getSignups() { return signups; }
    public int getCapacity() { return capacity; }
}
