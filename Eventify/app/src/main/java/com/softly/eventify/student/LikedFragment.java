package com.softly.eventify.student;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.firestore.ListenerRegistration;
import com.softly.eventify.R;
import com.softly.eventify.model.FirestoreEvent;
import com.softly.eventify.service.FirestoreEventRepository;
import com.softly.eventify.student.adapter.EventCardAdapter;
import com.softly.eventify.student.model.EventCardItem;
import com.softly.eventify.student.util.NotificationPrefs;
import com.softly.eventify.model.enums.Category;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Student fragment displaying the events the user has liked, backed by a real-time Firestore listener.
 */
public class LikedFragment extends Fragment {

    private EventCardAdapter adapter;
    private ListenerRegistration notifListener;

    @Nullable @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.student_fragment_liked, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        // Filled heart to show "liked" state
        android.widget.ImageButton btnBookmark = view.findViewById(R.id.btnBookmark);
        btnBookmark.setImageResource(R.drawable.ic_favorite);
        btnBookmark.setColorFilter(
                ContextCompat.getColor(requireContext(), R.color.secondary_color));
        btnBookmark.setOnClickListener(v ->
                requireActivity().getSupportFragmentManager().popBackStack());

        view.findViewById(R.id.btnNotification).setOnClickListener(v ->
                startActivity(new Intent(requireContext(), NotificationsActivity.class)));

        // Live unread notification badge
        TextView tvNotifBadge = view.findViewById(R.id.tvNotifBadge);
        notifListener = FirestoreEventRepository.getInstance()
                .listenToNotifications(new FirestoreEventRepository.OnNotificationsLoadedCallback() {
                    @Override public void onSuccess(
                            List<com.softly.eventify.model.FirestoreNotification> notifications) {
                        if (getContext() == null) return;
                        int unread = NotificationPrefs.countUnread(requireContext(), notifications);
                        if (tvNotifBadge != null) {
                            tvNotifBadge.setVisibility(unread > 0 ? View.VISIBLE : View.GONE);
                            if (unread > 0)
                                tvNotifBadge.setText(unread > 99 ? "99+" : String.valueOf(unread));
                        }
                    }
                    @Override public void onFailure(String message) {}
                });

        RecyclerView rv = view.findViewById(R.id.rvLiked);
        adapter = new EventCardAdapter(requireContext());
        adapter.setOnEventClickListener((eventId, title) -> {
            Intent intent = new Intent(requireContext(), EventDetailActivity.class);
            if (eventId != null) intent.putExtra(EventDetailActivity.EXTRA_EVENT_ID, eventId);
            else                 intent.putExtra(EventDetailActivity.EXTRA_EVENT_TITLE, title);
            startActivity(intent);
        });
        rv.setLayoutManager(new LinearLayoutManager(requireContext()));
        rv.setAdapter(adapter);

        loadLikedEvents();
    }

    @Override public void onResume() {
        super.onResume();
        loadLikedEvents();
    }

    @Override public void onDestroyView() {
        super.onDestroyView();
        if (notifListener != null) { notifListener.remove(); notifListener = null; }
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
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("MMM d, yyyy - hh:mm a");
        for (FirestoreEvent e : events) {
            String dateTime = "";
            if (e.getDateEpoch() > 0) {
                LocalDateTime ldt = Instant.ofEpochMilli(e.getDateEpoch())
                        .atZone(ZoneId.systemDefault()).toLocalDateTime();
                dateTime = ldt.format(fmt);
            }

            Category cat = Category.ACADEMIC;
            try { if (e.getCategory() != null) cat = Category.valueOf(e.getCategory()); }
            catch (IllegalArgumentException ignored) {}

            boolean almostFull = e.getCapacity() > 0
                    && e.getSignupsCount() >= (int)(e.getCapacity() * 0.85);
            String statusLabel = almostFull ? "Almost Full" : null;

            cards.add(new EventCardItem(
                    e.getId(),
                    e.getTitle(),
                    "by " + (e.getOrganiserName() != null ? e.getOrganiserName() : ""),
                    dateTime,
                    e.getVenue()  != null ? e.getVenue()  : "",
                    e.getSignupsCount(),
                    formatCategory(e.getCategory()),
                    cat,
                    statusLabel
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
