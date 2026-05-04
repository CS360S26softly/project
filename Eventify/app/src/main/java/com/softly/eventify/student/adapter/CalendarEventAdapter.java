package com.softly.eventify.student.adapter;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;
import com.softly.eventify.R;
import com.softly.eventify.student.model.EventDetailItem;

import java.util.ArrayList;
import java.util.List;

/**
 * RecyclerView adapter for calendar event lists (upcoming vs finished variants).
 * Delegates actions to the host screen through {@link OnActionListener}.
 *
 * Outstanding issue: adapter currently assumes a homogeneous mode (finished/upcoming) per instance.
 */
public class CalendarEventAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

    private static final int TYPE_UPCOMING = 0;
    private static final int TYPE_FINISHED = 1;

    public interface OnActionListener {
        void onViewDetails(EventDetailItem item);
        void onReview(EventDetailItem item);
    }

    private final Context          context;
    private final boolean          isFinished;
    private final List<EventDetailItem> items = new ArrayList<>();
    private OnActionListener listener;

    public CalendarEventAdapter(Context context, boolean isFinished) {
        this.context    = context;
        this.isFinished = isFinished;
    }

    public void setOnActionListener(OnActionListener l) { this.listener = l; }

    public void setItems(List<EventDetailItem> newItems) {
        items.clear();
        items.addAll(newItems);
        notifyDataSetChanged();
    }

    @Override public int getItemViewType(int position) {
        return isFinished ? TYPE_FINISHED : TYPE_UPCOMING;
    }

    @NonNull @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        LayoutInflater inf = LayoutInflater.from(context);
        if (viewType == TYPE_FINISHED) {
            return new FinishedVH(inf.inflate(R.layout.student_item_calendar_finished, parent, false));
        }
        return new UpcomingVH(inf.inflate(R.layout.student_item_calendar_upcoming, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        EventDetailItem item = items.get(position);
        String[] dateParts = item.dateTime.split(" - ");
        // Parse "Mar" and "15" from date string
        String[] monthDay = splitMonthDay(item.date);

        if (holder instanceof UpcomingVH) {
            UpcomingVH vh = (UpcomingVH) holder;
            vh.tvMonth.setText(monthDay[0]);
            vh.tvDay.setText(monthDay[1]);
            vh.tvName.setText(item.title);
            vh.tvTime.setText(item.time);
            vh.tvVenue.setText(item.venue);
            vh.btnDetails.setOnClickListener(v -> { if (listener != null) listener.onViewDetails(item); });
        } else {
            FinishedVH vh = (FinishedVH) holder;
            vh.tvMonth.setText(monthDay[0]);
            vh.tvDay.setText(monthDay[1]);
            vh.tvName.setText(item.title);
            vh.tvTime.setText(item.time);
            vh.tvVenue.setText(item.venue);
            vh.btnReview.setOnClickListener(v -> { if (listener != null) listener.onReview(item); });
        }
    }

    @Override public int getItemCount() { return items.size(); }

    /** Returns ["DEC", "26"] from "December 26, 2025". */
    private String[] splitMonthDay(String fullDate) {
        try {
            String[] parts = fullDate.split(" ");
            String month = parts[0].substring(0, 3).toUpperCase();
            String day   = parts[1].replace(",", "");
            return new String[]{month, day};
        } catch (Exception e) {
            return new String[]{"", ""};
        }
    }

    static class UpcomingVH extends RecyclerView.ViewHolder {
        TextView tvMonth, tvDay, tvName, tvTime, tvVenue;
        MaterialButton btnDetails;
        UpcomingVH(@NonNull View v) {
            super(v);
            tvMonth   = v.findViewById(R.id.tvMonth);
            tvDay     = v.findViewById(R.id.tvDay);
            tvName    = v.findViewById(R.id.tvEventName);
            tvTime    = v.findViewById(R.id.tvTime);
            tvVenue   = v.findViewById(R.id.tvVenue);
            btnDetails = v.findViewById(R.id.btnViewDetails);
        }
    }

    static class FinishedVH extends RecyclerView.ViewHolder {
        TextView tvMonth, tvDay, tvName, tvTime, tvVenue;
        MaterialButton btnReview;
        FinishedVH(@NonNull View v) {
            super(v);
            tvMonth   = v.findViewById(R.id.tvMonth);
            tvDay     = v.findViewById(R.id.tvDay);
            tvName    = v.findViewById(R.id.tvEventName);
            tvTime    = v.findViewById(R.id.tvTime);
            tvVenue   = v.findViewById(R.id.tvVenue);
            btnReview = v.findViewById(R.id.btnReview);
        }
    }
}
