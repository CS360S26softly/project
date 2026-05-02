package com.softly.eventify.organiser.adapter;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.softly.eventify.R;
import com.softly.eventify.model.RequestItem;

import java.util.ArrayList;
import java.util.List;

/**
 * RecyclerView adapter for displaying RequestItem rows in the organiser dashboard event list.
 */
public class RequestItemAdapter extends RecyclerView.Adapter<RequestItemAdapter.ViewHolder> {

    public interface OnItemClickListener {
        void onItemClick(RequestItem item);
    }

    private List<RequestItem> items = new ArrayList<>();
    private OnItemClickListener listener;

    public void setOnItemClickListener(OnItemClickListener listener) {
        this.listener = listener;
    }

    public void updateData(List<RequestItem> newItems) {
        items = new ArrayList<>(newItems);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.organiser_item_request_card, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder h, int position) {
        RequestItem item = items.get(position);
        h.itemView.setOnClickListener(v -> {
            if (listener != null) listener.onItemClick(item);
        });
        Context ctx = h.itemView.getContext();

        // Event image banner
        String imageUrl = item.getImageUrl();
        if (imageUrl != null && !imageUrl.isEmpty()) {
            h.ivEventThumbnail.setVisibility(View.VISIBLE);
            Glide.with(ctx)
                    .load(imageUrl)
                    .centerCrop()
                    .placeholder(R.drawable.bg_event_placeholder)
                    .into(h.ivEventThumbnail);
        } else {
            h.ivEventThumbnail.setVisibility(View.GONE);
            Glide.with(ctx).clear(h.ivEventThumbnail);
        }

        // Type badge - show category for events, hide for others as they are in dedicated pages
        if (item.getType() == RequestItem.Type.EVENT) {
            String category = item.getCategory();
            h.tvTypeBadge.setText(category != null && !category.isEmpty() ? category : "Event");
            h.tvTypeBadge.setVisibility(View.VISIBLE);
        } else {
            h.tvTypeBadge.setVisibility(View.GONE);
        }

        // Status badge – colored rounded background
        h.tvStatusBadge.setText(statusLabelFor(item.getStatus()));
        GradientDrawable statusBg = new GradientDrawable();
        statusBg.setShape(GradientDrawable.RECTANGLE);
        statusBg.setCornerRadius(dpToPx(ctx, 6));
        statusBg.setColor(statusColorFor(ctx, item.getStatus()));
        h.tvStatusBadge.setBackground(statusBg);

        // Right icon by type
        h.ivTypeIcon.setImageResource(iconResFor(item.getType()));

        // Text fields
        h.tvTitle.setText(item.getTitle());
        h.tvDate.setText(item.getDate());
        h.tvVenue.setText(item.getVenue());

        // Alt. Venue tag — only for VENUE type with an alternate venue
        if (item.getType() == RequestItem.Type.VENUE
                && item.getAlternateVenue() != null && !item.getAlternateVenue().isEmpty()) {
            h.tvAltVenueTag.setVisibility(View.VISIBLE);
        } else {
            h.tvAltVenueTag.setVisibility(View.GONE);
        }

        h.strikeDate.setVisibility(View.GONE);
        h.tvDate.setTextColor(ctx.getColor(R.color.secondary_text_color));
        h.ivDate.setColorFilter(ctx.getColor(R.color.tertiary_text_color));

        // Row icons + content vary by type
        if (item.getType() == RequestItem.Type.EVENT) {
            // date = event date, venue = venue, rsvp = signups
            h.ivDate.setImageResource(R.drawable.ic_calendar);
            h.ivDate.setColorFilter(ctx.getColor(R.color.tertiary_text_color));
            h.ivVenue.setImageResource(R.drawable.ic_location);
            h.ivVenue.setColorFilter(ctx.getColor(R.color.tertiary_text_color));
            h.tvVenue.setTextColor(ctx.getColor(R.color.secondary_text_color));
            h.ivVenue.setVisibility(View.VISIBLE);
            h.tvVenue.setVisibility(View.VISIBLE);
            h.ivRsvp.setImageResource(R.drawable.ic_people);
            h.ivRsvp.setColorFilter(ctx.getColor(R.color.tertiary_text_color));
            h.ivRsvp.setVisibility(View.VISIBLE);
            h.tvRsvp.setVisibility(View.VISIBLE);
            h.tvRsvp.setText(ctx.getString(R.string.label_rsvps, item.getSignups(), item.getCapacity()));
            h.tvRsvp.setTextColor(ctx.getColor(R.color.secondary_text_color));
        } else if (item.getType() == RequestItem.Type.PR) {
            // date = amount (currency icon), venue = linked event (calendar icon)
            h.ivDate.setImageResource(R.drawable.ic_currency);
            h.ivDate.setColorFilter(ctx.getColor(R.color.tertiary_text_color));
            h.ivVenue.setImageResource(R.drawable.ic_calendar);
            h.ivVenue.setColorFilter(ctx.getColor(R.color.tertiary_text_color));
            h.tvVenue.setTextColor(ctx.getColor(R.color.secondary_text_color));
            h.ivVenue.setVisibility(View.VISIBLE);
            h.tvVenue.setVisibility(View.VISIBLE);
            if (item.getPrNumber() != null && !item.getPrNumber().isEmpty()) {
                h.ivRsvp.setImageResource(R.drawable.ic_check_circle);
                h.ivRsvp.setColorFilter(ctx.getColor(R.color.success_green));
                h.ivRsvp.setVisibility(View.VISIBLE);
                h.tvRsvp.setVisibility(View.VISIBLE);
                h.tvRsvp.setText("PR# " + item.getPrNumber());
                h.tvRsvp.setTextColor(ctx.getColor(R.color.success_green));
            } else {
                h.ivRsvp.setVisibility(View.GONE);
                h.tvRsvp.setVisibility(View.GONE);
            }
        } else if (item.getType() == RequestItem.Type.VENUE) {
            // date = booking schedule, venue = approved/requested venue, rsvp = capacity
            h.ivDate.setImageResource(R.drawable.ic_clock);
            h.ivDate.setColorFilter(ctx.getColor(R.color.tertiary_text_color));
            h.ivVenue.setImageResource(R.drawable.ic_location);
            h.ivVenue.setVisibility(View.VISIBLE);
            h.tvVenue.setVisibility(View.VISIBLE);
            h.tvVenue.setText(item.getVenue());
            if (item.getAlternateVenue() != null && !item.getAlternateVenue().isEmpty()) {
                h.ivVenue.setColorFilter(ctx.getColor(R.color.alert_amber));
                h.tvVenue.setTextColor(ctx.getColor(R.color.alert_amber));
            } else {
                h.ivVenue.setColorFilter(ctx.getColor(R.color.tertiary_text_color));
                h.tvVenue.setTextColor(ctx.getColor(R.color.secondary_text_color));
            }
            h.ivRsvp.setImageResource(R.drawable.ic_people);
            h.ivRsvp.setColorFilter(ctx.getColor(R.color.tertiary_text_color));
            h.ivRsvp.setVisibility(View.VISIBLE);
            h.tvRsvp.setVisibility(View.VISIBLE);
            h.tvRsvp.setText("Capacity: " + item.getSignups());
            h.tvRsvp.setTextColor(ctx.getColor(R.color.secondary_text_color));
        } else {
            h.ivDate.setImageResource(R.drawable.ic_calendar);
            h.ivDate.setColorFilter(ctx.getColor(R.color.tertiary_text_color));
            h.ivVenue.setImageResource(R.drawable.ic_location);
            h.ivVenue.setColorFilter(ctx.getColor(R.color.tertiary_text_color));
            h.ivVenue.setVisibility(View.VISIBLE);
            h.tvVenue.setVisibility(View.VISIBLE);
            h.ivRsvp.setVisibility(View.GONE);
            h.tvRsvp.setVisibility(View.GONE);
        }
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    private String typeLabelFor(RequestItem.Type type) {
        switch (type) {
            case STALL:  return "Stall";
            case PR:     return "PR Request";
            case VENUE:  return "Venue";
            default:     return "Event";
        }
    }

    private String statusLabelFor(RequestItem.Status status) {
        switch (status) {
            case APPROVED:   return "Approved";
            case PENDING:    return "Pending";
            case REJECTED:   return "Rejected";
            case COMPLETED:  return "Completed";
            case CANCELLED:  return "Cancelled";
            default:         return "";
        }
    }

    private int statusColorFor(Context ctx, RequestItem.Status status) {
        switch (status) {
            case APPROVED:
            case COMPLETED: return ctx.getColor(R.color.success_green);
            case PENDING:   return ctx.getColor(R.color.alert_amber);
            case REJECTED:
            case CANCELLED: return ctx.getColor(R.color.danger_red);
            default:        return ctx.getColor(R.color.primary_color);
        }
    }

    private int iconResFor(RequestItem.Type type) {
        switch (type) {
            case STALL:  return R.drawable.ic_store;
            case PR:     return R.drawable.ic_campaign;
            case VENUE:  return R.drawable.ic_location;
            default:     return R.drawable.ic_calendar;
        }
    }

    private float dpToPx(Context ctx, int dp) {
        return dp * ctx.getResources().getDisplayMetrics().density;
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        ImageView ivEventThumbnail, ivTypeIcon, ivDate, ivVenue, ivRsvp;
        TextView tvTypeBadge, tvStatusBadge, tvAltVenueTag, tvTitle, tvDate, tvVenue, tvRsvp;
        android.view.View strikeDate;
        FrameLayout iconContainer;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            ivEventThumbnail = itemView.findViewById(R.id.ivEventThumbnail);
            tvTypeBadge   = itemView.findViewById(R.id.tvTypeBadge);
            tvStatusBadge = itemView.findViewById(R.id.tvStatusBadge);
            tvAltVenueTag = itemView.findViewById(R.id.tvAltVenueTag);
            tvTitle       = itemView.findViewById(R.id.tvTitle);
            tvDate        = itemView.findViewById(R.id.tvDate);
            tvVenue       = itemView.findViewById(R.id.tvVenue);
            tvRsvp        = itemView.findViewById(R.id.tvRsvp);
            ivTypeIcon    = itemView.findViewById(R.id.ivTypeIcon);
            iconContainer = itemView.findViewById(R.id.iconContainer);
            ivDate        = itemView.findViewById(R.id.ivDate);
            ivVenue       = itemView.findViewById(R.id.ivVenue);
            ivRsvp        = itemView.findViewById(R.id.ivRsvp);
            strikeDate    = itemView.findViewById(R.id.strikeDate);
        }
    }
}
