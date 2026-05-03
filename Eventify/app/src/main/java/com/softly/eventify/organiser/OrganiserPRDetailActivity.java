package com.softly.eventify.organiser;

import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.google.android.material.card.MaterialCardView;
import com.softly.eventify.R;
import com.softly.eventify.model.FirestorePRRequest;
import com.softly.eventify.service.FirestoreEventRepository;

/**
 * Read-only PR detail view for organisers.
 * Approved PRs display the admin-assigned PR number prominently.
 */
public class OrganiserPRDetailActivity extends AppCompatActivity {

    public static final String EXTRA_PR_ID = "pr_id";

    private TextView         tvStatusBadge, tvPurpose, tvRequestedItems;
    private TextView         tvVendor, tvAmount, tvLinkedEvent, tvContact;
    private TextView         tvPrNumber, tvCreatedByDelegate;
    private MaterialCardView cardPrNumber;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.organiser_activity_pr_detail);

        bindViews();
        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        String prId = getIntent().getStringExtra(EXTRA_PR_ID);
        if (prId == null) { finish(); return; }

        showLoading(true);
        FirestoreEventRepository.getInstance().getPRRequestById(prId,
                new FirestoreEventRepository.OnPRRequestLoadedCallback() {
                    @Override public void onSuccess(FirestorePRRequest pr) {
                        showLoading(false);
                        populateViews(pr);
                    }
                    @Override public void onFailure(String message) {
                        Toast.makeText(OrganiserPRDetailActivity.this,
                                "Failed to load PR details.", Toast.LENGTH_SHORT).show();
                        finish();
                    }
                });
    }

    private void bindViews() {
        tvStatusBadge    = findViewById(R.id.tvStatusBadge);
        tvPurpose        = findViewById(R.id.tvPurpose);
        tvRequestedItems = findViewById(R.id.tvRequestedItems);
        tvVendor         = findViewById(R.id.tvVendor);
        tvAmount         = findViewById(R.id.tvAmount);
        tvLinkedEvent    = findViewById(R.id.tvLinkedEvent);
        tvContact        = findViewById(R.id.tvContact);
        tvPrNumber          = findViewById(R.id.tvPrNumber);
        tvCreatedByDelegate = findViewById(R.id.tvCreatedByDelegate);
        cardPrNumber        = findViewById(R.id.cardPrNumber);
    }

    private void populateViews(FirestorePRRequest pr) {
        String status = pr.getStatus() != null ? pr.getStatus() : "PENDING";

        // Status badge
        tvStatusBadge.setText(statusLabel(status));
        GradientDrawable bg = (GradientDrawable) tvStatusBadge.getBackground().mutate();
        bg.setColor(statusColor(status));
        tvStatusBadge.setBackground(bg);
        tvStatusBadge.setTextColor(ContextCompat.getColor(this,
                R.color.dark_text));

        // PR Number card — shown only when approved and a PR number exists
        if ("APPROVED".equalsIgnoreCase(status)
                && pr.getPrNumber() != null && !pr.getPrNumber().isEmpty()) {
            cardPrNumber.setVisibility(View.VISIBLE);
            tvPrNumber.setText(pr.getPrNumber());
        }

        tvPurpose.setText(pr.getPurpose() != null ? pr.getPurpose() : "—");
        tvRequestedItems.setText(pr.getRequestedItemsForDisplay());
        tvVendor.setText(pr.getVendorName() != null ? pr.getVendorName() : "—");
        tvAmount.setText(pr.getFormattedAmount());
        tvLinkedEvent.setText(pr.getLinkedEventDisplayTitle());
        tvContact.setText(pr.getPointOfContactEmail() != null ? pr.getPointOfContactEmail() : "—");
        String delegateName = pr.getDelegateStudentName();
        if (delegateName != null && !delegateName.isEmpty()) {
            tvCreatedByDelegate.setText("Submitted via " + delegateName);
            tvCreatedByDelegate.setVisibility(View.VISIBLE);
        } else {
            tvCreatedByDelegate.setVisibility(View.GONE);
        }
    }

    private void showLoading(boolean loading) {
        findViewById(R.id.progressBar).setVisibility(loading ? View.VISIBLE : View.GONE);
        findViewById(R.id.scrollContent).setVisibility(loading ? View.GONE : View.VISIBLE);
    }

    private String statusLabel(String status) {
        if (status == null) return "Pending";
        switch (status.toUpperCase()) {
            case "APPROVED": return "Approved";
            case "REJECTED": return "Rejected";
            default:         return "Pending";
        }
    }

    private int statusColor(String status) {
        if (status == null) return ContextCompat.getColor(this, R.color.alert_amber);
        switch (status.toUpperCase()) {
            case "APPROVED": return ContextCompat.getColor(this, R.color.success_green);
            case "REJECTED": return ContextCompat.getColor(this, R.color.danger_red);
            default:         return ContextCompat.getColor(this, R.color.alert_amber);
        }
    }
}
