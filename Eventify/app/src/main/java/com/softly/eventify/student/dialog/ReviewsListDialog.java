package com.softly.eventify.student.dialog;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.softly.eventify.R;
import com.softly.eventify.model.FirestoreReview;
import com.softly.eventify.service.FirestoreEventRepository;
import com.softly.eventify.student.SessionManager;

import java.util.ArrayList;
import java.util.List;

/** Bottom-sheet dialog displaying the list of reviews for a specific event. */
public class ReviewsListDialog extends BottomSheetDialogFragment {

    private static final String ARG_EVENT_ID   = "event_id";
    private static final String ARG_TITLE      = "title";
    private static final String ARG_RATING     = "rating";
    private static final String ARG_CURRENT_UID = "current_uid";

    public interface OnReviewDeletedListener {
        void onReviewDeleted(String eventId);
    }

    private OnReviewDeletedListener deleteListener;

    public void setOnReviewDeletedListener(OnReviewDeletedListener l) {
        this.deleteListener = l;
    }

    public static ReviewsListDialog newInstance(String eventId, String eventTitle,
                                                float rating, String currentUid) {
        ReviewsListDialog d = new ReviewsListDialog();
        Bundle args = new Bundle();
        args.putString(ARG_EVENT_ID,    eventId);
        args.putString(ARG_TITLE,       eventTitle);
        args.putFloat(ARG_RATING,       rating);
        args.putString(ARG_CURRENT_UID, currentUid);
        d.setArguments(args);
        return d;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.student_dialog_reviews_list, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        Bundle args      = getArguments();
        String eventId   = args != null ? args.getString(ARG_EVENT_ID)    : null;
        float  rating    = args != null ? args.getFloat(ARG_RATING, 0f)   : 0f;
        String currentUid = args != null ? args.getString(ARG_CURRENT_UID) : null;

        ((TextView) view.findViewById(R.id.tvOverallRating))
                .setText(rating > 0 ? String.format("%.1f", rating) : "—");
        updateStars(view, rating);

        view.findViewById(R.id.btnClose).setOnClickListener(v -> dismiss());

        RecyclerView rv      = view.findViewById(R.id.rvReviews);
        ProgressBar  pb      = view.findViewById(R.id.pbReviews);
        TextView     tvEmpty = view.findViewById(R.id.tvNoReviews);

        rv.setLayoutManager(new LinearLayoutManager(requireContext()));
        ReviewsAdapter adapter = new ReviewsAdapter(new ArrayList<>(), currentUid,
                (reviewId, studentId) -> {
                    if (eventId == null) return;
                    FirestoreEventRepository.getInstance().deleteReview(
                            eventId, reviewId, studentId,
                            new FirestoreEventRepository.OnOperationCallback() {
                                @Override public void onSuccess() {
                                    if (getContext() == null) return;
                                    SessionManager.removeReviewed(eventId);
                                    if (deleteListener != null) deleteListener.onReviewDeleted(eventId);
                                    // Reload reviews
                                    loadReviews(eventId, currentUid, rv, pb, tvEmpty, view);
                                }
                                @Override public void onFailure(String message) {
                                    if (getContext() == null) return;
                                    Toast.makeText(requireContext(),
                                            "Could not delete review.", Toast.LENGTH_SHORT).show();
                                }
                            });
                });
        rv.setAdapter(adapter);

        if (eventId == null) {
            pb.setVisibility(View.GONE);
            tvEmpty.setVisibility(View.VISIBLE);
            return;
        }

        loadReviews(eventId, currentUid, rv, pb, tvEmpty, view);
    }

