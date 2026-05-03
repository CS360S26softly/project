package com.softly.eventify.student.adapter;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;
import com.softly.eventify.R;
import com.softly.eventify.service.FirestoreEventRepository;
import com.softly.eventify.student.SessionManager;
import com.softly.eventify.student.model.EventDetailItem;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Compact event cards shown beneath the calendar grid for the selected day,
 * and also for search results. Each card shows a date badge, title, time, venue,
 * a like button, and a "View Details" button.
 */
public class CalendarEventMiniAdapter
        extends RecyclerView.Adapter<CalendarEventMiniAdapter.VH> {

    public interface OnEventClickListener {
        void onEventClick(EventDetailItem item);
    }

    public interface OnReviewClickListener {
        void onReviewClick(String eventId);
    }

    private final Context context;
    private final OnEventClickListener listener;
    private OnReviewClickListener reviewClickListener;
    private List<EventDetailItem> items = new ArrayList<>();

    private static final DateTimeFormatter MONTH_FMT =
            DateTimeFormatter.ofPattern("MMM", Locale.ENGLISH).withLocale(Locale.ENGLISH);

    public CalendarEventMiniAdapter(Context context, OnEventClickListener listener) {
        this.context  = context;
        this.listener = listener;
    }

    public void setOnReviewClickListener(OnReviewClickListener listener) {
        this.reviewClickListener = listener;
    }

    public void setItems(List<EventDetailItem> items) {
        this.items = items != null ? new ArrayList<>(items) : new ArrayList<>();
        notifyDataSetChanged();
    }

    @NonNull @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(context)
                .inflate(R.layout.student_item_calendar_event, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH holder, int position) {
        EventDetailItem item = items.get(position);

        // Date badge — parse from item.date ("March 15, 2026") or item.dateTime
        bindDateBadge(holder, item);

        holder.tvTitle.setText(item.title);
        holder.tvTime.setText(item.time.isEmpty() ? item.date : item.time);
        holder.tvVenue.setText(item.venue);

        // Like button
        updateLikeIcon(holder.ibLike, item);
        holder.ibLike.setOnClickListener(v -> {
            toggleLike(item);
            updateLikeIcon(holder.ibLike, item);
        });

        // View details
        holder.btnViewDetails.setOnClickListener(v -> {
            if (listener != null) listener.onEventClick(item);
        });
        holder.itemView.setOnClickListener(v -> {
            if (listener != null) listener.onEventClick(item);
        });

        // Review button
        boolean canReview = item.eventId != null
                && SessionManager.hasAttended(item.eventId)
                && !SessionManager.hasReviewed(item.eventId);
        holder.rowReview.setVisibility(canReview ? View.VISIBLE : View.GONE);
        if (canReview) {
            holder.btnReview.setOnClickListener(v -> {
                if (reviewClickListener != null) reviewClickListener.onReviewClick(item.eventId);
            });
        }
    }

    @Override public int getItemCount() { return items.size(); }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private void bindDateBadge(VH holder, EventDetailItem item) {
        // Try to parse day + month from item.date ("March 15, 2026")
        if (item.date != null && !item.date.isEmpty()) {
            try {
                DateTimeFormatter parseFmt = DateTimeFormatter.ofPattern("MMMM d, yyyy", Locale.ENGLISH);
                LocalDate d = LocalDate.parse(item.date, parseFmt);
                holder.tvMonth.setText(d.format(MONTH_FMT).toUpperCase(Locale.ENGLISH));
                holder.tvDay.setText(String.valueOf(d.getDayOfMonth()));
                return;
            } catch (Exception ignored) {}
        }
        // Fallback: blank
        holder.tvMonth.setText("–");
        holder.tvDay.setText("–");
    }

    private boolean isLiked(EventDetailItem item) {
        String key = item.eventId != null ? item.eventId : item.title;
        return SessionManager.isLiked(key);
    }

    private void toggleLike(EventDetailItem item) {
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

    private void updateLikeIcon(ImageButton btn, EventDetailItem item) {
        boolean liked = isLiked(item);
        btn.setImageResource(liked ? R.drawable.ic_favorite : R.drawable.ic_favorite_border);
        btn.setColorFilter(ContextCompat.getColor(context,
                liked ? R.color.secondary_color : R.color.primary_text_color));
    }

    static class VH extends RecyclerView.ViewHolder {
        final TextView      tvMonth;
        final TextView      tvDay;
        final TextView      tvTitle;
        final TextView      tvTime;
        final TextView      tvVenue;
        final ImageButton   ibLike;
        final MaterialButton btnViewDetails;
        final LinearLayout  rowReview;
        final View          btnReview;

        VH(@NonNull View itemView) {
            super(itemView);
            tvMonth        = itemView.findViewById(R.id.tvMonth);
            tvDay          = itemView.findViewById(R.id.tvDay);
            tvTitle        = itemView.findViewById(R.id.tvEventTitle);
            tvTime         = itemView.findViewById(R.id.tvEventTime);
            tvVenue        = itemView.findViewById(R.id.tvEventVenue);
            ibLike         = itemView.findViewById(R.id.ibLike);
            btnViewDetails = itemView.findViewById(R.id.btnViewDetails);
            rowReview      = itemView.findViewById(R.id.rowReview);
            btnReview      = itemView.findViewById(R.id.btnReview);
        }
    }
}
