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
import com.softly.eventify.admin.adapter.AdminEventRequestAdapter;
import com.softly.eventify.model.FirestoreEvent;
import com.softly.eventify.service.FirestoreEventRepository;

import java.util.ArrayList;
import java.util.List;

/**
 * Admin event-requests list split into current and past requests.
 * Subscribes to a real-time Firestore listener and opens AdminEventDetailActivity on tap.
 */
public class AdminEventRequestsActivity extends AppCompatActivity {

    private TabLayout tabLayout;
    private RecyclerView recyclerView;
    private TextView tvEmpty;
    private AdminEventRequestAdapter adapter;

    private final List<FirestoreEvent> currentEvents = new ArrayList<>();
    private final List<FirestoreEvent> pastEvents    = new ArrayList<>();

    private ListenerRegistration eventsListener;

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

        loadEvents();
    }

    private void loadEvents() {
        eventsListener = FirestoreEventRepository.getInstance()
                .listenToAllEvents(new FirestoreEventRepository.OnEventsLoadedCallback() {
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
        List<FirestoreEvent> listToShow = tabIndex == 0 ? currentEvents : pastEvents;
        adapter.setEvents(listToShow);
        tvEmpty.setVisibility(listToShow.isEmpty() ? View.VISIBLE : View.GONE);
        recyclerView.setVisibility(listToShow.isEmpty() ? View.GONE : View.VISIBLE);
        tvEmpty.setText(tabIndex == 0 ? "No current event requests found." : "No past event requests found.");
    }

    private boolean isCurrentRequest(FirestoreEvent event) {
        long eventDate = event.getDateEpoch();
        return eventDate <= 0 || eventDate >= System.currentTimeMillis();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (eventsListener != null) eventsListener.remove();
    }
}
