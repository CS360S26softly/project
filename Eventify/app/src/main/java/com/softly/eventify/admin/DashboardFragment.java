package com.softly.eventify.admin;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.google.firebase.firestore.ListenerRegistration;
import com.softly.eventify.R;
import com.softly.eventify.service.FirestoreEventRepository;

import java.util.List;
import java.util.Map;

/**
 * Admin dashboard fragment; provides a navigation entry point to event-request management.
 */
public class DashboardFragment extends Fragment {

    private TextView tvNotifBadge;
    private ListenerRegistration notifListener;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.admin_fragment_dashboard, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        tvNotifBadge = view.findViewById(R.id.tvNotifBadge);

        View btnNotification = view.findViewById(R.id.btnHeaderNotification);
        if (btnNotification != null) {
            btnNotification.setOnClickListener(v ->
                    startActivity(new Intent(requireContext(), AdminNotificationsActivity.class)));
        }

        view.findViewById(R.id.cardEvents).setOnClickListener(v ->
                startActivity(new Intent(requireContext(), AdminEventRequestsActivity.class)));

        view.findViewById(R.id.cardStalls).setOnClickListener(v ->
                startActivity(new Intent(requireContext(), AdminStallRequestsActivity.class)));

        view.findViewById(R.id.cardPRRequests).setOnClickListener(v ->
                startActivity(new Intent(requireContext(), AdminPRRequestsActivity.class)));

        view.findViewById(R.id.cardVenues).setOnClickListener(v ->
                startActivity(new Intent(requireContext(), AdminVenueBookingsActivity.class)));

        view.findViewById(R.id.cardCreateOrganiser).setOnClickListener(v ->
                new CreateOrganiserDialog()
                        .show(getChildFragmentManager(), "createOrganiser"));
    }

    @Override
    public void onResume() {
        super.onResume();
        String dept = AdminSession.getInstance().getDepartment();
        if (dept != null) {
            notifListener = FirestoreEventRepository.getInstance().listenToAdminNotifications(dept,
                    new FirestoreEventRepository.OnOrganiserNotificationsCallback() {
                        @Override
                        public void onSuccess(List<Map<String, Object>> notifications) {
                            if (!isAdded() || tvNotifBadge == null) return;
                            int unread = AdminNotificationPrefs.countUnread(requireContext(), notifications);
                            if (unread > 0) {
                                tvNotifBadge.setVisibility(View.VISIBLE);
                                tvNotifBadge.setText(unread > 99 ? "99+" : String.valueOf(unread));
                            } else {
                                tvNotifBadge.setVisibility(View.GONE);
                            }
                        }

                        @Override
                        public void onFailure(String message) {
                            if (tvNotifBadge != null) tvNotifBadge.setVisibility(View.GONE);
                        }
                    });
        }
    }

    @Override
    public void onPause() {
        super.onPause();
        if (notifListener != null) {
            notifListener.remove();
            notifListener = null;
        }
    }
}
