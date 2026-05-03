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
import com.google.android.material.tabs.TabLayout;
import com.google.firebase.firestore.ListenerRegistration;
import com.softly.eventify.R;
import com.softly.eventify.admin.adapter.AdminEventRequestAdapter;
import com.softly.eventify.model.FirestoreEvent;
import com.softly.eventify.service.FirestoreEventRepository;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Admin event-requests list split into current and past requests.
 * Subscribes to a real-time Firestore listener and opens AdminEventDetailActivity on tap.
 */
public class AdminEventRequestsActivity extends AppCompatActivity {

    private TabLayout tabLayout;
    private ChipGroup chipGroupStatus;
    private RecyclerView recyclerView;
    private TextView tvEmpty;
    private AdminEventRequestAdapter adapter;

    private final List<FirestoreEvent> currentEvents = new ArrayList<>();
    private final List<FirestoreEvent> pastEvents    = new ArrayList<>();

    private ListenerRegistration eventsListener;
    private boolean updatingStatusChips = false;

    private final ActivityResultLauncher<Intent> detailLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(),
                    result -> {
                        // Refresh list when returning from detail (status may have changed)
                        if (result.getResultCode() == RESULT_OK) {
                            // The real-time listener will pick up the change automatically
                        }
                    });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.admin_activity_event_requests);

        tabLayout    = findViewById(R.id.tabLayout);
        chipGroupStatus = findViewById(R.id.chipGroupStatus);
        recyclerView = findViewById(R.id.recyclerView);
        tvEmpty      = findViewById(R.id.tvEmpty);

        ImageButton btnBack = findViewById(R.id.btnBack);
        btnBack.setOnClickListener(v -> finish());

        adapter = new AdminEventRequestAdapter();
        adapter.setOnItemClickListener(event -> {
            Intent intent = new Intent(this, AdminEventDetailActivity.class);
            intent.putExtra(AdminEventDetailActivity.EXTRA_EVENT_ID, event.getId());
            detailLauncher.launch(intent);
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

        loadEvents();
    }

    private void loadEvents() {
        String dept = AdminSession.getInstance().getDepartment();
        eventsListener = FirestoreEventRepository.getInstance()
                .listenToAllEventsByDepartment(dept, new FirestoreEventRepository.OnEventsLoadedCallback() {
                    @Override
                    public void onSuccess(List<FirestoreEvent> events) {
                        currentEvents.clear();
                        pastEvents.clear();
                        for (FirestoreEvent event : events) {
                            if (isCurrentRequest(event)) currentEvents.add(event);
                            else                         pastEvents.add(event);
                        }
                        tabLayout.getTabAt(0).setText("Current Requests (" + currentEvents.size() + ")");
                        tabLayout.getTabAt(1).setText("Past Requests (" + pastEvents.size() + ")");
                        updateListForTab(tabLayout.getSelectedTabPosition());
                    }

                    @Override
                    public void onFailure(String message) {
                        tvEmpty.setText("Failed to load events: " + message);
                        tvEmpty.setVisibility(View.VISIBLE);
                        recyclerView.setVisibility(View.GONE);
                    }
                });
    }

    private void updateListForTab(int tabIndex) {
        List<FirestoreEvent> source = tabIndex == 0 ? currentEvents : pastEvents;
        updateStatusChips(source);
        String statusFilter = selectedStatusFilter();
        List<FirestoreEvent> listToShow = new ArrayList<>();
        for (FirestoreEvent event : source) {
            if (statusFilter == null || statusFilter.equalsIgnoreCase(event.getStatus())) {
                listToShow.add(event);
            }
        }
        adapter.setEvents(listToShow);
        tvEmpty.setVisibility(listToShow.isEmpty() ? View.VISIBLE : View.GONE);
        recyclerView.setVisibility(listToShow.isEmpty() ? View.GONE : View.VISIBLE);
        tvEmpty.setText(tabIndex == 0 ? "No current event requests found." : "No past event requests found.");
    }

    private void updateStatusChips(List<FirestoreEvent> source) {
        Set<String> statuses = new HashSet<>();
        for (FirestoreEvent event : source) {
            statuses.add(normalizedStatus(event.getStatus()));
        }

        updatingStatusChips = true;
        findViewById(R.id.chipAll).setVisibility(View.VISIBLE);
        setChipVisible(R.id.chipPending, statuses.contains("PENDING"));
        setChipVisible(R.id.chipApproved, statuses.contains("APPROVED"));
        setChipVisible(R.id.chipRejected, statuses.contains("REJECTED"));
        setChipVisible(R.id.chipCompleted, statuses.contains("COMPLETED"));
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
        if (checkedId == R.id.chipCompleted) return "COMPLETED";
        if (checkedId == R.id.chipCancelled) return "CANCELLED";
        return null;
    }

    private String normalizedStatus(String status) {
        return status != null && !status.isEmpty() ? status.toUpperCase() : "PENDING";
    }

    private boolean isCurrentRequest(FirestoreEvent event) {
        return !event.isDatePassed();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (eventsListener != null) eventsListener.remove();
    }
}
