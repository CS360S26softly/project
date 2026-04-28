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

import com.google.android.material.tabs.TabLayout;
import com.google.firebase.firestore.ListenerRegistration;
import com.softly.eventify.R;
import com.softly.eventify.admin.adapter.AdminPRRequestAdapter;
import com.softly.eventify.model.FirestorePRRequest;
import com.softly.eventify.service.FirestoreEventRepository;

import java.util.ArrayList;
import java.util.List;

/**
 * Admin screen listing all PR requests with Pending and All tabs.
 */
public class AdminPRRequestsActivity extends AppCompatActivity {

    private TabLayout           tabLayout;
    private RecyclerView        recyclerView;
    private TextView            tvEmpty;
    private AdminPRRequestAdapter adapter;

    private final List<FirestorePRRequest> allRequests     = new ArrayList<>();
    private final List<FirestorePRRequest> pendingRequests = new ArrayList<>();

    private ListenerRegistration prListener;

    private final ActivityResultLauncher<Intent> detailLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(),
                    result -> { /* real-time listener handles refresh */ });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.admin_activity_pr_requests);

        tabLayout    = findViewById(R.id.tabLayout);
        recyclerView = findViewById(R.id.recyclerView);
        tvEmpty      = findViewById(R.id.tvEmpty);

        ((ImageButton) findViewById(R.id.btnBack)).setOnClickListener(v -> finish());

        adapter = new AdminPRRequestAdapter();
        adapter.setOnItemClickListener(pr -> {
            Intent intent = new Intent(this, AdminPRDetailActivity.class);
            intent.putExtra(AdminPRDetailActivity.EXTRA_PR_ID, pr.getId());
            detailLauncher.launch(intent);
        });
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(adapter);

        tabLayout.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override public void onTabSelected(TabLayout.Tab tab)   { updateListForTab(tab.getPosition()); }
            @Override public void onTabUnselected(TabLayout.Tab tab) {}
            @Override public void onTabReselected(TabLayout.Tab tab) {}
        });

        loadPRRequests();
    }

    private void loadPRRequests() {
        prListener = FirestoreEventRepository.getInstance()
                .listenToAllPRRequests(new FirestoreEventRepository.OnPRRequestsLoadedCallback() {
                    @Override
                    public void onSuccess(List<FirestorePRRequest> requests) {
                        allRequests.clear();
                        pendingRequests.clear();
                        for (FirestorePRRequest pr : requests) {
                            allRequests.add(pr);
                            if ("PENDING".equalsIgnoreCase(pr.getStatus())) {
                                pendingRequests.add(pr);
                            }
                        }
                        tabLayout.getTabAt(0).setText("Pending (" + pendingRequests.size() + ")");
                        tabLayout.getTabAt(1).setText("All (" + allRequests.size() + ")");
                        updateListForTab(tabLayout.getSelectedTabPosition());
                    }

                    @Override
                    public void onFailure(String message) {
                        tvEmpty.setText("Failed to load PR requests: " + message);
                        tvEmpty.setVisibility(View.VISIBLE);
                        recyclerView.setVisibility(View.GONE);
                    }
                });
    }

    private void updateListForTab(int tabIndex) {
        List<FirestorePRRequest> list = tabIndex == 0 ? pendingRequests : allRequests;
        adapter.setItems(list);
        tvEmpty.setVisibility(list.isEmpty() ? View.VISIBLE : View.GONE);
        recyclerView.setVisibility(list.isEmpty() ? View.GONE : View.VISIBLE);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (prListener != null) prListener.remove();
    }
}
