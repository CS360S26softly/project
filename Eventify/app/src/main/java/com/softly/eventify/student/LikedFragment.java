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
import com.softly.eventify.service.FirestoreEventRepository;
import com.softly.eventify.student.adapter.EventCardAdapter;
import com.softly.eventify.student.util.NotificationPrefs;

public class LikedFragment extends Fragment {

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

        // Switch to filled heart and tint secondary_color to show active "liked" state
        android.widget.ImageButton btnBookmark = view.findViewById(R.id.btnBookmark);
        btnBookmark.setImageResource(R.drawable.ic_favorite);
        btnBookmark.setColorFilter(
                ContextCompat.getColor(requireContext(), R.color.secondary_color));
        btnBookmark.setOnClickListener(v ->
                requireActivity().getSupportFragmentManager().popBackStack());

        view.findViewById(R.id.btnNotification).setOnClickListener(v ->
                startActivity(new Intent(requireContext(), NotificationsActivity.class)));

        // Live unread badge
        TextView tvNotifBadge = view.findViewById(R.id.tvNotifBadge);
        notifListener = FirestoreEventRepository.getInstance()
                .listenToNotifications(new FirestoreEventRepository.OnNotificationsLoadedCallback() {
                    @Override public void onSuccess(
                            java.util.List<com.softly.eventify.model.FirestoreNotification> notifications) {
                        if (getContext() == null) return;
                        int unread = NotificationPrefs.countUnread(requireContext(), notifications);
                        if (tvNotifBadge != null) {
                            if (unread > 0) {
                                tvNotifBadge.setVisibility(View.VISIBLE);
                                tvNotifBadge.setText(unread > 99 ? "99+" : String.valueOf(unread));
                            } else {
                                tvNotifBadge.setVisibility(View.GONE);
                            }
                        }
                    }
                    @Override public void onFailure(String message) {}
                });

        RecyclerView rv = view.findViewById(R.id.rvLiked);
        EventCardAdapter adapter = new EventCardAdapter(requireContext());
        adapter.setOnEventClickListener((eventId, title) -> {
            Intent intent = new Intent(requireContext(), EventDetailActivity.class);
            if (eventId != null) {
                intent.putExtra(EventDetailActivity.EXTRA_EVENT_ID, eventId);
            } else {
                intent.putExtra(EventDetailActivity.EXTRA_EVENT_TITLE, title);
            }
            startActivity(intent);
        });
        rv.setLayoutManager(new LinearLayoutManager(requireContext()));
        rv.setAdapter(adapter);
        adapter.setItems(StudentEventRepository.getLikedCardItems());
    }

    @Override public void onResume() {
        super.onResume();
        RecyclerView rv = requireView().findViewById(R.id.rvLiked);
        if (rv.getAdapter() instanceof EventCardAdapter) {
            ((EventCardAdapter) rv.getAdapter())
                    .setItems(StudentEventRepository.getLikedCardItems());
        }
    }

    @Override public void onDestroyView() {
        super.onDestroyView();
        if (notifListener != null) { notifListener.remove(); notifListener = null; }
    }
}
