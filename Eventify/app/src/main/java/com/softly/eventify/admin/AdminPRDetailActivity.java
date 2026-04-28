package com.softly.eventify.admin;

import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.softly.eventify.R;
import com.softly.eventify.model.FirestorePRRequest;
import com.softly.eventify.service.FirestoreEventRepository;

import java.util.HashMap;
import java.util.Map;

/**
 * Admin screen for reviewing a single PR request.
 * Provides Approve and Reject actions for PENDING requests.
 * On approval/rejection, sends an in-app notification to the organiser.
 */
public class AdminPRDetailActivity extends AppCompatActivity {

    public static final String EXTRA_PR_ID = "pr_id";

    private FirestorePRRequest currentPR;

    private TextView       tvStatusBadge, tvPurpose, tvRequestedItems;
    private TextView       tvVendor, tvAmount, tvLinkedEvent, tvContact;
    private TextView       tvOrganiser, tvOrganiserEmail;
    private MaterialButton btnApprove, btnReject;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.admin_activity_pr_detail);

        bindViews();
        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        String prId = getIntent().getStringExtra(EXTRA_PR_ID);
        if (prId == null) { finish(); return; }

        showLoading(true);
        FirestoreEventRepository.getInstance().getPRRequestById(prId,
                new FirestoreEventRepository.OnPRRequestLoadedCallback() {
                    @Override public void onSuccess(FirestorePRRequest pr) {
                        currentPR = pr;
                        showLoading(false);
                        populateViews(pr);
                    }
                    @Override public void onFailure(String message) {
                        Toast.makeText(AdminPRDetailActivity.this,
                                "Failed to load PR request.", Toast.LENGTH_SHORT).show();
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
        tvOrganiser      = findViewById(R.id.tvOrganiser);
        tvOrganiserEmail = findViewById(R.id.tvOrganiserEmail);
        btnApprove       = findViewById(R.id.btnApprove);
        btnReject        = findViewById(R.id.btnReject);
    }

    private void populateViews(FirestorePRRequest pr) {
        // Status badge
        String status = pr.getStatus() != null ? pr.getStatus() : "PENDING";
        tvStatusBadge.setText(statusLabel(status));
        GradientDrawable statusBg = (GradientDrawable) tvStatusBadge.getBackground().mutate();
        statusBg.setColor(statusColor(status));
        tvStatusBadge.setBackground(statusBg);
        tvStatusBadge.setTextColor(ContextCompat.getColor(this,
                "REJECTED".equalsIgnoreCase(status) ? R.color.white : R.color.dark_text));

        tvPurpose.setText(pr.getPurpose() != null ? pr.getPurpose() : "—");
        tvRequestedItems.setText(pr.getRequestedItemsForDisplay());
        tvVendor.setText(pr.getVendorName() != null ? pr.getVendorName() : "—");
        tvAmount.setText(pr.getFormattedAmount());
        tvLinkedEvent.setText(pr.getLinkedEventDisplayTitle());
        tvContact.setText(pr.getPointOfContactEmail() != null ? pr.getPointOfContactEmail() : "—");
        tvOrganiser.setText(pr.getOrganiserName() != null ? pr.getOrganiserName() : "—");
        tvOrganiserEmail.setText(pr.getOrganiserEmail() != null ? pr.getOrganiserEmail() : "");

        // Show action buttons only for PENDING requests
        if ("PENDING".equalsIgnoreCase(status)) {
            btnApprove.setVisibility(View.VISIBLE);
            btnReject.setVisibility(View.VISIBLE);
            btnApprove.setOnClickListener(v -> showApproveDialog());
            btnReject.setOnClickListener(v -> confirmAndReject());
        }
    }

    /** Shows a styled dialog prompting the admin to enter a PR number before approving. */
    private void showApproveDialog() {
        View dialogView = LayoutInflater.from(this)
                .inflate(R.layout.admin_dialog_approve_pr, null);

        TextInputLayout   tilPrNumber = dialogView.findViewById(R.id.tilPrNumber);
        TextInputEditText etPrNumber  = dialogView.findViewById(R.id.etPrNumber);

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setView(dialogView)
                .create();

        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        }

        dialogView.findViewById(R.id.btnDialogCancel).setOnClickListener(v -> dialog.dismiss());

        dialogView.findViewById(R.id.btnDialogApprove).setOnClickListener(v -> {
            String prNumber = etPrNumber.getText() != null
                    ? etPrNumber.getText().toString().trim() : "";
            if (TextUtils.isEmpty(prNumber)) {
                tilPrNumber.setError("PR number is required");
                return;
            }
            tilPrNumber.setError(null);
            dialog.dismiss();
            approveWithPrNumber(prNumber);
        });

        dialog.show();
    }

    private void approveWithPrNumber(String prNumber) {
        btnApprove.setEnabled(false);
        btnReject.setEnabled(false);

        Map<String, Object> updates = new HashMap<>();
        updates.put("status",   "APPROVED");
        updates.put("prNumber", prNumber);

        FirestoreEventRepository.getInstance().updatePRRequest(currentPR.getId(), updates,
                new FirestoreEventRepository.OnWriteCallback() {
                    @Override public void onSuccess(String id) {
                        sendOrganiserNotification("APPROVED", prNumber);
                        Toast.makeText(AdminPRDetailActivity.this,
                                "PR Request Approved.", Toast.LENGTH_SHORT).show();
                        setResult(RESULT_OK);
                        finish();
                    }
                    @Override public void onFailure(String message) {
                        Toast.makeText(AdminPRDetailActivity.this,
                                "Failed: " + message, Toast.LENGTH_SHORT).show();
                        btnApprove.setEnabled(true);
                        btnReject.setEnabled(true);
                    }
                });
    }

    private void confirmAndReject() {
        btnApprove.setEnabled(false);
        btnReject.setEnabled(false);

        FirestoreEventRepository.getInstance().updatePRRequestStatus(currentPR.getId(), "REJECTED",
                new FirestoreEventRepository.OnOperationCallback() {
                    @Override public void onSuccess() {
                        sendOrganiserNotification("REJECTED", null);
                        Toast.makeText(AdminPRDetailActivity.this,
                                "PR Request Rejected.", Toast.LENGTH_SHORT).show();
                        setResult(RESULT_OK);
                        finish();
                    }
                    @Override public void onFailure(String message) {
                        Toast.makeText(AdminPRDetailActivity.this,
                                "Failed: " + message, Toast.LENGTH_SHORT).show();
                        btnApprove.setEnabled(true);
                        btnReject.setEnabled(true);
                    }
                });
    }

    /**
     * Writes a notification to organiser_notifications/{organiserUid}/items.
     * @param prNumber the admin-assigned PR number (non-null only for APPROVED).
     */
    private void sendOrganiserNotification(String newStatus, String prNumber) {
        if (currentPR.getOrganiserUid() == null) return;

        boolean approved = "APPROVED".equalsIgnoreCase(newStatus);
        String  purpose  = currentPR.getPurpose() != null ? currentPR.getPurpose() : "your PR";

        String message = approved
                ? "Your PR request for \"" + purpose + "\" has been approved. PR Number: " + prNumber
                : "Your PR request for \"" + purpose + "\" has been rejected.";

        Map<String, Object> notif = new HashMap<>();
        notif.put("status",           newStatus);
        notif.put("prRequestId",      currentPR.getId());
        notif.put("prRequestPurpose", purpose);
        notif.put("message",          message);
        notif.put("sentAt",           System.currentTimeMillis());
        if (prNumber != null) notif.put("prNumber", prNumber);

        FirestoreEventRepository.getInstance()
                .sendOrganiserNotification(currentPR.getOrganiserUid(), notif,
                        new FirestoreEventRepository.OnWriteCallback() {
                            @Override public void onSuccess(String id) { /* silent */ }
                            @Override public void onFailure(String message) { /* silent */ }
                        });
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
