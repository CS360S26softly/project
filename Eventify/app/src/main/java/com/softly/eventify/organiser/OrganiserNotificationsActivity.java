package com.softly.eventify.organiser;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.firestore.ListenerRegistration;
import com.softly.eventify.R;
import com.softly.eventify.service.FirestoreEventRepository;
import com.softly.eventify.service.FirestoreStallRepository;
import com.softly.eventify.service.FirestoreStallRepository.OrganiserNotifItem;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Shows organiser notifications for PR and stall approval workflows.
 */
public class OrganiserNotificationsActivity extends AppCompatActivity {

    private RecyclerView recyclerView;
    private TextView     tvEmpty;
    private NotifAdapter adapter;

    private ListenerRegistration prListener;
    private ListenerRegistration stallListener;

    private final List<DisplayNotification> prNotifications    = new ArrayList<>();
    private final List<DisplayNotification> stallNotifications = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.organiser_activity_notifications);

        recyclerView = findViewById(R.id.recyclerView);
        tvEmpty      = findViewById(R.id.tvEmpty);

        ((ImageButton) findViewById(R.id.btnBack)).setOnClickListener(v -> finish());

        adapter = new NotifAdapter();
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(adapter);

        loadNotifications();
    }

    private void loadNotifications() {
        String uid = OrganiserSession.getInstance().getUid();
        if (uid == null) {
            showEmpty();
            return;
        }

        prListener = FirestoreEventRepository.getInstance()
                .listenToOrganiserNotifications(uid,
                        new FirestoreEventRepository.OnOrganiserNotificationsCallback() {
                            @Override
                            public void onSuccess(List<Map<String, Object>> notifications) {
                                prNotifications.clear();
                                for (Map<String, Object> notification : notifications) {
                                    prNotifications.add(DisplayNotification.fromPR(notification));
                                }
                                refreshList();
                            }

                            @Override
                            public void onFailure(String message) {
                                prNotifications.clear();
                                refreshList();
                            }
                        });

        stallListener = FirestoreStallRepository.getInstance()
                .listenToOrganiserNotifications(uid,
                        new FirestoreStallRepository.OnOrganiserNotifsCallback() {
                            @Override
                            public void onSuccess(List<OrganiserNotifItem> items) {
                                stallNotifications.clear();
                                for (OrganiserNotifItem item : items) {
                                    stallNotifications.add(DisplayNotification.fromStall(item));
                                }
                                refreshList();
                            }

                            @Override
                            public void onFailure(String message) {
                                stallNotifications.clear();
                                refreshList();
                            }
                        });
    }

    private void refreshList() {
        List<DisplayNotification> all = new ArrayList<>();
        all.addAll(prNotifications);
        all.addAll(stallNotifications);
        all.sort((a, b) -> Long.compare(b.sentAt, a.sentAt));

        adapter.setItems(all);
        boolean empty = all.isEmpty();
        tvEmpty.setVisibility(empty ? View.VISIBLE : View.GONE);
        recyclerView.setVisibility(empty ? View.GONE : View.VISIBLE);
    }

    private void showEmpty() {
        tvEmpty.setVisibility(View.VISIBLE);
        recyclerView.setVisibility(View.GONE);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (prListener != null) { prListener.remove(); prListener = null; }
        if (stallListener != null) { stallListener.remove(); stallListener = null; }
    }

    private static class DisplayNotification {
        final String title;
        final String message;
        final String date;
        final long sentAt;
        final boolean positive;
        final int iconRes;

        DisplayNotification(String title, String message, String date,
                            long sentAt, boolean positive, int iconRes) {
            this.title = title;
            this.message = message;
            this.date = date;
            this.sentAt = sentAt;
            this.positive = positive;
            this.iconRes = iconRes;
        }

        static DisplayNotification fromPR(Map<String, Object> item) {
            String status = (String) item.get("status");
            String purpose = (String) item.get("prRequestPurpose");
            String message = (String) item.get("message");
            long sentAt = asLong(item.get("sentAt"));
            boolean approved = "APPROVED".equalsIgnoreCase(status);
            String title = approved ? "PR Request Approved" : "PR Request Rejected";
            String body = message != null ? message
                    : (purpose != null ? "Your PR for \"" + purpose + "\" has been "
                    + (approved ? "approved." : "rejected.") : "Status updated.");
            return new DisplayNotification(
                    title,
                    body,
                    formatDate(sentAt),
                    sentAt,
                    approved,
                    approved ? R.drawable.ic_check_circle : R.drawable.ic_cancel_circle
            );
        }

        static DisplayNotification fromStall(OrganiserNotifItem item) {
            String stallName = item.stallName != null ? item.stallName : "Stall";
            return new DisplayNotification(
                    stallName,
                    item.message != null ? item.message : "",
                    item.getFormattedDate(),
                    item.sentAt,
                    true,
                    R.drawable.ic_store
            );
        }

        private static long asLong(Object value) {
            return value instanceof Number ? ((Number) value).longValue() : 0L;
        }

        private static String formatDate(long sentAt) {
            if (sentAt <= 0) return "";
            return new java.text.SimpleDateFormat("dd/MM/yyyy", java.util.Locale.getDefault())
                    .format(new java.util.Date(sentAt));
        }
    }

    private static class NotifAdapter extends RecyclerView.Adapter<NotifAdapter.VH> {

        private List<DisplayNotification> items = new ArrayList<>();

        void setItems(List<DisplayNotification> list) {
            this.items = new ArrayList<>(list);
            notifyDataSetChanged();
        }

        @NonNull
        @Override
        public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.organiser_item_notification, parent, false);
            return new VH(v);
        }

        @Override
        public void onBindViewHolder(@NonNull VH h, int position) {
            DisplayNotification item = items.get(position);
            android.content.Context ctx = h.itemView.getContext();

            h.tvTitle.setText(item.title);
            h.tvMessage.setText(item.message);
            h.tvDate.setText(item.date);
            h.tvDate.setVisibility(item.date.isEmpty() ? View.GONE : View.VISIBLE);
            h.ivIcon.setImageResource(item.iconRes);
            h.ivIcon.setColorFilter(ContextCompat.getColor(ctx,
                    item.positive ? R.color.success_green : R.color.danger_red));
        }

        @Override
        public int getItemCount() {
            return items.size();
        }

        static class VH extends RecyclerView.ViewHolder {
            TextView tvTitle, tvMessage, tvDate;
            ImageView ivIcon;

            VH(@NonNull View v) {
                super(v);
                tvTitle   = v.findViewById(R.id.tvTitle);
                tvMessage = v.findViewById(R.id.tvMessage);
                tvDate    = v.findViewById(R.id.tvDate);
                ivIcon    = v.findViewById(R.id.ivIcon);
            }
        }
    }
}
