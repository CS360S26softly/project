package com.softly.eventify.admin;

import android.os.Bundle;
import android.view.View;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.tabs.TabLayout;
import com.google.firebase.firestore.ListenerRegistration;
import com.softly.eventify.R;
import com.softly.eventify.admin.adapter.AdminEventRequestAdapter;
import com.softly.eventify.model.FirestoreEvent;
import com.softly.eventify.service.FirestoreEventRepository;

import java.util.ArrayList;
import java.util.List;

public class AdminEventRequestsActivity extends AppCompatActivity {

    private ImageButton btnBack;
    private TabLayout tabLayout;
    private RecyclerView recyclerView;
    private TextView tvEmpty;
    private AdminEventRequestAdapter adapter;

    private List<FirestoreEvent> allEvents = new ArrayList<>();
    private List<FirestoreEvent> pendingEvents = new ArrayList<>();
    
    private ListenerRegistration eventsListener;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.admin_activity_event_requests);

        btnBack = findViewById(R.id.btnBack);
        tabLayout = findViewById(R.id.tabLayout);
        recyclerView = findViewById(R.id.recyclerView);
        tvEmpty = findViewById(R.id.tvEmpty);

        btnBack.setOnClickListener(v -> finish());

        adapter = new AdminEventRequestAdapter();
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(adapter);

        tabLayout.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                updateListForTab(tab.getPosition());
            }

            @Override
            public void onTabUnselected(TabLayout.Tab tab) {}

            @Override
            public void onTabReselected(TabLayout.Tab tab) {}
        });

        loadEvents();
    }

    private void loadEvents() {
        eventsListener = FirestoreEventRepository.getInstance().listenToAllEvents(new FirestoreEventRepository.OnEventsLoadedCallback() {
            @Override
            public void onSuccess(List<FirestoreEvent> events) {
                allEvents.clear();
                pendingEvents.clear();

                for (FirestoreEvent event : events) {
                    allEvents.add(event);
                    if ("PENDING".equalsIgnoreCase(event.getStatus())) {
                        pendingEvents.add(event);
                    }
                }

                // Update tab text
                tabLayout.getTabAt(0).setText("Pending (" + pendingEvents.size() + ")");
                tabLayout.getTabAt(1).setText("All Events (" + allEvents.size() + ")");

                // Update current list based on selected tab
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
        List<FirestoreEvent> listToShow = tabIndex == 0 ? pendingEvents : allEvents;
        adapter.setEvents(listToShow);
        
        if (listToShow.isEmpty()) {
            tvEmpty.setVisibility(View.VISIBLE);
            recyclerView.setVisibility(View.GONE);
        } else {
            tvEmpty.setVisibility(View.GONE);
            recyclerView.setVisibility(View.VISIBLE);
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (eventsListener != null) {
            eventsListener.remove();
        }
    }
}
