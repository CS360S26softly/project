package com.softly.eventify.admin;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.firestore.ListenerRegistration;
import com.softly.eventify.R;
import com.softly.eventify.admin.adapter.AdminNotificationAdapter;
import com.softly.eventify.service.FirestoreEventRepository;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Activity for displaying admin notifications.
 */
public class AdminNotificationsActivity extends AppCompatActivity {

    private RecyclerView recyclerView;
    private TextView tvEmpty;
    private AdminNotificationAdapter adapter;
    private ListenerRegistration listenerRegistration;

    private List<Map<String, Object>> currentNotifications = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.admin_activity_notifications);

        recyclerView = findViewById(R.id.recyclerView);
        tvEmpty = findViewById(R.id.tvEmpty);

        ImageButton btnBack = findViewById(R.id.btnBack);
        btnBack.setOnClickListener(v -> finish());

        adapter = new AdminNotificationAdapter(this, notification -> {
            String type = (String) notification.get("type");
            Object reqIdObj = notification.get("requestId");
            String reqId = reqIdObj != null ? reqIdObj.toString() : null;
            
            if (type == null || reqId == null) {
                Toast.makeText(this, "Error: Missing request information.", Toast.LENGTH_SHORT).show();
                return;
            }

            Intent intent = null;
            switch (type) {
                case "NEW_EVENT":
                    intent = new Intent(this, AdminEventDetailActivity.class);
                    intent.putExtra(AdminEventDetailActivity.EXTRA_EVENT_ID, reqId);
                    break;
                case "NEW_PR_REQUEST":
                    intent = new Intent(this, AdminPRDetailActivity.class);
                    intent.putExtra(AdminPRDetailActivity.EXTRA_PR_ID, reqId);
                    break;
                case "NEW_VENUE_BOOKING":
                    intent = new Intent(this, AdminVenueDetailActivity.class);
                    intent.putExtra(AdminVenueDetailActivity.EXTRA_BOOKING_ID, reqId);
                    break;
                case "NEW_STALL":
                    intent = new Intent(this, AdminStallDetailActivity.class);
                    intent.putExtra(AdminStallDetailActivity.EXTRA_STALL_ID, reqId);
                    break;
            }

            if (intent != null) {
                startActivity(intent);
            } else {
                Toast.makeText(this, "Unknown request type: " + type, Toast.LENGTH_SHORT).show();
            }
        });

        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(adapter);
        attachSwipeToDelete();

        loadNotifications();
    }

    private void attachSwipeToDelete() {
        ItemTouchHelper touchHelper = new ItemTouchHelper(
                new ItemTouchHelper.SimpleCallback(0, ItemTouchHelper.LEFT | ItemTouchHelper.RIGHT) {
                    @Override
                    public boolean onMove(@NonNull RecyclerView recyclerView,
                                          @NonNull RecyclerView.ViewHolder viewHolder,
                                          @NonNull RecyclerView.ViewHolder target) {
                        return false;
                    }

                    @Override
                    public void onSwiped(@NonNull RecyclerView.ViewHolder viewHolder, int direction) {
                        int position = viewHolder.getAdapterPosition();
                        Map<String, Object> swipedItem = adapter.getItemAt(position);
                        if (swipedItem == null) return;

                        hideNotificationLocally((String) swipedItem.get("id"));
                        adapter.removeItem(position);
                        currentNotifications.remove(swipedItem);
                        updateEmptyState(currentNotifications);
                    }
                });
        touchHelper.attachToRecyclerView(recyclerView);
    }

    private void loadNotifications() {
        String department = AdminSession.getInstance().getDepartment();
        if (department == null) {
            tvEmpty.setVisibility(View.VISIBLE);
            tvEmpty.setText("Unable to load notifications: Department not found.");
            return;
        }

        listenerRegistration = FirestoreEventRepository.getInstance()
                .listenToAdminNotifications(department, new FirestoreEventRepository.OnOrganiserNotificationsCallback() {
                    @Override
                    public void onSuccess(List<Map<String, Object>> notifications) {
                        AdminNotificationPrefs.markAllRead(AdminNotificationsActivity.this, notifications);
                        currentNotifications = filterHiddenNotifications(notifications);
                        adapter.setItems(currentNotifications);
                        updateEmptyState(currentNotifications);
                    }

                    @Override
                    public void onFailure(String message) {
                        tvEmpty.setVisibility(View.VISIBLE);
                        tvEmpty.setText("Failed to load notifications: " + message);
                        recyclerView.setVisibility(View.GONE);
                    }
                });
    }

    private List<Map<String, Object>> filterHiddenNotifications(List<Map<String, Object>> notifications) {
        Set<String> hiddenIds = getHiddenNotificationIds();
        List<Map<String, Object>> visible = new ArrayList<>();
        for (Map<String, Object> notification : notifications) {
            String id = (String) notification.get("id");
            if (id == null || !hiddenIds.contains(id)) {
                visible.add(notification);
            }
        }
        return visible;
    }

    private void hideNotificationLocally(String notificationId) {
        if (notificationId == null) return;
        Set<String> hiddenIds = getHiddenNotificationIds();
        hiddenIds.add(notificationId);
        getHiddenPrefs().edit().putStringSet("deleted_notifications", hiddenIds).apply();
    }

    private Set<String> getHiddenNotificationIds() {
        return new HashSet<>(getHiddenPrefs()
                .getStringSet("deleted_notifications", new HashSet<>()));
    }

    private SharedPreferences getHiddenPrefs() {
        String uid = AdminSession.getInstance().getUid();
        if (uid == null || uid.isEmpty()) {
            uid = AdminSession.getInstance().getDepartment();
        }
        if (uid == null || uid.isEmpty()) {
            uid = "unknown_admin";
        }
        return getSharedPreferences("EventifyAdminPrefs_" + uid, MODE_PRIVATE);
    }

    private void updateEmptyState(List<Map<String, Object>> notifications) {
        boolean empty = notifications.isEmpty();
        tvEmpty.setVisibility(empty ? View.VISIBLE : View.GONE);
        recyclerView.setVisibility(empty ? View.GONE : View.VISIBLE);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (listenerRegistration != null) {
            listenerRegistration.remove();
        }
        // Mark current items as read locally before leaving
        if (!currentNotifications.isEmpty()) {
            AdminNotificationPrefs.markAllRead(this, currentNotifications);
        }
    }
}
