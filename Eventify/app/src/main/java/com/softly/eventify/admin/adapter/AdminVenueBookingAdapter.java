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
import com.softly.eventify.model.FirestoreVenueBooking;

import java.util.ArrayList;
import java.util.List;

/**
 * RecyclerView adapter for the admin venue-booking list.
 */
public class AdminVenueBookingAdapter extends RecyclerView.Adapter<AdminVenueBookingAdapter.ViewHolder> {

    public interface OnItemClickListener {
        void onItemClick(FirestoreVenueBooking booking);
    }

    private List<FirestoreVenueBooking> items = new ArrayList<>();
    private OnItemClickListener         listener;

    public void setOnItemClickListener(OnItemClickListener l) { this.listener = l; }

    public void setItems(List<FirestoreVenueBooking> list) {
        this.items = new ArrayList<>(list);
        notifyDataSetChanged();
    }

    @NonNull @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.admin_item_venue_booking_card, parent, false);
        return new ViewHolder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder h, int position) {
        FirestoreVenueBooking b   = items.get(position);
        Context               ctx = h.itemView.getContext();

        h.itemView.setOnClickListener(v -> { if (listener != null) listener.onItemClick(b); });

        h.tvTitle.setText(b.getTitle() != null ? b.getTitle() : "—");
        h.tvOrganiser.setText(b.getOrganiserName() != null ? b.getOrganiserName() : "—");

        // Linked event row — show only when linked to a specific event
        if (b.hasLinkedEvent()) {
            h.rowLinkedEvent.setVisibility(View.VISIBLE);
            h.tvLinkedEvent.setText(b.getLinkedEventDisplayTitle());
        } else {
            h.rowLinkedEvent.setVisibility(View.GONE);
        }

        String schedule = b.getFormattedSchedule();
        if (schedule.isEmpty()) {
            h.rowDateTime.setVisibility(View.GONE);
        } else {
            h.rowDateTime.setVisibility(View.VISIBLE);
            h.tvDateTime.setText(schedule);
        }

        h.tvRequestedVenue.setText(b.getRequestedVenue() != null ? b.getRequestedVenue() : "—");
        h.tvCapacity.setText(b.getRequestedCapacity() + " capacity");

        // Status badge
        String status = b.getStatus() != null ? b.getStatus() : "PENDING";
        h.tvStatusBadge.setText(statusLabel(status));
        GradientDrawable bg = (GradientDrawable) h.tvStatusBadge.getBackground().mutate();
        bg.setStroke(0, 0);
        bg.setColor(statusColor(ctx, status));
        h.tvStatusBadge.setBackground(bg);
        h.tvStatusBadge.setTextColor(ContextCompat.getColor(ctx,
                R.color.dark_text));

        // Alternate venue tag + row — visible only when admin assigned a different venue
        if (b.hasAlternateVenue()) {
            h.tvAltVenueTag.setVisibility(View.VISIBLE);
            h.rowAlternateVenue.setVisibility(View.VISIBLE);
            h.tvAlternateVenue.setText("Alt: " + b.getAlternateVenue());
            h.strikeRequestedVenue.setVisibility(View.VISIBLE);
            h.tvRequestedVenue.setTextColor(ContextCompat.getColor(ctx, R.color.danger_red));
            h.ivRequestedVenueIcon.setColorFilter(ContextCompat.getColor(ctx, R.color.danger_red));
        } else {
            h.tvAltVenueTag.setVisibility(View.GONE);
            h.rowAlternateVenue.setVisibility(View.GONE);
            h.strikeRequestedVenue.setVisibility(View.GONE);
            h.tvRequestedVenue.setTextColor(ContextCompat.getColor(ctx, R.color.secondary_text_color));
            h.ivRequestedVenueIcon.setColorFilter(ContextCompat.getColor(ctx, R.color.tertiary_text_color));
        }
    }

    @Override public int getItemCount() { return items.size(); }

    static class ViewHolder extends RecyclerView.ViewHolder {
        TextView     tvTitle, tvAltVenueTag, tvStatusBadge, tvOrganiser, tvLinkedEvent, tvDateTime, tvRequestedVenue, tvAlternateVenue, tvCapacity;
        LinearLayout rowLinkedEvent, rowDateTime, rowAlternateVenue;
        android.view.View strikeRequestedVenue;
        android.widget.ImageView ivRequestedVenueIcon;

        ViewHolder(@NonNull View v) {
            super(v);
            tvTitle               = v.findViewById(R.id.tvTitle);
            tvAltVenueTag         = v.findViewById(R.id.tvAltVenueTag);
            tvStatusBadge         = v.findViewById(R.id.tvStatusBadge);
            tvOrganiser           = v.findViewById(R.id.tvOrganiser);
            tvLinkedEvent         = v.findViewById(R.id.tvLinkedEvent);
            rowLinkedEvent        = v.findViewById(R.id.rowLinkedEvent);
            tvDateTime            = v.findViewById(R.id.tvDateTime);
            rowDateTime           = v.findViewById(R.id.rowDateTime);
            tvRequestedVenue      = v.findViewById(R.id.tvRequestedVenue);
            tvAlternateVenue      = v.findViewById(R.id.tvAlternateVenue);
            tvCapacity            = v.findViewById(R.id.tvCapacity);
            rowAlternateVenue     = v.findViewById(R.id.rowAlternateVenue);
            strikeRequestedVenue  = v.findViewById(R.id.strikeRequestedVenue);
            ivRequestedVenueIcon  = v.findViewById(R.id.ivRequestedVenueIcon);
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
