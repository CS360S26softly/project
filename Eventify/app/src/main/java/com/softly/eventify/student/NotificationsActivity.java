package com.softly.eventify.student;

import android.content.Intent;
import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.DividerItemDecoration;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.firestore.ListenerRegistration;
import com.softly.eventify.R;
import com.softly.eventify.model.FirestoreNotification;
import com.softly.eventify.service.FirestoreEventRepository;
import com.softly.eventify.student.adapter.NotificationAdapter;
import com.softly.eventify.student.model.NotificationItem;
import com.softly.eventify.student.util.NotificationPrefs;

import java.util.ArrayList;
import java.util.List;

/**
 * Student activity listing all in-app notifications; marks items as read via SharedPreferences.
 */
public class NotificationsActivity extends AppCompatActivity {

    private NotificationAdapter adapter;
    private ListenerRegistration listener;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.student_activity_notifications);

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        RecyclerView rv = findViewById(R.id.rvNotifications);
        adapter = new NotificationAdapter(this);
        adapter.setOnNotificationClickListener((eventId, eventTitle) -> {
            if (eventId == null) return; // stall or non-event notifications — no detail screen
            Intent intent = new Intent(this, EventDetailActivity.class);
            intent.putExtra(EventDetailActivity.EXTRA_EVENT_ID, eventId);
            startActivity(intent);
        });
        rv.setLayoutManager(new LinearLayoutManager(this));
        rv.addItemDecoration(new DividerItemDecoration(this, DividerItemDecoration.VERTICAL));
        rv.setAdapter(adapter);

        attachListener();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (listener != null) { listener.remove(); listener = null; }
    }

    // ── Firestore ─────────────────────────────────────────────────────────────

    private void attachListener() {
        listener = FirestoreEventRepository.getInstance()
                .listenToNotifications(new FirestoreEventRepository.OnNotificationsLoadedCallback() {
                    @Override public void onSuccess(List<FirestoreNotification> notifications) {
                        // Mark everything as read now that the user has opened this screen
                        NotificationPrefs.markAllRead(NotificationsActivity.this, notifications);

                        List<NotificationItem> items = toDisplayItems(notifications);
                        adapter.setItems(items);
                    }
                    @Override public void onFailure(String message) {
                        // Show nothing rather than crashing
                    }
                });
    }

    private List<NotificationItem> toDisplayItems(List<FirestoreNotification> notifications) {
        List<NotificationItem> items = new ArrayList<>();
        for (FirestoreNotification n : notifications) {
            int iconType = iconTypeFor(n.getType(), n.getSourceType());
            String title    = n.getEventTitle() != null ? n.getEventTitle() : "Notification";
            String subtitle = n.getMessage()    != null ? n.getMessage()    : "";
            String date     = n.getFormattedDate();

            items.add(new NotificationItem(
                    n.getId(),
                    iconType,
                    title,
                    subtitle,
                    date,
                    n.getEventTitle(),
                    n.getEventId(),
                    true   // already marked read by markAllRead() above
            ));
        }
        return items;
    }

    private int iconTypeFor(String type, String sourceType) {
        if ("STALL".equals(sourceType))   return NotificationItem.ICON_LOCATION;
        if ("REMINDER".equals(type))      return NotificationItem.ICON_CALENDAR;
        if ("ANNOUNCEMENT".equals(type))  return NotificationItem.ICON_EVENT;
        return NotificationItem.ICON_LOCATION;
    }
}
