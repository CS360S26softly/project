package com.softly.eventify.organiser;

import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.softly.eventify.R;
import com.softly.eventify.model.FirestoreStall;
import com.softly.eventify.service.FirestoreStallRepository;

/**
 * Organiser screen for reviewing a submitted stall request and cancelling an approved stall.
 */
public class ViewStallActivity extends AppCompatActivity {

    public static final String EXTRA_STALL_ID = "extra_stall_id";

    private final FirestoreStallRepository repository = FirestoreStallRepository.getInstance();

    private String stallId;
    private MaterialButton btnCancelStall;
    private TextView tvTypeBadge;
    private TextView tvStatusBadge;
    private TextView tvOrgBadge;
    private TextView tvTitle;
    private TextView tvDate;
    private TextView tvTime;
    private TextView tvVenue;
    private TextView tvContact;
    private TextView tvDescription;
    private TextView tvCreatedByDelegate;
    private View progressBar;
    private View contentView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.shared_activity_stall_detail);

        bindViews();

        stallId = getIntent().getStringExtra(EXTRA_STALL_ID);
        if (stallId == null || stallId.isEmpty()) {
            Toast.makeText(this, "Stall not found.", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        ((ImageButton) findViewById(R.id.btnBack)).setOnClickListener(v -> finish());
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadStall();
    }

    private void bindViews() {
        progressBar = findViewById(R.id.progressBar);
        contentView = findViewById(R.id.scrollContent);
        tvTypeBadge = findViewById(R.id.tvTypeBadge);
        tvStatusBadge = findViewById(R.id.tvStatusBadge);
        tvOrgBadge = findViewById(R.id.tvOrgBadge);
        tvTitle = findViewById(R.id.tvTitle);
        tvDate = findViewById(R.id.tvDate);
        tvTime = findViewById(R.id.tvTime);
        tvVenue = findViewById(R.id.tvVenue);
        tvContact = findViewById(R.id.tvContact);
        tvDescription      = findViewById(R.id.tvDescription);
        tvCreatedByDelegate = findViewById(R.id.tvCreatedByDelegate);
        btnCancelStall = findViewById(R.id.btnPrimaryAction);
        findViewById(R.id.btnSecondaryAction).setVisibility(View.GONE);
    }

    private void loadStall() {
        showLoading(true);
        repository.getStallById(stallId, new FirestoreStallRepository.OnStallLoadedCallback() {
            @Override
            public void onSuccess(FirestoreStall stall) {
                showLoading(false);
                populateViews(stall);
            }

            @Override
            public void onFailure(String message) {
                Toast.makeText(ViewStallActivity.this, message, Toast.LENGTH_SHORT).show();
                finish();
            }
        });
    }

    private void populateViews(FirestoreStall stall) {
        String status = stall.getStatus() != null ? stall.getStatus() : "PENDING";

        tvTypeBadge.setVisibility(View.GONE);
        tvOrgBadge.setVisibility(View.GONE);
        tvTitle.setText(stall.getStallName() != null ? stall.getStallName() : "");
        tvDate.setText(stall.getFormattedDate());
        tvTime.setText(stall.getFormattedHours());
        tvVenue.setText(stall.getVenue() != null ? stall.getVenue() : "—");
        tvContact.setText(stall.getPointOfContactEmail() != null ? stall.getPointOfContactEmail() : "—");
        tvDescription.setText(stall.getDescription() != null ? stall.getDescription() : "");
        String delegateName = stall.getDelegateStudentName();
        if (delegateName != null && !delegateName.isEmpty()) {
            tvCreatedByDelegate.setText("Submitted via " + delegateName);
            tvCreatedByDelegate.setVisibility(View.VISIBLE);
        } else {
            tvCreatedByDelegate.setVisibility(View.GONE);
        }

        tvStatusBadge.setText(statusLabel(status));
        GradientDrawable statusBg = (GradientDrawable) tvStatusBadge.getBackground().mutate();
        statusBg.setColor(getColor(statusColor(status)));
        tvStatusBadge.setBackground(statusBg);
        tvStatusBadge.setTextColor(getColor(
                "REJECTED".equalsIgnoreCase(status) || "CANCELLED".equalsIgnoreCase(status)
                        ? R.color.white : R.color.dark_text));

        if ("APPROVED".equalsIgnoreCase(status)) {
            btnCancelStall.setVisibility(View.VISIBLE);
            btnCancelStall.setText("Cancel Stall");
            btnCancelStall.setOnClickListener(v -> showCancelConfirmation());
        } else {
            btnCancelStall.setVisibility(View.GONE);
        }
    }

    private void showCancelConfirmation() {
        new AlertDialog.Builder(this)
                .setTitle("Cancel Stall")
                .setMessage("Are you sure you want to cancel this approved stall?")
                .setPositiveButton("Cancel Stall", (dialog, which) -> cancelStall())
                .setNegativeButton("Keep Stall", null)
                .show();
    }

    private void cancelStall() {
        btnCancelStall.setEnabled(false);
        repository.updateStallStatus(stallId, "CANCELLED", new FirestoreStallRepository.OnOperationCallback() {
            @Override
            public void onSuccess() {
                Toast.makeText(ViewStallActivity.this, "Stall cancelled.", Toast.LENGTH_SHORT).show();
                finish();
            }

            @Override
            public void onFailure(String message) {
                btnCancelStall.setEnabled(true);
                Toast.makeText(ViewStallActivity.this,
                        "Failed to cancel stall.", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void showLoading(boolean loading) {
        progressBar.setVisibility(loading ? View.VISIBLE : View.GONE);
        contentView.setVisibility(loading ? View.GONE : View.VISIBLE);
    }

    private String statusLabel(String status) {
        if (status == null) return "Pending";
        switch (status.toUpperCase()) {
            case "APPROVED": return "Approved";
            case "REJECTED": return "Rejected";
            case "CANCELLED": return "Cancelled";
            default: return "Pending";
        }
    }

    private int statusColor(String status) {
        if (status == null) return R.color.alert_amber;
        switch (status.toUpperCase()) {
            case "APPROVED": return R.color.success_green;
            case "REJECTED":
            case "CANCELLED": return R.color.danger_red;
            default: return R.color.alert_amber;
        }
    }
}
