package com.softly.eventify.student;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.softly.eventify.model.enums.Category;
import com.softly.eventify.student.model.EventCardItem;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public class ExploreLogicTest {

    @Test
    public void getCardItems_returnsBrowsableFeed() {
        List<EventCardItem> items = StudentEventRepository.getCardItems();

        assertFalse(items.isEmpty());
        assertEquals("PaFi", items.get(0).title);
    }

    @Test
    public void applyFilter_withTechnologyFilter_returnsOnlyTechnologyEvents() {
        List<EventCardItem> filtered = applyFilter(
                StudentEventRepository.getCardItems(),
                Category.TECHNOLOGY.name(),
                "",
                Collections.emptyList()
        );

        assertFalse(filtered.isEmpty());
        for (EventCardItem item : filtered) {
            assertEquals(Category.TECHNOLOGY, item.category);
        }
    }

    @Test
    public void applyFilter_withAcademicFilter_excludesNonAcademicEvents() {
        List<EventCardItem> filtered = applyFilter(
                StudentEventRepository.getCardItems(),
                Category.ACADEMIC.name(),
                "",
                Collections.emptyList()
        );

        assertFalse(filtered.isEmpty());
        for (EventCardItem item : filtered) {
            assertEquals(Category.ACADEMIC, item.category);
        }
    }

    @Test
    public void applyFilter_withBusinessFilter_excludesNonBusinessEvents() {
        List<EventCardItem> filtered = applyFilter(
                StudentEventRepository.getCardItems(),
                Category.BUSINESS.name(),
                "",
                Collections.emptyList()
        );

        assertEquals(1, filtered.size());
        assertEquals("Startup Weekend Lahore", filtered.get(0).title);
        assertEquals(Category.BUSINESS, filtered.get(0).category);
    }

    @Test
    public void applyFilter_withYourInterests_returnsMatchingCategories() {
        List<EventCardItem> filtered = applyFilter(
                StudentEventRepository.getCardItems(),
                "interests",
                "",
                Arrays.asList(Category.TECHNOLOGY, Category.BUSINESS)
        );

        assertFalse(filtered.isEmpty());
        for (EventCardItem item : filtered) {
            assertTrue(item.category == Category.TECHNOLOGY || item.category == Category.BUSINESS);
        }
    }

    @Test
    public void applyFilter_withEmptyInterests_returnsAllEvents() {
        List<EventCardItem> allItems = StudentEventRepository.getCardItems();
        List<EventCardItem> filtered = applyFilter(allItems, "interests", "", Collections.emptyList());

        assertEquals(allItems.size(), filtered.size());
    }

    @Test
    public void applyFilter_searchMatchesTitleOrganizerAndVenue() {
        List<EventCardItem> items = StudentEventRepository.getCardItems();

        List<EventCardItem> titleMatches = applyFilter(items, null, "startup", Collections.emptyList());
        List<EventCardItem> organizerMatches = applyFilter(items, null, "spades", Collections.emptyList());
        List<EventCardItem> venueMatches = applyFilter(items, null, "observatory", Collections.emptyList());

        assertEquals(1, titleMatches.size());
        assertEquals("Startup Weekend Lahore", titleMatches.get(0).title);

        assertFalse(organizerMatches.isEmpty());
        for (EventCardItem item : organizerMatches) {
            assertTrue(item.organizer.toLowerCase().contains("spades"));
        }

        assertEquals(1, venueMatches.size());
        assertEquals("Observatory Session", venueMatches.get(0).title);
    }

    private List<EventCardItem> applyFilter(
            List<EventCardItem> allEvents,
            String activeFilter,
            String searchQuery,
            List<Category> userInterests
    ) {
        List<EventCardItem> filtered = new ArrayList<>();
        String normalizedQuery = searchQuery == null ? "" : searchQuery.trim().toLowerCase();

        for (EventCardItem item : allEvents) {
            boolean passesCategory;
            if (activeFilter == null) {
                passesCategory = true;
            } else if ("interests".equals(activeFilter)) {
                passesCategory = userInterests.isEmpty() || userInterests.contains(item.category);
            } else {
                passesCategory = item.category.name().equals(activeFilter);
            }

            boolean passesSearch = normalizedQuery.isEmpty()
                    || item.title.toLowerCase().contains(normalizedQuery)
                    || item.organizer.toLowerCase().contains(normalizedQuery)
                    || item.venue.toLowerCase().contains(normalizedQuery);

            if (passesCategory && passesSearch) {
                filtered.add(item);
            }
        }

        return filtered;
    }
}
