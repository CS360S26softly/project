package com.softly.eventify.admin.adapter;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;
import com.softly.eventify.R;
import com.softly.eventify.model.FirestoreStall;

import java.util.ArrayList;
import java.util.List;

/**
 * RecyclerView adapter for the admin stall-request list.
 * Inline Approve/Reject for PENDING stalls; Cancel for APPROVED stalls.
 */
public class AdminStallRequestAdapter extends RecyclerView.Adapter<AdminStallRequestAdapter.ViewHolder> {

    public interface OnItemClickListener {
        void onItemClick(FirestoreStall stall);
    }

    public interface OnActionListener {
        void onApprove(FirestoreStall stall);
        void onReject(FirestoreStall stall);
        void onCancel(FirestoreStall stall);
    }

    private List<FirestoreStall> stalls = new ArrayList<>();
    private OnActionListener listener;
    private OnItemClickListener itemClickListener;

    public void setOnActionListener(OnActionListener listener) {
        this.listener = listener;
    }

    public void setOnItemClickListener(OnItemClickListener itemClickListener) {
        this.itemClickListener = itemClickListener;
    }

    public void setStalls(List<FirestoreStall> stalls) {
        this.stalls = new ArrayList<>(stalls);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.admin_item_stall_request_card, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        FirestoreStall stall = stalls.get(position);
        Context ctx = holder.itemView.getContext();
        holder.itemView.setOnClickListener(v -> {
            if (itemClickListener != null) itemClickListener.onItemClick(stall);
        });

        holder.tvStallName.setText(stall.getStallName() != null ? stall.getStallName() : "Untitled Stall");

        String orgName = stall.getOrganizationName();
        holder.tvOrgBadge.setText(orgName != null && !orgName.isEmpty() ? orgName : "—");

        // Date
        holder.tvDate.setText(stall.getFormattedDate());

        // Time range
        holder.tvTime.setText(stall.getFormattedHours());

        // Venue
        holder.tvVenue.setText(stall.getVenue() != null ? stall.getVenue() : "TBD");

        // Organiser
        String organiserName = stall.getOrganiserName() != null ? stall.getOrganiserName() : "Unknown";
        holder.tvOrganiser.setText("Submitted by " + organiserName);

        // Status badge
        String status = stall.getStatus() != null ? stall.getStatus() : "PENDING";
        GradientDrawable statusBg = (GradientDrawable) holder.tvStatusBadge.getBackground().mutate();

        if ("APPROVED".equalsIgnoreCase(status)) {
            statusBg.setColor(ContextCompat.getColor(ctx, R.color.success_green));
            holder.tvStatusBadge.setTextColor(ContextCompat.getColor(ctx, R.color.dark_text));
            holder.tvStatusBadge.setText("Approved");
        } else if ("PENDING".equalsIgnoreCase(status)) {
            statusBg.setColor(ContextCompat.getColor(ctx, R.color.alert_amber));
            holder.tvStatusBadge.setTextColor(ContextCompat.getColor(ctx, R.color.dark_text));
            holder.tvStatusBadge.setText("Pending");
        } else if ("REJECTED".equalsIgnoreCase(status)) {
            statusBg.setColor(ContextCompat.getColor(ctx, R.color.danger_red));
            holder.tvStatusBadge.setTextColor(ContextCompat.getColor(ctx, R.color.white));
            holder.tvStatusBadge.setText("Rejected");
        } else if ("CANCELLED".equalsIgnoreCase(status)) {
            statusBg.setColor(ContextCompat.getColor(ctx, R.color.danger_red));
            holder.tvStatusBadge.setTextColor(ContextCompat.getColor(ctx, R.color.white));
            holder.tvStatusBadge.setText("Cancelled");
        } else {
            statusBg.setColor(ContextCompat.getColor(ctx, R.color.primary_color));
            holder.tvStatusBadge.setTextColor(ContextCompat.getColor(ctx, R.color.primary_text_color));
            holder.tvStatusBadge.setText(status);
        }
        holder.tvStatusBadge.setBackground(statusBg);

        // Action buttons: show Approve+Reject for PENDING, Cancel for APPROVED, hide for others
        if ("PENDING".equalsIgnoreCase(status)) {
            holder.btnApprove.setVisibility(View.VISIBLE);
            holder.btnReject.setVisibility(View.VISIBLE);
            holder.btnCancel.setVisibility(View.GONE);
            holder.layoutActionButtons.setVisibility(View.VISIBLE);
        } else if ("APPROVED".equalsIgnoreCase(status)) {
            holder.btnApprove.setVisibility(View.GONE);
            holder.btnReject.setVisibility(View.GONE);
            holder.btnCancel.setVisibility(View.VISIBLE);
            holder.layoutActionButtons.setVisibility(View.VISIBLE);
        } else {
            holder.layoutActionButtons.setVisibility(View.GONE);
        }

        holder.btnApprove.setOnClickListener(v -> {
            if (listener != null) listener.onApprove(stall);
        });
        holder.btnReject.setOnClickListener(v -> {
            if (listener != null) listener.onReject(stall);
        });
        // Ensure Cancel button is visible and functional for APPROVED stalls
        if ("APPROVED".equalsIgnoreCase(status)) {
            holder.btnCancel.setVisibility(View.VISIBLE);
            holder.btnCancel.setOnClickListener(v -> {
                if (listener != null) listener.onCancel(stall);
            });
        }
    }

    @Override
    public int getItemCount() {
        return stalls.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        TextView       tvStatusBadge, tvOrgBadge, tvStallName, tvDate, tvTime, tvVenue, tvOrganiser;
        MaterialButton btnApprove, btnReject, btnCancel;
        View           layoutActionButtons;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvStatusBadge       = itemView.findViewById(R.id.tvStatusBadge);
            tvOrgBadge          = itemView.findViewById(R.id.tvOrgBadge);
            tvStallName         = itemView.findViewById(R.id.tvStallName);
            tvDate              = itemView.findViewById(R.id.tvDate);
            tvTime              = itemView.findViewById(R.id.tvTime);
            tvVenue             = itemView.findViewById(R.id.tvVenue);
            tvOrganiser         = itemView.findViewById(R.id.tvOrganiser);
            btnApprove          = itemView.findViewById(R.id.btnApprove);
            btnReject           = itemView.findViewById(R.id.btnReject);
            btnCancel           = itemView.findViewById(R.id.btnCancel);
            layoutActionButtons = itemView.findViewById(R.id.layoutActionButtons);
        }
    }
}
