package com.softly.eventify.admin;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.chip.ChipGroup;
import com.google.firebase.firestore.ListenerRegistration;
import com.softly.eventify.R;
import com.softly.eventify.admin.adapter.AdminPRRequestAdapter;
import com.softly.eventify.model.FirestorePRRequest;
import com.softly.eventify.service.FirestoreEventRepository;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Admin screen listing PR requests with a status selector.
 */
public class AdminPRRequestsActivity extends AppCompatActivity {

    private ChipGroup           chipGroupStatus;
    private RecyclerView        recyclerView;
    private TextView            tvEmpty;
    private AdminPRRequestAdapter adapter;

    private final List<FirestorePRRequest> allRequests = new ArrayList<>();
    private final List<FirestorePRRequest> pendingRequests = new ArrayList<>();
    private final List<FirestorePRRequest> approvedRequests = new ArrayList<>();
    private final List<FirestorePRRequest> rejectedRequests = new ArrayList<>();

    private ListenerRegistration prListener;
    private boolean updatingStatusChips = false;

    private final ActivityResultLauncher<Intent> detailLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(),
                    result -> { /* real-time listener handles refresh */ });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.admin_activity_pr_requests);

        chipGroupStatus = findViewById(R.id.chipGroupStatus);
        recyclerView    = findViewById(R.id.recyclerView);
        tvEmpty         = findViewById(R.id.tvEmpty);

        ((ImageButton) findViewById(R.id.btnBack)).setOnClickListener(v -> finish());

        adapter = new AdminPRRequestAdapter();
        adapter.setOnItemClickListener(pr -> {
            Intent intent = new Intent(this, AdminPRDetailActivity.class);
            intent.putExtra(AdminPRDetailActivity.EXTRA_PR_ID, pr.getId());
            detailLauncher.launch(intent);
        });
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(adapter);

        chipGroupStatus.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (!updatingStatusChips && !checkedIds.isEmpty()) updateListForStatus(checkedIds.get(0));
        });

        loadPRRequests();
    }

    private void loadPRRequests() {
        String dept = com.softly.eventify.admin.AdminSession.getInstance().getDepartment();
        prListener = FirestoreEventRepository.getInstance()
                .listenToAllPRRequestsByDepartment(dept, new FirestoreEventRepository.OnPRRequestsLoadedCallback() {
                    @Override
                    public void onSuccess(List<FirestorePRRequest> requests) {
                        allRequests.clear();
                        pendingRequests.clear();
                        approvedRequests.clear();
                        rejectedRequests.clear();
                        for (FirestorePRRequest pr : requests) {
                            allRequests.add(pr);
                            String status = pr.getStatus() != null ? pr.getStatus() : "PENDING";
                            if ("APPROVED".equalsIgnoreCase(status))      approvedRequests.add(pr);
                            else if ("REJECTED".equalsIgnoreCase(status)) rejectedRequests.add(pr);
                            else                                          pendingRequests.add(pr);
                        }
                        updateListForStatus(chipGroupStatus.getCheckedChipId());
                    }

                    @Override
                    public void onFailure(String message) {
                        tvEmpty.setText("Failed to load PR requests: " + message);
                        tvEmpty.setVisibility(View.VISIBLE);
                        recyclerView.setVisibility(View.GONE);
                    }
                });
    }

    private void updateListForStatus(int checkedId) {
        updateStatusChips();
        checkedId = chipGroupStatus.getCheckedChipId();
        List<FirestorePRRequest> list;
        String emptyMessage;
        if (checkedId == R.id.chipApproved) {
            list = approvedRequests;
            emptyMessage = "No approved PR requests found.";
        } else if (checkedId == R.id.chipRejected) {
            list = rejectedRequests;
            emptyMessage = "No rejected PR requests found.";
        } else if (checkedId == R.id.chipPending) {
            list = pendingRequests;
            emptyMessage = "No pending PR requests found.";
        } else {
            list = allRequests;
            emptyMessage = "No PR requests found.";
        }
        adapter.setItems(list);
        tvEmpty.setVisibility(list.isEmpty() ? View.VISIBLE : View.GONE);
        recyclerView.setVisibility(list.isEmpty() ? View.GONE : View.VISIBLE);
        tvEmpty.setText(emptyMessage);
    }

    private void updateStatusChips() {
        Set<String> statuses = new HashSet<>();
        for (FirestorePRRequest request : allRequests) {
            statuses.add(normalizedStatus(request.getStatus()));
        }

        updatingStatusChips = true;
        findViewById(R.id.chipAll).setVisibility(View.VISIBLE);
        setChipVisible(R.id.chipPending, statuses.contains("PENDING"));
        setChipVisible(R.id.chipApproved, statuses.contains("APPROVED"));
        setChipVisible(R.id.chipRejected, statuses.contains("REJECTED"));

        int checkedId = chipGroupStatus.getCheckedChipId();
        if (checkedId == View.NO_ID || findViewById(checkedId).getVisibility() != View.VISIBLE) {
            chipGroupStatus.check(R.id.chipAll);
        }
        updatingStatusChips = false;
    }

    private void setChipVisible(int chipId, boolean visible) {
        findViewById(chipId).setVisibility(visible ? View.VISIBLE : View.GONE);
    }

    private String normalizedStatus(String status) {
        return status != null && !status.isEmpty() ? status.toUpperCase() : "PENDING";
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (prListener != null) prListener.remove();
    }
}
