package com.softly.eventify.student.adapter;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.softly.eventify.R;
import com.softly.eventify.student.model.StallItem;

import java.util.ArrayList;
import java.util.List;

/**
 * RecyclerView adapter for stall cards on the Happening Today screen; opens StallDetailDialog on tap.
 */
public class StallAdapter extends RecyclerView.Adapter<StallAdapter.ViewHolder> {

    public interface OnStallClickListener {
        void onStallClicked(StallItem stall);
    }

    private final Context context;
    private final List<StallItem> items = new ArrayList<>();
    private OnStallClickListener clickListener;

    public StallAdapter(Context context) { this.context = context; }

    public void setOnStallClickListener(OnStallClickListener listener) {
        this.clickListener = listener;
    }

    public void setItems(List<StallItem> newItems) {
        items.clear();
        items.addAll(newItems);
        notifyDataSetChanged();
    }

    @NonNull @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new ViewHolder(LayoutInflater.from(context)
                .inflate(R.layout.student_item_stall_card, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder vh, int position) {
        StallItem item = items.get(position);
        vh.tvName.setText(item.stallName);
        vh.tvOrg.setText(item.organizationName);
        vh.tvDesc.setText(item.description);
        vh.tvLocation.setText(item.location);
        vh.tvHours.setText(item.hours);

        vh.itemView.setOnClickListener(v -> {
            if (clickListener != null) clickListener.onStallClicked(item);
        });
    }

    @Override public int getItemCount() { return items.size(); }

    static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvName, tvOrg, tvDesc, tvLocation, tvHours;
        ViewHolder(@NonNull View v) {
            super(v);
            tvName     = v.findViewById(R.id.tvStallName);
            tvOrg      = v.findViewById(R.id.tvOrgBadge);
            tvDesc     = v.findViewById(R.id.tvDescription);
            tvLocation = v.findViewById(R.id.tvLocation);
            tvHours    = v.findViewById(R.id.tvHours);
        }
    }
}
