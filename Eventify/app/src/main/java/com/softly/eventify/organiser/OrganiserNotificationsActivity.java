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

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Shows the organiser's in-app notifications — currently used for PR approval/rejection alerts.
 */
public class OrganiserNotificationsActivity extends AppCompatActivity {

    private RecyclerView recyclerView;
    private TextView     tvEmpty;
    private NotifAdapter adapter;
    private ListenerRegistration listener;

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
        if (uid == null) { showEmpty(); return; }

        listener = FirestoreEventRepository.getInstance()
                .listenToOrganiserNotifications(uid,
                        new FirestoreEventRepository.OnOrganiserNotificationsCallback() {
                            @Override
                            public void onSuccess(List<Map<String, Object>> notifications) {
                                adapter.setItems(notifications);
                                boolean empty = notifications.isEmpty();
                                tvEmpty.setVisibility(empty ? View.VISIBLE : View.GONE);
                                recyclerView.setVisibility(empty ? View.GONE : View.VISIBLE);
                            }

                            @Override
                            public void onFailure(String message) {
                                showEmpty();
                            }
                        });
    }

    private void showEmpty() {
        tvEmpty.setVisibility(View.VISIBLE);
        recyclerView.setVisibility(View.GONE);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (listener != null) listener.remove();
    }

    // ── Inner adapter ─────────────────────────────────────────────────────────

    static class NotifAdapter extends RecyclerView.Adapter<NotifAdapter.VH> {

        private List<Map<String, Object>> items = new ArrayList<>();

        void setItems(List<Map<String, Object>> list) {
            this.items = new ArrayList<>(list);
            notifyDataSetChanged();
        }

        @NonNull @Override
        public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.organiser_item_notification, parent, false);
            return new VH(v);
        }

        @Override
        public void onBindViewHolder(@NonNull VH h, int position) {
            Map<String, Object> item = items.get(position);
            android.content.Context ctx = h.itemView.getContext();

            String status  = (String) item.get("status");
            String purpose = (String) item.get("prRequestPurpose");
            String message = (String) item.get("message");

            boolean approved = "APPROVED".equalsIgnoreCase(status);

            h.tvTitle.setText(approved ? "PR Request Approved" : "PR Request Rejected");
            h.tvMessage.setText(message != null ? message
                    : (purpose != null ? "Your PR for \"" + purpose + "\" has been "
                    + (approved ? "approved." : "rejected.") : "Status updated."));

            h.ivIcon.setImageResource(approved ? R.drawable.ic_check_circle : R.drawable.ic_cancel_circle);
            h.ivIcon.setColorFilter(ContextCompat.getColor(ctx,
                    approved ? R.color.success_green : R.color.danger_red));
        }

        @Override public int getItemCount() { return items.size(); }

        static class VH extends RecyclerView.ViewHolder {
            TextView  tvTitle, tvMessage;
            ImageView ivIcon;
            VH(@NonNull View v) {
                super(v);
                tvTitle   = v.findViewById(R.id.tvTitle);
                tvMessage = v.findViewById(R.id.tvMessage);
                ivIcon    = v.findViewById(R.id.ivIcon);
            }
        }
    }
}
