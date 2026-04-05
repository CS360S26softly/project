package com.softly.eventify.student;

import com.softly.eventify.model.enums.Category;
import com.softly.eventify.student.model.EventCardItem;
import com.softly.eventify.student.model.EventDetailItem;
import com.softly.eventify.student.model.NotificationItem;
import com.softly.eventify.student.model.StallItem;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Single source of truth for all student-facing event data.
 * Replace with real API calls once the backend is connected.
 */
public class StudentEventRepository {

    // ── Events ─────────────────────────────────────────────────────────────

    private static final List<EventDetailItem> EVENTS = Arrays.asList(

            new EventDetailItem(
                    "PaFi", "SPACES", "CCA",
                    "Dec 26, 2025 - 10:00 AM",
                    "December 26, 2025", "10:00 AM",
                    "Multiple Venues - LUMS Campus",
                    1500, 1500,
                    "Technology", Category.TECHNOLOGY,
                    "Completed",
                    "LUMS Student Society leadership summit bringing together student leaders from across Pakistan for six days of networking, skill-building sessions, and collaborative projects.",
                    5.0f
            ),

            new EventDetailItem(
                    "LSS", "SPADES", "CCA",
                    "Aug 1, 2025 - 09:00 AM",
                    "March 12, 2025", "09:00 AM",
                    "Multiple Venues - LUMS Campus",
                    500, 500,
                    "Academic", Category.ACADEMIC,
                    "Almost Full",
                    "LUMS Student Society leadership summit bringing together student leaders from across Pakistan for six days of networking, skill-building sessions, and collaborative projects.",
                    0f
            ),

            new EventDetailItem(
                    "Observatory Session", "SPADES", "SSE",
                    "Mar 15, 2026 - 07:00 PM",
                    "March 15, 2026", "07:00 PM",
                    "LUMS Observatory",
                    25, 60,
                    "Academic", Category.ACADEMIC,
                    null,
                    "Join SPADES for an evening of stargazing at the LUMS observatory. Learn about constellations, planets, and deep-sky objects through our high-powered telescopes.",
                    0f
            ),

            new EventDetailItem(
                    "NSTC Session", "SPADES", "SSE",
                    "Mar 25, 2026 - 02:00 PM",
                    "March 25, 2026", "02:00 PM",
                    "SSE Seminar Hall",
                    58, 100,
                    "Technology", Category.TECHNOLOGY,
                    null,
                    "National Science and Technology Contest preparatory session covering advanced problem sets and exam strategies.",
                    0f
            ),

            new EventDetailItem(
                    "Startup Weekend Lahore", "SPADES", "SDSB",
                    "Mar 8, 2026 - 06:30 PM",
                    "March 8, 2026", "06:30 PM",
                    "SDSB Auditorium",
                    150, 160,
                    "Business", Category.BUSINESS,
                    "Almost Full",
                    "54-hour entrepreneurship competition where students pitch ideas, form teams, and build startups from scratch with mentorship from industry experts.",
                    0f
            )
    );

    public static List<EventDetailItem> getAllEvents() {
        return new ArrayList<>(EVENTS);
    }

    public static EventDetailItem findByTitle(String title) {
        for (EventDetailItem e : EVENTS) {
            if (e.title.equals(title)) return e;
        }
        return null;
    }

    /** Returns all events as lightweight card items for the explore feed. */
    public static List<EventCardItem> getCardItems() {
        List<EventCardItem> cards = new ArrayList<>();
        for (EventDetailItem e : EVENTS) cards.add(e.toCardItem());
        return cards;
    }

    /** Events the student has RSVP'd to (upcoming calendar). */
    public static List<EventDetailItem> getUpcomingEvents() {
        List<EventDetailItem> result = new ArrayList<>();
        for (EventDetailItem e : EVENTS) {
            if (!e.isCompleted() && SessionManager.isRsvped(e.title)) result.add(e);
        }
        return result;
    }

    /** Events the student attended (finished calendar). */
    public static List<EventDetailItem> getFinishedEvents() {
        List<EventDetailItem> result = new ArrayList<>();
        for (EventDetailItem e : EVENTS) {
            if (e.isCompleted()) result.add(e);
        }
        return result;
    }

    /** Events the student has liked/saved. */
    public static List<EventCardItem> getLikedCardItems() {
        List<EventCardItem> result = new ArrayList<>();
        for (EventDetailItem e : EVENTS) {
            if (SessionManager.isLiked(e.title)) result.add(e.toCardItem());
        }
        return result;
    }

    // ── Stalls ─────────────────────────────────────────────────────────────

    public static List<StallItem> getTodayStalls() {
        return Arrays.asList(
                new StallItem(
                        "Food Fest 2026",
                        "LUMS Culinary Society",
                        "Selling assorted baked goods and drinks. Require 2 tables and 4 chairs.",
                        "REDC Courtyard",
                        "11:00 - 16:00"
                ),
                new StallItem(
                        "SPADES Merch Stand",
                        "SPADES",
                        "Selling society merch including t-shirts, mugs, and stickers. Require 1 table.",
                        "Academic Block Entrance",
                        "10:00 - 17:00"
                )
        );
    }

    // ── Notifications ──────────────────────────────────────────────────────

    public static List<NotificationItem> getNotifications() {
        return Arrays.asList(
                new NotificationItem(NotificationItem.ICON_LOCATION,
                        "Observatory Session", "6 days remaining", "13/03/2026",
                        "Observatory Session"),
                new NotificationItem(NotificationItem.ICON_LOCATION,
                        "NSTC Session", "Sign up before slots run out!", "15/03/2026",
                        "NSTC Session"),
                new NotificationItem(NotificationItem.ICON_CALENDAR,
                        "Startup Weekend Lahore", "Register before it's full", "06/03/2026",
                        "Startup Weekend Lahore"),
                new NotificationItem(NotificationItem.ICON_EVENT,
                        "LSS", "Get your ticket now", "05/03/2026",
                        "LSS")
        );
    }
}
