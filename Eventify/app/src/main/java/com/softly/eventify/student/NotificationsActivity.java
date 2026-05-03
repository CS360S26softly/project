package com.softly.eventify.student;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.DividerItemDecoration;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.ListenerRegistration;
import com.softly.eventify.R;
import com.softly.eventify.model.FirestoreNotification;
import com.softly.eventify.service.FirestoreEventRepository;
import com.softly.eventify.student.adapter.NotificationAdapter;
import com.softly.eventify.student.model.NotificationItem;
import com.softly.eventify.student.util.NotificationPrefs;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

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
            if (eventId == null && eventTitle == null) return;
            Intent intent = new Intent(this, EventDetailActivity.class);
            if (eventId != null) {
                intent.putExtra(EventDetailActivity.EXTRA_EVENT_ID, eventId);
            } else {
                intent.putExtra(EventDetailActivity.EXTRA_EVENT_TITLE, eventTitle);
            }
            startActivity(intent);
        });
        rv.setLayoutManager(new LinearLayoutManager(this));
        rv.addItemDecoration(new DividerItemDecoration(this, DividerItemDecoration.VERTICAL));
        rv.setAdapter(adapter);

        // --- SWIPE TO DELETE LOGIC ---
        ItemTouchHelper touchHelper = new ItemTouchHelper(new ItemTouchHelper.SimpleCallback(0, ItemTouchHelper.LEFT | ItemTouchHelper.RIGHT) {
            @Override
            public boolean onMove(@NonNull RecyclerView recyclerView, @NonNull RecyclerView.ViewHolder viewHolder, @NonNull RecyclerView.ViewHolder target) {
                return false;
            }

            @Override
            public void onSwiped(@NonNull RecyclerView.ViewHolder viewHolder, int direction) {
                int position = viewHolder.getAdapterPosition();
                NotificationItem swipedItem = adapter.getItemAt(position);

                // Hide it for this specific user permanently (using firestoreId)
                hideNotificationLocally(swipedItem.firestoreId);

                // Remove it from the UI instantly
                adapter.removeItem(position);
            }
        });
        touchHelper.attachToRecyclerView(rv);
        // -----------------------------

        attachListener();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (listener != null) { listener.remove(); listener = null; }
    }

    // --- LOCAL HIDDEN PREFS LOGIC ---
    private void hideNotificationLocally(String notificationId) {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null || notificationId == null) return;

        String userId = user.getUid();
        SharedPreferences prefs = getSharedPreferences("EventifyPrefs_" + userId, MODE_PRIVATE);
        Set<String> deletedIds = new HashSet<>(prefs.getStringSet("deleted_notifications", new HashSet<>()));
        deletedIds.add(notificationId);
        prefs.edit().putStringSet("deleted_notifications", deletedIds).apply();
    }
    // --------------------------------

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
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        Set<String> deletedIds = new HashSet<>();

        // Grab the hidden IDs for this specific user
        if (user != null) {
            SharedPreferences prefs = getSharedPreferences("EventifyPrefs_" + user.getUid(), MODE_PRIVATE);
            deletedIds = prefs.getStringSet("deleted_notifications", new HashSet<>());
        }

        List<NotificationItem> items = new ArrayList<>();
        for (FirestoreNotification n : notifications) {
            // SKIP IF IT HAS BEEN SWIPED AWAY
            if (deletedIds.contains(n.getId())) {
                continue;
            }

            // Preserved Qasim's updated logic here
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