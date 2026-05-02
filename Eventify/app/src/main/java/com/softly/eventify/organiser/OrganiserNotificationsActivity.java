package com.softly.eventify.organiser;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.firestore.ListenerRegistration;
import com.softly.eventify.R;
import com.softly.eventify.service.FirestoreStallRepository;
import com.softly.eventify.service.FirestoreStallRepository.OrganiserNotifItem;

import java.util.ArrayList;
import java.util.List;

/**
 * Shows all stall-approval notifications for the current organiser.
 */
public class OrganiserNotificationsActivity extends AppCompatActivity {

    private TextView             tvEmpty;
    private View                 cardNotifications;
    private ListenerRegistration listener;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.organiser_activity_notifications);

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        tvEmpty           = findViewById(R.id.tvEmpty);
        cardNotifications = findViewById(R.id.cardNotifications);

        RecyclerView rv = findViewById(R.id.rvNotifications);
        NotifAdapter adapter = new NotifAdapter();
        rv.setLayoutManager(new LinearLayoutManager(this));
        rv.setAdapter(adapter);

        String uid = OrganiserSession.getInstance().getUid();
        if (uid == null) { tvEmpty.setVisibility(View.VISIBLE); return; }

        listener = FirestoreStallRepository.getInstance()
                .listenToOrganiserNotifications(uid, new FirestoreStallRepository.OnOrganiserNotifsCallback() {
                    @Override
                    public void onSuccess(List<OrganiserNotifItem> items) {
                        if (items.isEmpty()) {
                            tvEmpty.setVisibility(View.VISIBLE);
                            cardNotifications.setVisibility(View.GONE);
                        } else {
                            tvEmpty.setVisibility(View.GONE);
                            cardNotifications.setVisibility(View.VISIBLE);
                            adapter.setItems(items);
                        }
                    }

                    @Override
                    public void onFailure(String message) {
                        tvEmpty.setVisibility(View.VISIBLE);
                        cardNotifications.setVisibility(View.GONE);
                    }
                });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (listener != null) { listener.remove(); listener = null; }
    }

    // ── Inline adapter ────────────────────────────────────────────────────────

    private static class NotifAdapter extends RecyclerView.Adapter<NotifAdapter.VH> {

        private final List<OrganiserNotifItem> items = new ArrayList<>();

        void setItems(List<OrganiserNotifItem> newItems) {
            items.clear();
            items.addAll(newItems);
            notifyDataSetChanged();
        }

        @NonNull @Override
        public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.organiser_item_notification, parent, false);
            return new VH(v);
        }

        @Override
        public void onBindViewHolder(@NonNull VH vh, int position) {
            OrganiserNotifItem item = items.get(position);
            vh.tvStallName.setText(item.stallName != null ? item.stallName : "Stall");
            vh.tvMessage.setText(item.message   != null ? item.message   : "");
            vh.tvDate.setText(item.getFormattedDate());
        }

        @Override public int getItemCount() { return items.size(); }

        static class VH extends RecyclerView.ViewHolder {
            TextView tvStallName, tvMessage, tvDate;
            VH(@NonNull View v) {
                super(v);
                tvStallName = v.findViewById(R.id.tvStallName);
                tvMessage   = v.findViewById(R.id.tvMessage);
                tvDate      = v.findViewById(R.id.tvDate);
            }
        }
    }
}
