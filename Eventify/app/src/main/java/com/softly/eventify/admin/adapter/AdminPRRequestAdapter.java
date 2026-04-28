package com.softly.eventify.admin.adapter;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.softly.eventify.R;
import com.softly.eventify.model.FirestorePRRequest;

import java.util.ArrayList;
import java.util.List;

/**
 * RecyclerView adapter for the admin PR-request list.
 */
public class AdminPRRequestAdapter extends RecyclerView.Adapter<AdminPRRequestAdapter.ViewHolder> {

    public interface OnItemClickListener {
        void onItemClick(FirestorePRRequest pr);
    }

    private List<FirestorePRRequest> items = new ArrayList<>();
    private OnItemClickListener      listener;

    public void setOnItemClickListener(OnItemClickListener l) { this.listener = l; }

    public void setItems(List<FirestorePRRequest> list) {
        this.items = new ArrayList<>(list);
        notifyDataSetChanged();
    }

    @NonNull @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.admin_item_pr_request_card, parent, false);
        return new ViewHolder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder h, int position) {
        FirestorePRRequest pr  = items.get(position);
        Context            ctx = h.itemView.getContext();

        h.itemView.setOnClickListener(v -> { if (listener != null) listener.onItemClick(pr); });

        h.tvPurpose.setText(pr.getPurpose() != null ? pr.getPurpose() : "—");
        h.tvOrganiser.setText(pr.getOrganiserName() != null
                ? "Submitted by " + pr.getOrganiserName() : "—");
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

        // PR Number row — visible only for approved PRs with an assigned number
        String prNumber = pr.getPrNumber();
        if (prNumber != null && !prNumber.isEmpty()) {
            h.rowPrNumber.setVisibility(View.VISIBLE);
            h.tvPrNumber.setText("PR# " + prNumber);
        } else {
            h.rowPrNumber.setVisibility(View.GONE);
        }
    }

    @Override public int getItemCount() { return items.size(); }

    static class ViewHolder extends RecyclerView.ViewHolder {
        TextView     tvPurpose, tvStatusBadge, tvOrganiser, tvAmount, tvLinkedEvent, tvPrNumber;
        LinearLayout rowPrNumber;

        ViewHolder(@NonNull View v) {
            super(v);
            tvPurpose     = v.findViewById(R.id.tvPurpose);
            tvStatusBadge = v.findViewById(R.id.tvStatusBadge);
            tvOrganiser   = v.findViewById(R.id.tvOrganiser);
            tvAmount      = v.findViewById(R.id.tvAmount);
            tvLinkedEvent = v.findViewById(R.id.tvLinkedEvent);
            tvPrNumber    = v.findViewById(R.id.tvPrNumber);
            rowPrNumber   = v.findViewById(R.id.rowPrNumber);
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

    private static int statusColor(Context ctx, String s) {
        if (s == null) return ContextCompat.getColor(ctx, R.color.alert_amber);
        switch (s.toUpperCase()) {
            case "APPROVED": return ContextCompat.getColor(ctx, R.color.success_green);
            case "REJECTED": return ContextCompat.getColor(ctx, R.color.danger_red);
            default:         return ContextCompat.getColor(ctx, R.color.alert_amber);
        }
    }
}
