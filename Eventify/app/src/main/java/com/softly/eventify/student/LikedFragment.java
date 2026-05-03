package com.softly.eventify.student;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.softly.eventify.R;
import com.softly.eventify.model.FirestoreEvent;
import com.softly.eventify.service.FirestoreEventRepository;
import com.softly.eventify.student.adapter.EventCardAdapter;
import com.softly.eventify.student.dialog.ReviewDialog;
import com.softly.eventify.student.model.EventCardItem;
import com.softly.eventify.model.enums.Category;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Student fragment displaying the events the user has liked, backed by a real-time Firestore listener.
 */
public class LikedFragment extends Fragment {

    private EventCardAdapter adapter;

    @Nullable @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.student_fragment_liked, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        view.findViewById(R.id.btnBack).setOnClickListener(v ->
                requireActivity().getSupportFragmentManager().popBackStack());

        RecyclerView rv = view.findViewById(R.id.rvLiked);
        adapter = new EventCardAdapter(requireContext());
        adapter.setOnEventClickListener((eventId, title) -> {
            Intent intent = new Intent(requireContext(), EventDetailActivity.class);
            if (eventId != null) intent.putExtra(EventDetailActivity.EXTRA_EVENT_ID, eventId);
            else                 intent.putExtra(EventDetailActivity.EXTRA_EVENT_TITLE, title);
            startActivity(intent);
        });
        adapter.setOnReviewClickListener(eventId -> {
            ReviewDialog dialog = ReviewDialog.newInstance(eventId);
            dialog.setOnReviewSubmittedListener(submittedEventId -> {
                loadLikedEvents(); // refresh to hide the review button
            });
            dialog.show(getChildFragmentManager(), "review");
        });
        rv.setLayoutManager(new LinearLayoutManager(requireContext()));
        rv.setAdapter(adapter);

        loadLikedEvents();
    }

    @Override public void onResume() {
        super.onResume();
        loadLikedEvents();
    }

    // ── Data loading ──────────────────────────────────────────────────────────

    private void loadLikedEvents() {
        if (adapter == null) return;

        Set<String> likedIds = SessionManager.getLikedEventIds();

        if (likedIds.isEmpty()) {
            // Also fall back to mock liked events for non-Firebase flow
            if (getContext() != null)
                adapter.setItems(StudentEventRepository.getLikedCardItems());
            return;
        }

        FirestoreEventRepository.getInstance()
                .getEventsByIds(new ArrayList<>(likedIds),
                        new FirestoreEventRepository.OnEventsLoadedCallback() {
                            @Override public void onSuccess(List<FirestoreEvent> events) {
                                if (getContext() == null) return;
                                adapter.setItems(toCardItems(events));
                            }
                            @Override public void onFailure(String message) {
                                // Fall back to any mock liked events
                                if (getContext() != null)
                                    adapter.setItems(StudentEventRepository.getLikedCardItems());
                            }
                        });
    }

    private List<EventCardItem> toCardItems(List<FirestoreEvent> events) {
        List<EventCardItem> cards = new ArrayList<>();
        for (FirestoreEvent e : events) {
            String dateTime = e.getFormattedDate();

            Category cat = Category.ACADEMIC;
            try { if (e.getCategory() != null) cat = Category.valueOf(e.getCategory()); }
            catch (IllegalArgumentException ignored) {}

            boolean isCompleted = "COMPLETED".equals(e.getStatus());
            boolean almostFull  = !isCompleted && e.getCapacity() > 0
                    && e.getSignupsCount() >= (int)(e.getCapacity() * 0.85);
            String statusLabel = isCompleted ? "Completed" : (almostFull ? "Almost Full" : null);

            cards.add(new EventCardItem(
                    e.getId(),
                    e.getTitle(),
                    "by " + (e.getOrganiserName() != null ? e.getOrganiserName() : ""),
                    dateTime,
                    e.getVenue()  != null ? e.getVenue()  : "",
                    e.getSignupsCount(),
                    formatCategory(e.getCategory()),
                    cat,
                    statusLabel,
                    e.getImageUrl()
            ));
        }
        return cards;
    }

    private String formatCategory(String raw) {
        if (raw == null) return "";
        switch (raw) {
            case "TECHNOLOGY":         return "Technology";
            case "ARTS_AND_CULTURE":   return "Arts & Culture";
            case "CAREER_DEVELOPMENT": return "Career Development";
            case "SOCIAL_IMPACT":      return "Social Impact";
            case "BUSINESS":           return "Business";
            case "SPORTS":             return "Sports";
            case "ACADEMIC":           return "Academic";
            default:                   return raw;
        }
    }
}
