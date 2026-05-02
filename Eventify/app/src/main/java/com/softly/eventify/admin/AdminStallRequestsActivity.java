package com.softly.eventify.admin;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.tabs.TabLayout;
import com.google.firebase.firestore.ListenerRegistration;
import com.softly.eventify.R;
import com.softly.eventify.admin.adapter.AdminStallRequestAdapter;
import com.softly.eventify.model.FirestoreStall;
import com.softly.eventify.service.FirestoreEventRepository;
import com.softly.eventify.service.FirestoreStallRepository;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Admin stall-requests list with Current and Past request tabs.
 * Inline approve / reject / cancel actions directly on each card.
 */
public class AdminStallRequestsActivity extends AppCompatActivity {

    private TabLayout              tabLayout;
    private ChipGroup              chipGroupStatus;
    private RecyclerView           recyclerView;
    private TextView               tvEmpty;
    private AdminStallRequestAdapter adapter;

    private final List<FirestoreStall> currentStalls = new ArrayList<>();
    private final List<FirestoreStall> pastStalls    = new ArrayList<>();

    private ListenerRegistration stallsListener;
    private boolean updatingStatusChips = false;

    private final FirestoreStallRepository repository = FirestoreStallRepository.getInstance();
    private final ActivityResultLauncher<android.content.Intent> detailLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(),
                    result -> { });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.admin_activity_stall_requests);

        tabLayout    = findViewById(R.id.tabLayout);
        chipGroupStatus = findViewById(R.id.chipGroupStatus);
        recyclerView = findViewById(R.id.recyclerView);
        tvEmpty      = findViewById(R.id.tvEmpty);

        ImageButton btnBack = findViewById(R.id.btnBack);
        btnBack.setOnClickListener(v -> finish());

        adapter = new AdminStallRequestAdapter();
        adapter.setOnItemClickListener(stall -> {
            android.content.Intent intent = new android.content.Intent(this, AdminStallDetailActivity.class);
            intent.putExtra(AdminStallDetailActivity.EXTRA_STALL_ID, stall.getId());
            detailLauncher.launch(intent);
        });
        adapter.setOnActionListener(new AdminStallRequestAdapter.OnActionListener() {
            @Override
            public void onApprove(FirestoreStall stall) {
                confirmStatusChange(stall, "APPROVED",
                        "Approve stall request?",
                        "\"" + stall.getStallName() + "\" will be visible to students.");
            }

            @Override
            public void onReject(FirestoreStall stall) {
                confirmStatusChange(stall, "REJECTED",
                        "Reject stall request?",
                        "\"" + stall.getStallName() + "\" will be marked as rejected.");
            }

            @Override
            public void onCancel(FirestoreStall stall) {
                confirmStatusChange(stall, "CANCELLED",
                        "Cancel approved stall?",
                        "\"" + stall.getStallName() + "\" will be removed from the student view.");
            }
        });

        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(adapter);

        tabLayout.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override public void onTabSelected(TabLayout.Tab tab)   { updateListForTab(tab.getPosition()); }
            @Override public void onTabUnselected(TabLayout.Tab tab) {}
            @Override public void onTabReselected(TabLayout.Tab tab) {}
        });
        chipGroupStatus.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (!updatingStatusChips && !checkedIds.isEmpty()) {
                updateListForTab(tabLayout.getSelectedTabPosition());
            }
        });

        loadStalls();
    }

    private void loadStalls() {
        stallsListener = repository.listenToAllStalls(new FirestoreStallRepository.OnStallsLoadedCallback() {
            @Override
            public void onSuccess(List<FirestoreStall> stalls) {
                currentStalls.clear();
                pastStalls.clear();
                for (FirestoreStall stall : stalls) {
                    if (isCurrentRequest(stall)) currentStalls.add(stall);
                    else                         pastStalls.add(stall);
                }
                tabLayout.getTabAt(0).setText("Current Requests (" + currentStalls.size() + ")");
                tabLayout.getTabAt(1).setText("Past Requests (" + pastStalls.size() + ")");
                updateListForTab(tabLayout.getSelectedTabPosition());
            }

            @Override
            public void onFailure(String message) {
                tvEmpty.setText("Failed to load stall requests: " + message);
                tvEmpty.setVisibility(View.VISIBLE);
                recyclerView.setVisibility(View.GONE);
            }
        });
    }

    private void updateListForTab(int tabIndex) {
        List<FirestoreStall> source = tabIndex == 0 ? currentStalls : pastStalls;
        updateStatusChips(source);
        String statusFilter = selectedStatusFilter();
        List<FirestoreStall> listToShow = new ArrayList<>();
        for (FirestoreStall stall : source) {
            if (statusFilter == null || statusFilter.equalsIgnoreCase(stall.getStatus())) {
                listToShow.add(stall);
            }
        }
        adapter.setStalls(listToShow);
        tvEmpty.setVisibility(listToShow.isEmpty() ? View.VISIBLE : View.GONE);
        recyclerView.setVisibility(listToShow.isEmpty() ? View.GONE : View.VISIBLE);
        tvEmpty.setText(tabIndex == 0 ? "No current stall requests found." : "No past stall requests found.");
    }

    private void updateStatusChips(List<FirestoreStall> source) {
        Set<String> statuses = new HashSet<>();
        for (FirestoreStall stall : source) {
            statuses.add(normalizedStatus(stall.getStatus()));
        }

        updatingStatusChips = true;
        findViewById(R.id.chipAll).setVisibility(View.VISIBLE);
        setChipVisible(R.id.chipPending, statuses.contains("PENDING"));
        setChipVisible(R.id.chipApproved, statuses.contains("APPROVED"));
        setChipVisible(R.id.chipRejected, statuses.contains("REJECTED"));
        setChipVisible(R.id.chipCancelled, statuses.contains("CANCELLED"));

        int checkedId = chipGroupStatus.getCheckedChipId();
        if (checkedId == View.NO_ID || findViewById(checkedId).getVisibility() != View.VISIBLE) {
            chipGroupStatus.check(R.id.chipAll);
        }
        updatingStatusChips = false;
    }

    private void setChipVisible(int chipId, boolean visible) {
        findViewById(chipId).setVisibility(visible ? View.VISIBLE : View.GONE);
    }

    private String selectedStatusFilter() {
        int checkedId = chipGroupStatus.getCheckedChipId();
        if (checkedId == R.id.chipPending) return "PENDING";
        if (checkedId == R.id.chipApproved) return "APPROVED";
        if (checkedId == R.id.chipRejected) return "REJECTED";
        if (checkedId == R.id.chipCancelled) return "CANCELLED";
        return null;
    }

    private String normalizedStatus(String status) {
        return status != null && !status.isEmpty() ? status.toUpperCase() : "PENDING";
    }

    private boolean isCurrentRequest(FirestoreStall stall) {
        long dateEpoch = stall.getDateEpoch();
        if (dateEpoch <= 0) return true;
        long endOfStallDay = dateEpoch + (24L * 60L * 60L * 1000L);
        return endOfStallDay >= System.currentTimeMillis();
    }

    private void confirmStatusChange(FirestoreStall stall, String newStatus,
                                     String title, String message) {
        View dialogView = LayoutInflater.from(this)
                .inflate(R.layout.admin_dialog_stall_action, null);

        ((TextView) dialogView.findViewById(R.id.tvDialogTitle)).setText(title);
        ((TextView) dialogView.findViewById(R.id.tvDialogMessage)).setText(message);

        MaterialButton btnConfirm = dialogView.findViewById(R.id.btnConfirm);
        if ("APPROVED".equalsIgnoreCase(newStatus)) {
            btnConfirm.setText("Approve");
            btnConfirm.setBackgroundTintList(
                    ContextCompat.getColorStateList(this, R.color.success_green));
        } else {
            btnConfirm.setText("REJECTED".equalsIgnoreCase(newStatus) ? "Reject" : "Cancel Stall");
            btnConfirm.setBackgroundTintList(
                    ContextCompat.getColorStateList(this, R.color.danger_red));
        }

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setView(dialogView)
                .create();
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        }

        dialogView.findViewById(R.id.btnNevermind).setOnClickListener(v -> dialog.dismiss());
        btnConfirm.setOnClickListener(v -> {
            dialog.dismiss();
            repository.updateStallStatus(stall.getId(), newStatus,
                    new FirestoreStallRepository.OnOperationCallback() {
                        @Override
                        public void onSuccess() {
                            Toast.makeText(AdminStallRequestsActivity.this,
                                    "Status updated.", Toast.LENGTH_SHORT).show();
                            refreshUIAfterStatusChange(); // Refresh UI after successful update
                            if ("APPROVED".equalsIgnoreCase(newStatus)) {
                                sendApprovalNotifications(stall);
                            }
                        }

                        @Override
                        public void onFailure(String error) {
                            Toast.makeText(AdminStallRequestsActivity.this,
                                    "Failed: " + error, Toast.LENGTH_LONG).show();
                        }
                    });
        });

        dialog.show();
    }

    private void sendApprovalNotifications(FirestoreStall stall) {
        String stallName = stall.getStallName() != null ? stall.getStallName() : "A stall";

        // Notify all students via shared notifications collection
        Map<String, Object> studentNotif = new HashMap<>();
        studentNotif.put("eventTitle",    stallName);
        studentNotif.put("message",       "\"" + stallName + "\" stall is now live!");
        studentNotif.put("organiserName", stall.getOrganiserName() != null ? stall.getOrganiserName() : "");
        studentNotif.put("type",          "ANNOUNCEMENT");
        studentNotif.put("sourceType",    "STALL");
        studentNotif.put("sentAt",        System.currentTimeMillis());
        FirestoreEventRepository.getInstance().sendNotification(studentNotif, new FirestoreEventRepository.OnWriteCallback() {
            @Override public void onSuccess(String documentId) {}
            @Override public void onFailure(String message) {}
        });

        // Notify the organiser via their private notifications collection
        if (stall.getOrganiserUid() != null) {
            repository.sendOrganiserNotification(
                    stall.getOrganiserUid(), stall.getId(), stallName,
                    new FirestoreStallRepository.OnOperationCallback() {
                        @Override public void onSuccess() {}
                        @Override public void onFailure(String message) {}
                    });
        }
    }

    private void refreshUIAfterStatusChange() {
        loadStalls(); // Reload stalls to reflect the latest status changes
        Toast.makeText(this, "UI refreshed after status change.", Toast.LENGTH_SHORT).show();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (stallsListener != null) stallsListener.remove();
    }
}
