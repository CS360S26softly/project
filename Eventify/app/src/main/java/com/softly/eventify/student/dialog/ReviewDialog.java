package com.softly.eventify.student.dialog;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.softly.eventify.R;
import com.softly.eventify.service.FirestoreEventRepository;
import com.softly.eventify.student.SessionManager;

/** Bottom-sheet dialog for submitting a star-rated review for an attended event. */
public class ReviewDialog extends BottomSheetDialogFragment {

    private static final String ARG_EVENT_ID = "event_id";

    public interface OnReviewSubmittedListener {
        void onReviewSubmitted(String eventId);
    }

    private int selectedRating = 0;
    private OnReviewSubmittedListener listener;

    public static ReviewDialog newInstance(String eventId) {
        ReviewDialog d = new ReviewDialog();
        Bundle args = new Bundle();
        args.putString(ARG_EVENT_ID, eventId);
        d.setArguments(args);
        return d;
    }

    public void setOnReviewSubmittedListener(OnReviewSubmittedListener listener) {
        this.listener = listener;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.student_dialog_review, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        String eventId = getArguments() != null ? getArguments().getString(ARG_EVENT_ID) : null;

        ImageView[] stars = {
                view.findViewById(R.id.star1),
                view.findViewById(R.id.star2),
                view.findViewById(R.id.star3),
                view.findViewById(R.id.star4),
                view.findViewById(R.id.star5)
        };

        for (int i = 0; i < stars.length; i++) {
            final int rating = i + 1;
            stars[i].setOnClickListener(v -> {
                selectedRating = rating;
                updateStars(stars, rating);
            });
        }

        TextInputEditText etReview = view.findViewById(R.id.etReview);
        MaterialButton btnSubmit = view.findViewById(R.id.btnSubmit);

        view.findViewById(R.id.btnCancel).setOnClickListener(v -> dismiss());

        btnSubmit.setOnClickListener(v -> {
            if (selectedRating == 0) {
                Toast.makeText(requireContext(), "Please select a rating", Toast.LENGTH_SHORT).show();
                return;
            }
            if (eventId == null || !SessionManager.isInitialized()) {
                Toast.makeText(requireContext(), "Unable to submit review", Toast.LENGTH_SHORT).show();
                return;
            }

            String comment = etReview.getText() != null
                    ? etReview.getText().toString().trim() : "";

            btnSubmit.setEnabled(false);

            FirestoreEventRepository.getInstance().submitReview(
                    eventId,
                    SessionManager.getUid(),
                    SessionManager.getStudentName(),
                    SessionManager.getStudentEmail(),
                    selectedRating,
                    comment,
                    new FirestoreEventRepository.OnOperationCallback() {
                        @Override
                        public void onSuccess() {
                            if (getContext() == null) return;
                            SessionManager.addReviewed(eventId);
                            Toast.makeText(requireContext(),
                                    "Review submitted!", Toast.LENGTH_SHORT).show();
                            if (listener != null) listener.onReviewSubmitted(eventId);
                            dismiss();
                        }

                        @Override
                        public void onFailure(String message) {
                            if (getContext() == null) return;
                            btnSubmit.setEnabled(true);
                            Toast.makeText(requireContext(),
                                    "Failed to submit. Please try again.", Toast.LENGTH_SHORT).show();
                        }
                    }
            );
        });
    }

    private void updateStars(ImageView[] stars, int rating) {
        for (int i = 0; i < stars.length; i++) {
            stars[i].setImageResource(i < rating ? R.drawable.ic_star : R.drawable.ic_star_outline);
        }
    }
}
