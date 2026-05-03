package com.softly.eventify.organiser.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.FrameLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.softly.eventify.R;

import java.util.ArrayList;
import java.util.List;

/**
 * RecyclerView adapter for the attendee list; supports checkbox marking for attendance tracking.
 */
public class AttendeeAdapter extends RecyclerView.Adapter<AttendeeAdapter.ViewHolder> {

    public interface OnAttendanceChangedListener {
        void onAttendanceChanged(String studentUid, boolean attended);
    }

    public static class AttendeeItem {
        public final String  uid;
        public final String  name;
        public final String  rollNumber;
        public boolean attended;

        public AttendeeItem(String uid, String name, String rollNumber, boolean attended) {
            this.uid        = uid;
            this.name       = name;
            this.rollNumber = rollNumber;
            this.attended   = attended;
        }
    }

    private List<AttendeeItem> items = new ArrayList<>();
    private List<AttendeeItem> allItems = new ArrayList<>();
    private OnAttendanceChangedListener attendanceListener;

    public void setOnAttendanceChangedListener(OnAttendanceChangedListener listener) {
        this.attendanceListener = listener;
    }

    public void updateData(List<AttendeeItem> newItems) {
        allItems = new ArrayList<>(newItems);
        items = new ArrayList<>(newItems);
        notifyDataSetChanged();
    }

    public void filter(String query) {
        if (query == null || query.trim().isEmpty()) {
            items = new ArrayList<>(allItems);
        } else {
            String lower = query.toLowerCase().trim();
            List<AttendeeItem> filtered = new ArrayList<>();
            for (AttendeeItem a : allItems) {
                if (a.name.toLowerCase().contains(lower)
                        || a.rollNumber.toLowerCase().contains(lower)) {
                    filtered.add(a);
                }
            }
            items = filtered;
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.organiser_item_attendee, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder h, int position) {
        AttendeeItem item = items.get(position);
        String initial = item.name.isEmpty() ? "?" : String.valueOf(item.name.charAt(0)).toUpperCase();
        h.tvInitial.setText(initial);
        h.tvStudentName.setText(item.name + " - " + item.rollNumber);
        h.cbAttended.setOnCheckedChangeListener(null);
        h.cbAttended.setChecked(item.attended);
        h.cbAttended.setOnCheckedChangeListener((btn, checked) -> {
            item.attended = checked;
            if (attendanceListener != null && item.uid != null) {
                attendanceListener.onAttendanceChanged(item.uid, checked);
            }
        });
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvInitial, tvStudentName;
        CheckBox cbAttended;
        FrameLayout avatarContainer;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvInitial       = itemView.findViewById(R.id.tvInitial);
            tvStudentName   = itemView.findViewById(R.id.tvStudentName);
            cbAttended      = itemView.findViewById(R.id.cbAttended);
            avatarContainer = itemView.findViewById(R.id.avatarContainer);
        }
    }
}
