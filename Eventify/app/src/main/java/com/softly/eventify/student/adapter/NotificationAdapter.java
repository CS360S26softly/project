package com.softly.eventify.student.adapter;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.softly.eventify.R;
import com.softly.eventify.student.model.NotificationItem;

import java.util.ArrayList;
import java.util.List;

/**
 * RecyclerView adapter for student notification cards.
 * Maps notification metadata to UI cells and forwards click events to open related event details.
 *
 * Outstanding issue: currently uses full-list refresh (`notifyDataSetChanged`) instead of diffing.
 */
public class NotificationAdapter extends RecyclerView.Adapter<NotificationAdapter.ViewHolder> {

    public interface OnNotificationClickListener {
        /** @param eventId    Firestore event doc ID (may be null). Use eventTitle as fallback. */
        void onNotificationClicked(String eventId, String eventTitle);
    }

    private final Context context;
    private final List<NotificationItem> items = new ArrayList<>();
    private OnNotificationClickListener clickListener;

    public NotificationAdapter(Context context) { this.context = context; }

    public void setOnNotificationClickListener(OnNotificationClickListener listener) {
        this.clickListener = listener;
    }

    public void setItems(List<NotificationItem> newItems) {
        items.clear();
        items.addAll(newItems);
        notifyDataSetChanged();
    }

    // --- NEW METHODS FOR SWIPE TO DELETE ---
    public NotificationItem getItemAt(int position) {
        return items.get(position);
    }

    public void removeItem(int position) {
        items.remove(position);
        notifyItemRemoved(position);
    }
    // ---------------------------------------

    @NonNull @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new ViewHolder(LayoutInflater.from(context)
                .inflate(R.layout.student_item_notification, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder vh, int position) {
        NotificationItem item = items.get(position);
        vh.tvTitle.setText(item.title);
        vh.tvSubtitle.setText(item.subtitle);
        vh.tvDate.setText(item.date);

        // Unread indicator: bold title + subtle background tint
        vh.tvTitle.setTypeface(null, item.isRead
                ? android.graphics.Typeface.NORMAL
                : android.graphics.Typeface.BOLD);
        vh.itemView.setBackgroundColor(ContextCompat.getColor(context,
                item.isRead ? R.color.base_color : R.color.primary_color));

        int iconRes;
        switch (item.iconType) {
            case NotificationItem.ICON_CALENDAR: iconRes = R.drawable.ic_calendar; break;
            case NotificationItem.ICON_EVENT:    iconRes = R.drawable.ic_calendar; break;
            default:                             iconRes = R.drawable.ic_location; break;
        }
        vh.ivIcon.setImageResource(iconRes);
        vh.ivIcon.setColorFilter(ContextCompat.getColor(context,
                item.isRead ? R.color.tertiary_text_color : R.color.secondary_color));

        if (item.eventTitle != null || item.eventId != null) {
            vh.itemView.setOnClickListener(v -> {
                if (clickListener != null) {
                    clickListener.onNotificationClicked(item.eventId, item.eventTitle);
                }
            });
        } else {
            vh.itemView.setOnClickListener(null);
        }
    }

    @Override public int getItemCount() { return items.size(); }

    static class ViewHolder extends RecyclerView.ViewHolder {
        ImageView ivIcon;
        TextView tvTitle, tvSubtitle, tvDate;
        ViewHolder(@NonNull View v) {
            super(v);
            ivIcon     = v.findViewById(R.id.ivIcon);
            tvTitle    = v.findViewById(R.id.tvTitle);
            tvSubtitle = v.findViewById(R.id.tvSubtitle);
            tvDate     = v.findViewById(R.id.tvDate);
        }
    }
}
