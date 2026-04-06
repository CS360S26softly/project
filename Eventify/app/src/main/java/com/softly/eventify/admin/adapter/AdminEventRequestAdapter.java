package com.softly.eventify.admin.adapter;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.softly.eventify.R;
import com.softly.eventify.model.FirestoreEvent;

import java.util.ArrayList;
import java.util.List;

public class AdminEventRequestAdapter extends RecyclerView.Adapter<AdminEventRequestAdapter.ViewHolder> {

    private List<FirestoreEvent> events = new ArrayList<>();

    public void setEvents(List<FirestoreEvent> events) {
        this.events = new ArrayList<>(events);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.admin_item_event_request_card, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        FirestoreEvent event = events.get(position);
        Context ctx = holder.itemView.getContext();

        holder.tvTitle.setText(event.getTitle() != null ? event.getTitle() : "Untitled Event");
        holder.tvDate.setText(event.getFormattedDate());
        holder.tvVenue.setText(event.getVenue() != null ? event.getVenue() : "TBD");
        holder.tvOrganiser.setText("Organized by " + (event.getOrganiserName() != null ? event.getOrganiserName() : "Unknown"));

        String status = event.getStatus() != null ? event.getStatus() : "PENDING";
        GradientDrawable statusBg = (GradientDrawable) holder.tvStatusBadge.getBackground().mutate();
        
        if ("ACTIVE".equalsIgnoreCase(status) || "APPROVED".equalsIgnoreCase(status) || "COMPLETED".equalsIgnoreCase(status)) {
            statusBg.setColor(ContextCompat.getColor(ctx, R.color.success_green));
            holder.tvStatusBadge.setTextColor(ContextCompat.getColor(ctx, R.color.black));
            holder.tvStatusBadge.setText("Published");
        } else if ("PENDING".equalsIgnoreCase(status)) {
            statusBg.setColor(ContextCompat.getColor(ctx, R.color.alert_amber));
            holder.tvStatusBadge.setTextColor(ContextCompat.getColor(ctx, R.color.black));
            holder.tvStatusBadge.setText("Pending");
        } else if ("REJECTED".equalsIgnoreCase(status) || "CANCELLED".equalsIgnoreCase(status)) {
            statusBg.setColor(ContextCompat.getColor(ctx, R.color.danger_red));
            holder.tvStatusBadge.setTextColor(ContextCompat.getColor(ctx, R.color.white));
            holder.tvStatusBadge.setText("Rejected");
        } else {
            statusBg.setColor(ContextCompat.getColor(ctx, R.color.primary_color));
            holder.tvStatusBadge.setTextColor(ContextCompat.getColor(ctx, R.color.primary_text_color));
            holder.tvStatusBadge.setText(status);
        }
        
        holder.tvStatusBadge.setBackground(statusBg);

        String category = event.getCategory() != null ? event.getCategory() : "Uncategorized";
        String displayCategory = category.replace("_AND_", " & ").replace("_", " ");
        String[] words = displayCategory.split(" ");
        StringBuilder formattedCategory = new StringBuilder();
        for (String word : words) {
            if (word.length() > 0) {
                formattedCategory.append(word.substring(0, 1).toUpperCase()).append(word.substring(1).toLowerCase()).append(" ");
            }
        }
        holder.tvCategoryBadge.setText(formattedCategory.toString().trim());
    }

    @Override
    public int getItemCount() {
        return events.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        ImageView ivEventImage;
        TextView tvStatusBadge, tvCategoryBadge, tvTitle, tvDate, tvVenue, tvOrganiser;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            ivEventImage = itemView.findViewById(R.id.ivEventImage);
            tvStatusBadge = itemView.findViewById(R.id.tvStatusBadge);
            tvCategoryBadge = itemView.findViewById(R.id.tvCategoryBadge);
            tvTitle = itemView.findViewById(R.id.tvTitle);
            tvDate = itemView.findViewById(R.id.tvDate);
            tvVenue = itemView.findViewById(R.id.tvVenue);
            tvOrganiser = itemView.findViewById(R.id.tvOrganiser);
        }
    }
}