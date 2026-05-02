package com.softly.eventify.admin;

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
import com.softly.eventify.service.FirestoreEventRepository;
import com.softly.eventify.service.FirestoreStallRepository;

import java.util.HashMap;
import java.util.Map;

/**
 * Admin screen for reviewing one stall request with approve/reject/cancel actions.
 */
public class AdminStallDetailActivity extends AppCompatActivity {

    public static final String EXTRA_STALL_ID = "extra_stall_id";

    private final FirestoreStallRepository repository = FirestoreStallRepository.getInstance();

    private String stallId;
    private FirestoreStall currentStall;
    private MaterialButton btnPrimaryAction;
    private MaterialButton btnSecondaryAction;
    private TextView tvTypeBadge;
    private TextView tvStatusBadge;
    private TextView tvOrgBadge;
    private TextView tvTitle;
    private TextView tvDate;
    private TextView tvTime;
    private TextView tvVenue;
    private TextView tvContact;
    private TextView tvDescription;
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
        tvDescription = findViewById(R.id.tvDescription);
        btnPrimaryAction = findViewById(R.id.btnPrimaryAction);
        btnSecondaryAction = findViewById(R.id.btnSecondaryAction);
    }

    private void loadStall() {
        showLoading(true);
        repository.getStallById(stallId, new FirestoreStallRepository.OnStallLoadedCallback() {
            @Override
            public void onSuccess(FirestoreStall stall) {
                currentStall = stall;
                showLoading(false);
                populateViews(stall);
            }

            @Override
            public void onFailure(String message) {
                Toast.makeText(AdminStallDetailActivity.this, message, Toast.LENGTH_SHORT).show();
                finish();
            }
        });
    }

    private void populateViews(FirestoreStall stall) {
        String status = stall.getStatus() != null ? stall.getStatus() : "PENDING";

        tvTypeBadge.setText("Stall Request");
        tvOrgBadge.setText(stall.getOrganizationName() != null && !stall.getOrganizationName().isEmpty()
                ? stall.getOrganizationName() : "Organisation");
        tvTitle.setText(stall.getStallName() != null ? stall.getStallName() : "");
        tvDate.setText(stall.getFormattedDate());
        tvTime.setText(stall.getFormattedHours());
        tvVenue.setText(stall.getVenue() != null ? stall.getVenue() : "—");
        tvContact.setText(stall.getPointOfContactEmail() != null ? stall.getPointOfContactEmail() : "—");
        tvDescription.setText(stall.getDescription() != null ? stall.getDescription() : "");

        tvStatusBadge.setText(statusLabel(status));
        GradientDrawable statusBg = (GradientDrawable) tvStatusBadge.getBackground().mutate();
        statusBg.setColor(getColor(statusColor(status)));
        tvStatusBadge.setBackground(statusBg);
        tvStatusBadge.setTextColor(getColor(
                "REJECTED".equalsIgnoreCase(status) || "CANCELLED".equalsIgnoreCase(status)
                        ? R.color.white : R.color.dark_text));

        configureActions(status);
    }

    private void configureActions(String status) {
        btnPrimaryAction.setEnabled(true);
        btnSecondaryAction.setEnabled(true);

        if ("PENDING".equalsIgnoreCase(status)) {
            btnPrimaryAction.setVisibility(View.VISIBLE);
            btnSecondaryAction.setVisibility(View.VISIBLE);
            btnPrimaryAction.setText("Approve");
            btnPrimaryAction.setBackgroundTintList(getColorStateList(R.color.success_green));
            btnPrimaryAction.setOnClickListener(v -> updateStatus("APPROVED"));
            btnSecondaryAction.setText("Reject");
            btnSecondaryAction.setOnClickListener(v -> updateStatus("REJECTED"));
        } else if ("APPROVED".equalsIgnoreCase(status)) {
            btnPrimaryAction.setVisibility(View.VISIBLE);
            btnSecondaryAction.setVisibility(View.GONE);
            btnPrimaryAction.setText("Cancel Stall");
            btnPrimaryAction.setBackgroundTintList(getColorStateList(R.color.danger_red));
            btnPrimaryAction.setOnClickListener(v -> showCancelDialog());
        } else {
            btnPrimaryAction.setVisibility(View.GONE);
            btnSecondaryAction.setVisibility(View.GONE);
        }
    }

    private void showCancelDialog() {
        new AlertDialog.Builder(this)
                .setTitle("Cancel Stall")
                .setMessage("Are you sure you want to cancel this approved stall?")
                .setPositiveButton("Cancel Stall", (dialog, which) -> updateStatus("CANCELLED"))
                .setNegativeButton("Keep Stall", null)
                .show();
    }

    private void updateStatus(String newStatus) {
        btnPrimaryAction.setEnabled(false);
        btnSecondaryAction.setEnabled(false);
        repository.updateStallStatus(stallId, newStatus, new FirestoreStallRepository.OnOperationCallback() {
            @Override
            public void onSuccess() {
                if ("APPROVED".equalsIgnoreCase(newStatus) && currentStall != null) {
                    sendApprovalNotifications(currentStall);
                }
                Toast.makeText(AdminStallDetailActivity.this,
                        "Stall " + statusLabel(newStatus).toLowerCase() + ".", Toast.LENGTH_SHORT).show();
                setResult(RESULT_OK);
                finish();
            }

            @Override
            public void onFailure(String message) {
                btnPrimaryAction.setEnabled(true);
                btnSecondaryAction.setEnabled(true);
                Toast.makeText(AdminStallDetailActivity.this,
                        "Failed: " + message, Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void showLoading(boolean loading) {
        progressBar.setVisibility(loading ? View.VISIBLE : View.GONE);
        contentView.setVisibility(loading ? View.GONE : View.VISIBLE);
    }

    private void sendApprovalNotifications(FirestoreStall stall) {
        String stallName = stall.getStallName() != null ? stall.getStallName() : "A stall";

        Map<String, Object> studentNotif = new HashMap<>();
        studentNotif.put("eventTitle", stallName);
        studentNotif.put("message", "\"" + stallName + "\" stall is now live!");
        studentNotif.put("organiserName", stall.getOrganiserName() != null ? stall.getOrganiserName() : "");
        studentNotif.put("type", "STALL");
        studentNotif.put("sentAt", System.currentTimeMillis());
        FirestoreEventRepository.getInstance().sendNotification(studentNotif,
                new FirestoreEventRepository.OnWriteCallback() {
                    @Override
                    public void onSuccess(String documentId) {}

                    @Override
                    public void onFailure(String message) {}
                });

        if (stall.getOrganiserUid() != null) {
            repository.sendOrganiserNotification(
                    stall.getOrganiserUid(), stall.getId(), stallName,
                    new FirestoreStallRepository.OnOperationCallback() {
                        @Override
                        public void onSuccess() {}

                        @Override
                        public void onFailure(String message) {}
                    });
        }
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
