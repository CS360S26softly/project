package com.softly.eventify.admin.adapter;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;
import com.softly.eventify.R;
import com.softly.eventify.student.model.EventDetailItem;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Adapter used by admin daily views to render compact event rows with quick open actions.
 * Displays date badges and primary metadata from {@link EventDetailItem}.
 *
 * Outstanding issue: updates currently replace the full data list without diff animations.
 */
public class AdminCalendarEventAdapter
        extends RecyclerView.Adapter<AdminCalendarEventAdapter.VH> {

    public interface OnEventClickListener {
        void onEventClick(EventDetailItem item);
    }

    private final Context context;
    private final OnEventClickListener listener;
    private List<EventDetailItem> items = new ArrayList<>();

    private static final DateTimeFormatter MONTH_FMT =
            DateTimeFormatter.ofPattern("MMM", Locale.ENGLISH).withLocale(Locale.ENGLISH);

    public AdminCalendarEventAdapter(Context context, OnEventClickListener listener) {
        this.context  = context;
        this.listener = listener;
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

        bindDateBadge(holder, item);
        holder.tvTitle.setText(item.title);
        holder.tvTime.setText(item.time.isEmpty() ? item.date : item.time);
        holder.tvVenue.setText(item.venue);

        holder.ibLike.setVisibility(View.GONE);
        holder.rowReview.setVisibility(View.GONE);

        holder.btnViewDetails.setOnClickListener(v -> {
            if (listener != null) listener.onEventClick(item);
        });
        holder.itemView.setOnClickListener(v -> {
            if (listener != null) listener.onEventClick(item);
        });
    }

    @Override public int getItemCount() { return items.size(); }

    private void bindDateBadge(VH holder, EventDetailItem item) {
        if (item.date != null && !item.date.isEmpty()) {
            try {
                DateTimeFormatter parseFmt = DateTimeFormatter.ofPattern("MMMM d, yyyy", Locale.ENGLISH);
                LocalDate d = LocalDate.parse(item.date, parseFmt);
                holder.tvMonth.setText(d.format(MONTH_FMT).toUpperCase(Locale.ENGLISH));
                holder.tvDay.setText(String.valueOf(d.getDayOfMonth()));
                return;
            } catch (Exception ignored) {}
        }
        holder.tvMonth.setText("–");
        holder.tvDay.setText("–");
    }

    static class VH extends RecyclerView.ViewHolder {
        final TextView       tvMonth;
        final TextView       tvDay;
        final TextView       tvTitle;
        final TextView       tvTime;
        final TextView       tvVenue;
        final ImageButton    ibLike;
        final MaterialButton btnViewDetails;
        final LinearLayout   rowReview;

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
        }
    }
}
