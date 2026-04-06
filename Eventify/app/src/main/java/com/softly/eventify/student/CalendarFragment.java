package com.softly.eventify.student;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.firestore.ListenerRegistration;
import com.softly.eventify.R;
import com.softly.eventify.service.FirestoreEventRepository;
import com.softly.eventify.student.adapter.CalendarEventAdapter;
import com.softly.eventify.student.dialog.ReviewDialog;
import com.softly.eventify.student.model.EventDetailItem;
import com.softly.eventify.student.util.NotificationPrefs;

public class CalendarFragment extends Fragment {

    private boolean showingFinished = false;
    private CalendarEventAdapter upcomingAdapter;
    private CalendarEventAdapter finishedAdapter;
    private RecyclerView rv;
    private TextView tabUpcoming, tabFinished;
    private View tabIndicator;

    private ListenerRegistration notifListener;
    private TextView tvNotifBadge;

    @Nullable @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.student_fragment_calendar, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        rv           = view.findViewById(R.id.rvCalendar);
        tabUpcoming  = view.findViewById(R.id.tabUpcoming);
        tabFinished  = view.findViewById(R.id.tabFinished);
        tabIndicator = view.findViewById(R.id.tabIndicator);

        rv.setLayoutManager(new LinearLayoutManager(requireContext()));

        upcomingAdapter = new CalendarEventAdapter(requireContext(), false);
        finishedAdapter = new CalendarEventAdapter(requireContext(), true);

        upcomingAdapter.setOnActionListener(new CalendarEventAdapter.OnActionListener() {
            @Override public void onViewDetails(EventDetailItem item) { openDetail(item); }
            @Override public void onReview(EventDetailItem item) {}
        });
        finishedAdapter.setOnActionListener(new CalendarEventAdapter.OnActionListener() {
            @Override public void onViewDetails(EventDetailItem item) { openDetail(item); }
            @Override public void onReview(EventDetailItem item) {
                new ReviewDialog().show(getChildFragmentManager(), "review");
            }
        });

        tabUpcoming.setOnClickListener(v -> switchTab(false));
        tabFinished.setOnClickListener(v -> switchTab(true));

        tvNotifBadge = view.findViewById(R.id.tvNotifBadge);

        // Wire header buttons
        view.findViewById(R.id.btnBookmark).setOnClickListener(v ->
                ((MainActivity) requireActivity()).showLiked());
        view.findViewById(R.id.btnNotification).setOnClickListener(v ->
                startActivity(new Intent(requireContext(), NotificationsActivity.class)));

        // Live unread badge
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

        switchTab(false);
    }

    @Override public void onResume() {
        super.onResume();
        // Refresh data in case RSVP state changed
        upcomingAdapter.setItems(StudentEventRepository.getUpcomingEvents());
        finishedAdapter.setItems(StudentEventRepository.getFinishedEvents());
    }

    @Override public void onDestroyView() {
        super.onDestroyView();
        if (notifListener != null) { notifListener.remove(); notifListener = null; }
    }

    private void switchTab(boolean finished) {
        showingFinished = finished;

        tabUpcoming.setTextColor(getResources().getColor(
                finished ? R.color.tertiary_text_color : R.color.primary_text_color, null));
        tabFinished.setTextColor(getResources().getColor(
                finished ? R.color.primary_text_color : R.color.tertiary_text_color, null));

        // Move tab indicator
        tabIndicator.post(() -> {
            int tabWidth = tabUpcoming.getWidth();
            int dp16 = (int) (16 * getResources().getDisplayMetrics().density);
            tabIndicator.getLayoutParams().width = tabWidth;
            ((ViewGroup.MarginLayoutParams) tabIndicator.getLayoutParams()).leftMargin =
                    dp16 + (finished ? tabWidth : 0);
            tabIndicator.requestLayout();
        });

        CalendarEventAdapter adapter = finished ? finishedAdapter : upcomingAdapter;
        adapter.setItems(finished
                ? StudentEventRepository.getFinishedEvents()
                : StudentEventRepository.getUpcomingEvents());
        rv.setAdapter(adapter);
    }

    private void openDetail(EventDetailItem item) {
        Intent intent = new Intent(requireContext(), EventDetailActivity.class);
        intent.putExtra(EventDetailActivity.EXTRA_EVENT_TITLE, item.title);
        startActivity(intent);
    }
}
