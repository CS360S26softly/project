package com.softly.eventify.admin.adapter;

import android.content.Context;
import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.softly.eventify.R;
import com.softly.eventify.admin.AdminNotificationPrefs;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Adapter for displaying admin notifications.
 */
public class AdminNotificationAdapter extends RecyclerView.Adapter<AdminNotificationAdapter.ViewHolder> {

    public interface OnNotificationClickListener {
        void onNotificationClick(Map<String, Object> notification);
    }

    private final Context context;
    private final OnNotificationClickListener listener;
    private List<Map<String, Object>> items = new ArrayList<>();
    private final SimpleDateFormat dateFormat = new SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault());

    public AdminNotificationAdapter(Context context, OnNotificationClickListener listener) {
        this.context = context;
        this.listener = listener;
    }

    public void setItems(List<Map<String, Object>> items) {
        this.items = new ArrayList<>(items);
        notifyDataSetChanged();
    }

    public Map<String, Object> getItemAt(int position) {
        if (position < 0 || position >= items.size()) return null;
        return items.get(position);
    }

    public void removeItem(int position) {
        if (position < 0 || position >= items.size()) return;
        items.remove(position);
        notifyItemRemoved(position);
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.admin_item_notification, parent, false);
        return new ViewHolder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Map<String, Object> notif = items.get(position);

        String id = (String) notif.get("id");
        String type = (String) notif.get("type");
        String title = (String) notif.get("title");
        String message = (String) notif.get("message");
        Long sentAtVal = (Long) notif.get("sentAt");
        long sentAt = sentAtVal != null ? sentAtVal : 0L;

        holder.tvTypeTag.setText(type != null ? type.replace("_", " ") : "NOTIFICATION");
        holder.tvTitle.setText(title != null ? title : "Notification");
        holder.tvMessage.setText(message != null ? message : "");
        holder.tvTime.setText(sentAt > 0 ? dateFormat.format(new Date(sentAt)) : "");

        boolean isUnread = AdminNotificationPrefs.isUnread(context, id);
        if (isUnread) {
            holder.itemView.setAlpha(1.0f);
            ((com.google.android.material.card.MaterialCardView) holder.itemView)
                    .setCardBackgroundColor(ContextCompat.getColor(context, R.color.primary_color));
        } else {
            holder.itemView.setAlpha(0.6f);
            ((com.google.android.material.card.MaterialCardView) holder.itemView)
                    .setCardBackgroundColor(Color.parseColor("#151525")); // Slightly darker base
        }

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) listener.onNotificationClick(notif);
        });
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvTypeTag, tvTime, tvTitle, tvMessage;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvTypeTag = itemView.findViewById(R.id.tvTypeTag);
            tvTime = itemView.findViewById(R.id.tvTime);
            tvTitle = itemView.findViewById(R.id.tvTitle);
            tvMessage = itemView.findViewById(R.id.tvMessage);
        }
    }
}
