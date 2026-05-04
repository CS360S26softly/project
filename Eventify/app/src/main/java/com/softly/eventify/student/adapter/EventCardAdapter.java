package com.softly.eventify.student.adapter;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.softly.eventify.R;
import com.softly.eventify.service.FirestoreEventRepository;
import com.softly.eventify.student.SessionManager;
import com.softly.eventify.student.model.EventCardItem;

import java.util.ArrayList;
import java.util.List;

/**
 * RecyclerView adapter for explore/liked event cards in the student flow.
 * Handles like toggles and click routing to event details.
 *
 * Outstanding issue: UI updates are optimistic and rely on callback failure to roll back state.
 */
public class EventCardAdapter extends RecyclerView.Adapter<EventCardAdapter.ViewHolder> {

    public interface OnEventClickListener {
        /**
         * @param eventId    Firestore document ID, or null if item came from mock data.
         * @param eventTitle Human-readable event title.
         */
        void onEventClicked(String eventId, String eventTitle);
    }

    public interface OnReviewClickListener {
        void onReviewClicked(String eventId);
    }

    private final Context context;
    private final List<EventCardItem> items = new ArrayList<>();
    private OnEventClickListener clickListener;
    private OnReviewClickListener reviewClickListener;

    public EventCardAdapter(Context context) {
        this.context = context;
    }

    public void setOnEventClickListener(OnEventClickListener listener) {
        this.clickListener = listener;
    }

    public void setOnReviewClickListener(OnReviewClickListener listener) {
        this.reviewClickListener = listener;
    }

    public void setItems(List<EventCardItem> newItems) {
        items.clear();
        items.addAll(newItems);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context)
                .inflate(R.layout.student_item_event_card, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        EventCardItem item = items.get(position);

        holder.itemView.setOnClickListener(v -> {
            if (clickListener != null) clickListener.onEventClicked(item.eventId, item.title);
        });

        // Event image
        if (item.imageUrl != null && !item.imageUrl.isEmpty()) {
            Glide.with(context)
                    .load(item.imageUrl)
                    .centerCrop()
                    .placeholder(R.drawable.bg_event_placeholder)
                    .into(holder.ivEventImage);
        } else {
            Glide.with(context).clear(holder.ivEventImage);
            holder.ivEventImage.setImageDrawable(null);
        }

        // Like button
        updateLikeIcon(holder.ibLike, item);
        holder.ibLike.setOnClickListener(v -> {
            toggleLike(item);
            updateLikeIcon(holder.ibLike, item);
        });

        // Category badge
        holder.tvCategory.setText(item.categoryLabel);
        setBadgeBackground(holder.tvCategory,
                ContextCompat.getColor(context, R.color.secondary_color));
        holder.tvCategory.setTextColor(
                ContextCompat.getColor(context, R.color.dark_text));

        // Status badge
        if (item.statusLabel != null) {
            holder.tvStatus.setVisibility(View.VISIBLE);
            holder.tvStatus.setText(item.statusLabel);
            int statusColor = item.statusLabel.equals("Completed")
                    ? ContextCompat.getColor(context, R.color.success_green)
                    : ContextCompat.getColor(context, R.color.alert_amber);
            setBadgeBackground(holder.tvStatus, statusColor);
            holder.tvStatus.setTextColor(
                    ContextCompat.getColor(context, R.color.dark_text));
        } else {
            holder.tvStatus.setVisibility(View.GONE);
        }

        holder.tvCapacity.setText(String.valueOf(item.signupCount));
        holder.tvTitle.setText(item.title);
        holder.tvOrganizer.setText(item.organizer);
        holder.tvDateTime.setText(item.dateTime);
        holder.tvVenue.setText(item.venue);

        // Review button: show when attended + not yet reviewed (covers both ongoing and completed events)
        boolean canReview = item.eventId != null
                && SessionManager.hasAttended(item.eventId)
                && !SessionManager.hasReviewed(item.eventId);

        holder.rowReview.setVisibility(canReview ? View.VISIBLE : View.GONE);
        if (canReview) {
            holder.btnReview.setOnClickListener(v -> {
                if (reviewClickListener != null) reviewClickListener.onReviewClicked(item.eventId);
            });
        }
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    private boolean isLiked(EventCardItem item) {
        return SessionManager.isLiked(item.eventId != null ? item.eventId : item.title);
    }

    private void toggleLike(EventCardItem item) {
        if (item.eventId != null && SessionManager.isInitialized()) {
            String uid = SessionManager.getUid();
            if (SessionManager.isLiked(item.eventId)) {
                SessionManager.removeLike(item.eventId);
                FirestoreEventRepository.getInstance().unlikeEvent(uid, item.eventId, null);
            } else {
                SessionManager.addLike(item.eventId);
                FirestoreEventRepository.getInstance().likeEvent(uid, item.eventId, null);
            }
        } else {
            SessionManager.toggleLike(item.title);
        }
    }

    private void updateLikeIcon(ImageButton btn, EventCardItem item) {
        boolean liked = isLiked(item);
        btn.setImageResource(liked ? R.drawable.ic_favorite : R.drawable.ic_favorite_border);
        btn.setColorFilter(ContextCompat.getColor(context,
                liked ? R.color.secondary_color : R.color.primary_text_color));
    }

    private void setBadgeBackground(TextView tv, int color) {
        GradientDrawable bg = new GradientDrawable();
        bg.setShape(GradientDrawable.RECTANGLE);
        bg.setCornerRadius(dp(20));
        bg.setColor(color);
        tv.setBackground(bg);
    }

    private float dp(int value) {
        return value * context.getResources().getDisplayMetrics().density;
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final ImageView   ivEventImage;
        final ImageButton ibLike;
        final TextView    tvCategory;
        final TextView    tvStatus;
        final TextView    tvCapacity;
        final TextView    tvTitle;
        final TextView    tvOrganizer;
        final TextView    tvDateTime;
        final TextView    tvVenue;
        final LinearLayout rowReview;
        final View        btnReview;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            ivEventImage = itemView.findViewById(R.id.ivEventImage);
            ibLike       = itemView.findViewById(R.id.ibLike);
            tvCategory   = itemView.findViewById(R.id.tvCategoryBadge);
            tvStatus     = itemView.findViewById(R.id.tvStatusBadge);
            tvCapacity   = itemView.findViewById(R.id.tvCapacity);
            tvTitle      = itemView.findViewById(R.id.tvTitle);
            tvOrganizer  = itemView.findViewById(R.id.tvOrganizer);
            tvDateTime   = itemView.findViewById(R.id.tvDateTime);
            tvVenue      = itemView.findViewById(R.id.tvVenue);
            rowReview    = itemView.findViewById(R.id.rowReview);
            btnReview    = itemView.findViewById(R.id.btnReview);
        }
    }
}
