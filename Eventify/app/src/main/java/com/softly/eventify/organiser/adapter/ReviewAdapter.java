package com.softly.eventify.organiser.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.softly.eventify.R;
import com.softly.eventify.model.FirestoreReview;

import java.util.ArrayList;
import java.util.List;

/**
 * RecyclerView adapter for displaying student review rows in the organiser reviews screen.
 */
public class ReviewAdapter extends RecyclerView.Adapter<ReviewAdapter.ViewHolder> {

    public static class ReviewItem {
        public final String studentName;
        public final String rollNumber;
        public final String reviewText;
        public final float rating;

        public ReviewItem(String studentName, String rollNumber, String reviewText, float rating) {
            this.studentName = studentName;
            this.rollNumber  = rollNumber;
            this.reviewText  = reviewText;
            this.rating      = rating;
        }
    }

    private List<ReviewItem> items = new ArrayList<>();

    public void updateData(List<ReviewItem> newItems) {
        items = new ArrayList<>(newItems);
        notifyDataSetChanged();
    }

    public void updateFirestoreReviews(List<FirestoreReview> reviews) {
        items = new ArrayList<>();
        for (FirestoreReview r : reviews) {
            String name = r.getStudentName() != null ? r.getStudentName() : "";
            items.add(new ReviewItem(name, r.getRollNumber(),
                    r.getComment() != null ? r.getComment() : "", r.getRating()));
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.organiser_item_review, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder h, int position) {
        ReviewItem item = items.get(position);
        String initial = item.studentName.isEmpty()
                ? "?" : String.valueOf(item.studentName.charAt(0)).toUpperCase();
        h.tvInitial.setText(initial);
        h.tvStudentName.setText(item.studentName + " - " + item.rollNumber);
        h.tvReviewText.setText(item.reviewText);
        h.tvRatingValue.setText(String.format("%.1f", item.rating));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvInitial, tvStudentName, tvReviewText, tvRatingValue;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvInitial     = itemView.findViewById(R.id.tvInitial);
            tvStudentName = itemView.findViewById(R.id.tvStudentName);
            tvReviewText  = itemView.findViewById(R.id.tvReviewText);
            tvRatingValue = itemView.findViewById(R.id.tvRatingValue);
        }
    }
}
