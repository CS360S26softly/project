package com.softly.eventify.organiser;

import android.content.Intent;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.firestore.ListenerRegistration;
import com.softly.eventify.R;
import com.softly.eventify.model.FirestorePRRequest;
import com.softly.eventify.service.FirestoreEventRepository;

import java.util.ArrayList;
import java.util.List;

/**
 * Shows the organiser's submitted PR requests with their current approval status.
 * Tapping a PENDING request opens it for editing.
 */
public class ViewPRRequestsActivity extends AppCompatActivity {

    private RecyclerView recyclerView;
    private TextView     tvEmpty;
    private ProgressBar  progressBar;

    private PRAdapter           adapter;
    private ListenerRegistration listener;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.organiser_activity_view_pr_requests);

        recyclerView = findViewById(R.id.recyclerView);
        tvEmpty      = findViewById(R.id.tvEmpty);
        progressBar  = findViewById(R.id.progressBar);

        ((ImageButton) findViewById(R.id.btnBack)).setOnClickListener(v -> finish());
        findViewById(R.id.btnNewPR).setOnClickListener(v ->
                startActivity(new Intent(this, CreatePRRequestActivity.class)));

        adapter = new PRAdapter();
        adapter.setOnClickListener(pr -> {
            if ("PENDING".equalsIgnoreCase(pr.getStatus())) {
                Intent intent = new Intent(this, CreatePRRequestActivity.class);
                intent.putExtra(CreatePRRequestActivity.EXTRA_PR_ID, pr.getId());
                startActivity(intent);
            }
        });
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(adapter);

        loadPRRequests();
    }

    private void loadPRRequests() {
        progressBar.setVisibility(View.VISIBLE);
        String uid = OrganiserSession.getInstance().getUid();
        if (uid == null) { progressBar.setVisibility(View.GONE); return; }

        listener = FirestoreEventRepository.getInstance()
                .listenToOrganiserPRRequests(uid, new FirestoreEventRepository.OnPRRequestsLoadedCallback() {
                    @Override
                    public void onSuccess(List<FirestorePRRequest> requests) {
                        progressBar.setVisibility(View.GONE);
                        adapter.setItems(requests);
                        tvEmpty.setVisibility(requests.isEmpty() ? View.VISIBLE : View.GONE);
                        recyclerView.setVisibility(requests.isEmpty() ? View.GONE : View.VISIBLE);
                    }

                    @Override
                    public void onFailure(String message) {
                        progressBar.setVisibility(View.GONE);
                        tvEmpty.setText("Failed to load PR requests.");
                        tvEmpty.setVisibility(View.VISIBLE);
                    }
                });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (listener != null) listener.remove();
    }

    // ── Inner adapter ─────────────────────────────────────────────────────────

    interface OnPRClickListener { void onClick(FirestorePRRequest pr); }

    static class PRAdapter extends RecyclerView.Adapter<PRAdapter.VH> {

        private List<FirestorePRRequest> items = new ArrayList<>();
        private OnPRClickListener        clickListener;

        void setItems(List<FirestorePRRequest> list) {
            this.items = new ArrayList<>(list);
            notifyDataSetChanged();
        }

        void setOnClickListener(OnPRClickListener l) { this.clickListener = l; }

        @NonNull @Override
        public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.organiser_item_pr_request_card, parent, false);
            return new VH(v);
        }

        @Override
        public void onBindViewHolder(@NonNull VH h, int position) {
            FirestorePRRequest pr  = items.get(position);
            android.content.Context ctx = h.itemView.getContext();

            h.tvPurpose.setText(pr.getPurpose() != null ? pr.getPurpose() : "—");
            h.tvVendor.setText(pr.getVendorName() != null ? pr.getVendorName() : "—");
            h.tvAmount.setText(pr.getFormattedAmount());
            h.tvLinkedEvent.setText(pr.getLinkedEventDisplayTitle());

            // Status badge
            String status = pr.getStatus() != null ? pr.getStatus() : "PENDING";
            h.tvStatusBadge.setText(statusLabel(status));
            GradientDrawable bg = (GradientDrawable) h.tvStatusBadge.getBackground().mutate();
            bg.setColor(statusColor(ctx, status));
            h.tvStatusBadge.setBackground(bg);
            h.tvStatusBadge.setTextColor(ContextCompat.getColor(ctx,
                    "REJECTED".equalsIgnoreCase(status) ? R.color.white : R.color.dark_text));

            // Only PENDING items are clickable (for editing)
            h.itemView.setOnClickListener("PENDING".equalsIgnoreCase(status) && clickListener != null
                    ? v -> clickListener.onClick(pr) : null);
            h.itemView.setAlpha("PENDING".equalsIgnoreCase(status) ? 1f : 0.85f);
        }

        @Override public int getItemCount() { return items.size(); }

        static class VH extends RecyclerView.ViewHolder {
            TextView tvPurpose, tvStatusBadge, tvVendor, tvAmount, tvLinkedEvent;
            VH(@NonNull View v) {
                super(v);
                tvPurpose     = v.findViewById(R.id.tvPurpose);
                tvStatusBadge = v.findViewById(R.id.tvStatusBadge);
                tvVendor      = v.findViewById(R.id.tvVendor);
                tvAmount      = v.findViewById(R.id.tvAmount);
                tvLinkedEvent = v.findViewById(R.id.tvLinkedEvent);
            }
        }

        private static String statusLabel(String s) {
            if (s == null) return "Pending";
            switch (s.toUpperCase()) {
                case "APPROVED": return "Approved";
                case "REJECTED": return "Rejected";
                default:         return "Pending";
            }
        }

        private static int statusColor(android.content.Context ctx, String s) {
            if (s == null) return ContextCompat.getColor(ctx, R.color.alert_amber);
            switch (s.toUpperCase()) {
                case "APPROVED": return ContextCompat.getColor(ctx, R.color.success_green);
                case "REJECTED": return ContextCompat.getColor(ctx, R.color.danger_red);
                default:         return ContextCompat.getColor(ctx, R.color.alert_amber);
            }
        }
    }
}
