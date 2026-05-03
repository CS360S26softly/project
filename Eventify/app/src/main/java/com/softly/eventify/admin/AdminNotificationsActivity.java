package com.softly.eventify.admin;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.firestore.ListenerRegistration;
import com.softly.eventify.R;
import com.softly.eventify.admin.adapter.AdminNotificationAdapter;
import com.softly.eventify.service.FirestoreEventRepository;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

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

        loadNotifications();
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
                        currentNotifications = notifications;
                        adapter.setItems(notifications);
                        
                        if (notifications.isEmpty()) {
                            tvEmpty.setVisibility(View.VISIBLE);
                            recyclerView.setVisibility(View.GONE);
                        } else {
                            tvEmpty.setVisibility(View.GONE);
                            recyclerView.setVisibility(View.VISIBLE);
                        }
                    }

                    @Override
                    public void onFailure(String message) {
                        tvEmpty.setVisibility(View.VISIBLE);
                        tvEmpty.setText("Failed to load notifications: " + message);
                        recyclerView.setVisibility(View.GONE);
                    }
                });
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