    private void loadReviews(String eventId, String currentUid,
                             RecyclerView rv, ProgressBar pb, TextView tvEmpty, View root) {
        pb.setVisibility(View.VISIBLE);
        rv.setVisibility(View.GONE);
        tvEmpty.setVisibility(View.GONE);

        FirestoreEventRepository.getInstance().getReviewsForEvent(eventId,
                new FirestoreEventRepository.OnReviewsLoadedCallback() {
                    @Override
                    public void onSuccess(List<FirestoreReview> reviews) {
                        if (getContext() == null) return;
                        pb.setVisibility(View.GONE);
                        if (reviews.isEmpty()) {
                            tvEmpty.setVisibility(View.VISIBLE);
                        } else {
                            rv.setVisibility(View.VISIBLE);
                            ((ReviewsAdapter) rv.getAdapter()).setItems(reviews);
                        }
                        // Update overall rating display from fresh data
                        double avg = reviews.stream().mapToInt(FirestoreReview::getRating).average().orElse(0);
                        String ratingText = avg > 0 ? String.format("%.1f", avg) : "—";
                        ((TextView) root.findViewById(R.id.tvOverallRating)).setText(ratingText);
                        updateStars(root, (float) avg);
                    }

                    @Override
                    public void onFailure(String message) {
                        if (getContext() == null) return;
                        pb.setVisibility(View.GONE);
                        tvEmpty.setVisibility(View.VISIBLE);
                    }
                });
    }

    private void updateStars(View root, float rating) {
        int[] starIds = { R.id.star1, R.id.star2, R.id.star3, R.id.star4, R.id.star5 };
        for (int i = 0; i < starIds.length; i++) {
            ImageView iv = root.findViewById(starIds[i]);
            iv.setImageResource((i + 1) <= Math.round(rating)
                    ? R.drawable.ic_star
                    : R.drawable.ic_star_outline);
        }
    }

    // ── Inner adapter ──────────────────────────────────────────────────────

    interface OnDeleteClickListener {
        void onDelete(String reviewId, String studentId);
    }

    private static class ReviewsAdapter extends RecyclerView.Adapter<ReviewsAdapter.VH> {

        private final List<FirestoreReview> items;
        private final String currentUid;
        private final OnDeleteClickListener deleteListener;

        ReviewsAdapter(List<FirestoreReview> items, String currentUid,
                       OnDeleteClickListener deleteListener) {
            this.items          = items;
            this.currentUid     = currentUid;
            this.deleteListener = deleteListener;
        }

        void setItems(List<FirestoreReview> newItems) {
            items.clear();
            items.addAll(newItems);
            notifyDataSetChanged();
        }

        @NonNull
        @Override
        public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.student_item_review, parent, false);
            return new VH(v);
        }

        @Override
        public void onBindViewHolder(@NonNull VH holder, int position) {
            FirestoreReview review = items.get(position);

            holder.tvInitial.setText(review.getInitial());

            String rollNo = review.getRollNumber();
            String name   = review.getStudentName() != null ? review.getStudentName() : "";
            holder.tvAuthor.setText(rollNo.isEmpty() ? name : name + " · " + rollNo);

            holder.tvRating.setText(review.getRating() + ".0");

            String comment = review.getComment();
            if (comment != null && !comment.isEmpty()) {
                holder.tvComment.setVisibility(View.VISIBLE);
                holder.tvComment.setText(comment);
            } else {
                holder.tvComment.setVisibility(View.GONE);
            }

            boolean isOwn = currentUid != null && currentUid.equals(review.getStudentId());
            holder.btnDelete.setVisibility(isOwn ? View.VISIBLE : View.GONE);
            if (isOwn) {
                holder.btnDelete.setOnClickListener(v ->
                        deleteListener.onDelete(review.getId(), review.getStudentId()));
            }
        }

        @Override
        public int getItemCount() { return items.size(); }

        static class VH extends RecyclerView.ViewHolder {
            final TextView    tvInitial;
            final TextView    tvAuthor;
            final TextView    tvRating;
            final TextView    tvComment;
            final ImageButton btnDelete;

            VH(@NonNull View itemView) {
                super(itemView);
                tvInitial  = itemView.findViewById(R.id.tvReviewInitial);
                tvAuthor   = itemView.findViewById(R.id.tvReviewAuthor);
                tvRating   = itemView.findViewById(R.id.tvReviewRating);
                tvComment  = itemView.findViewById(R.id.tvReviewComment);
                btnDelete  = itemView.findViewById(R.id.btnDeleteReview);
            }
        }
    }
}
