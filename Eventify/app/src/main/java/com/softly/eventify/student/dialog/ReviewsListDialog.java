package com.softly.eventify.student.dialog;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.softly.eventify.R;

import java.util.Arrays;
import java.util.List;

/**
 * Bottom-sheet dialog displaying the list of reviews submitted for a specific event.
 */
public class ReviewsListDialog extends BottomSheetDialogFragment {

    private static final String ARG_TITLE  = "title";
    private static final String ARG_RATING = "rating";

    public ReviewsListDialog(String eventTitle, float rating) {
        Bundle args = new Bundle();
        args.putString(ARG_TITLE, eventTitle);
        args.putFloat(ARG_RATING, rating);
        setArguments(args);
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

        float rating = getArguments() != null ? getArguments().getFloat(ARG_RATING, 0f) : 0f;

        ((TextView) view.findViewById(R.id.tvOverallRating)).setText(String.valueOf(rating));

        view.findViewById(R.id.btnClose).setOnClickListener(v -> dismiss());

        RecyclerView rv = view.findViewById(R.id.rvReviews);
        rv.setLayoutManager(new LinearLayoutManager(requireContext()));
        rv.setAdapter(new ReviewsAdapter(getSampleReviews()));
    }

    private List<String[]> getSampleReviews() {
        // Each entry: { author, comment }
        return Arrays.asList(
                new String[]{"Ali Hassan",     "Great event, very well organised!"},
                new String[]{"Sara Malik",     "Loved the sessions, learned a lot."},
                new String[]{"Omar Farooq",    "Would definitely attend again."},
                new String[]{"Zainab Iqbal",   "Smooth registration and helpful staff."},
                new String[]{"Bilal Ahmed",    "Excellent venue and great speakers."}
        );
    }

    // ── Inner adapter ──────────────────────────────────────────────────

    private static class ReviewsAdapter
            extends RecyclerView.Adapter<ReviewsAdapter.VH> {

        private final List<String[]> items;

        ReviewsAdapter(List<String[]> items) { this.items = items; }

        @NonNull
        @Override
        public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.student_item_review, parent, false);
            return new VH(v);
        }

        @Override
        public void onBindViewHolder(@NonNull VH holder, int position) {
            String[] item = items.get(position);
            holder.tvAuthor.setText(item[0]);
            holder.tvComment.setText(item[1]);
        }

        @Override
        public int getItemCount() { return items.size(); }

        static class VH extends RecyclerView.ViewHolder {
            final TextView tvAuthor;
            final TextView tvComment;
            VH(@NonNull View itemView) {
                super(itemView);
                tvAuthor  = itemView.findViewById(R.id.tvReviewAuthor);
                tvComment = itemView.findViewById(R.id.tvReviewComment);
            }
        }
    }
}
