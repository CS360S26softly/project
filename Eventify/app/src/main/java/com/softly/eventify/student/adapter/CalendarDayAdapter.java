package com.softly.eventify.student.adapter;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.softly.eventify.R;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;

/**
 * Drives the 7-column month grid.
 * Each cell is either an empty leading cell (null date) or a real calendar day.
 * Days that have RSVPed events show a colored dot beneath the number.
 */
public class CalendarDayAdapter extends RecyclerView.Adapter<CalendarDayAdapter.DayVH> {

    public interface OnDayClickListener {
        void onDayClick(LocalDate date);
    }

    private final Context context;
    private final OnDayClickListener listener;

    private List<LocalDate> cells = new ArrayList<>();   // null = empty leading cell
    private Set<LocalDate>  eventDates = Collections.emptySet();
    private LocalDate       selectedDate;

    public CalendarDayAdapter(Context context, OnDayClickListener listener) {
        this.context  = context;
        this.listener = listener;
    }

    public void setData(List<LocalDate> cells, Set<LocalDate> eventDates,
                        @Nullable LocalDate selectedDate) {
        this.cells        = cells;
        this.eventDates   = eventDates;
        this.selectedDate = selectedDate;
        notifyDataSetChanged();
    }

    public void setSelectedDate(@Nullable LocalDate date) {
        this.selectedDate = date;
        notifyDataSetChanged();
    }

    @NonNull @Override
    public DayVH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(context)
                .inflate(R.layout.student_item_calendar_day, parent, false);
        return new DayVH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull DayVH holder, int position) {
        LocalDate date = cells.get(position);

        if (date == null) {
            // Empty leading cell
            holder.tvDay.setText("");
            holder.dot.setVisibility(View.INVISIBLE);
            holder.itemView.setBackgroundColor(0); // transparent
            holder.itemView.setClickable(false);
            return;
        }

        holder.tvDay.setText(String.valueOf(date.getDayOfMonth()));
        holder.itemView.setClickable(true);
        holder.itemView.setOnClickListener(v -> { if (listener != null) listener.onDayClick(date); });

        // Dot indicator for event
        boolean hasEvent = eventDates.contains(date);
        holder.dot.setVisibility(hasEvent ? View.VISIBLE : View.INVISIBLE);

        // Selected day highlight
        boolean isSelected = date.equals(selectedDate);
        boolean isToday    = date.equals(LocalDate.now());

        if (isSelected) {
            holder.tvDay.setBackgroundResource(R.drawable.bg_calendar_day_selected);
            holder.tvDay.setTextColor(ContextCompat.getColor(context, R.color.dark_text));
        } else if (isToday) {
            holder.tvDay.setBackgroundResource(R.drawable.bg_calendar_day_today);
            holder.tvDay.setTextColor(ContextCompat.getColor(context, R.color.secondary_color));
        } else {
            holder.tvDay.setBackground(null);
            holder.tvDay.setTextColor(ContextCompat.getColor(context, R.color.primary_text_color));
        }
    }

    @Override public int getItemCount() { return cells.size(); }

    static class DayVH extends RecyclerView.ViewHolder {
        final TextView tvDay;
        final View     dot;

        DayVH(@NonNull View itemView) {
            super(itemView);
            tvDay = itemView.findViewById(R.id.tvDayNumber);
            dot   = itemView.findViewById(R.id.viewDot);
        }
    }
}
