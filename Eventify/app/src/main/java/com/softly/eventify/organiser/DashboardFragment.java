package com.softly.eventify.organiser;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.tabs.TabLayout;
import com.google.firebase.firestore.ListenerRegistration;
import com.softly.eventify.R;
import com.softly.eventify.model.FirestoreEvent;
import com.softly.eventify.model.RequestItem;
import com.softly.eventify.model.RequestItem.Status;
import com.softly.eventify.organiser.adapter.RequestItemAdapter;
import com.softly.eventify.service.FirestoreEventRepository;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Organiser dashboard fragment showing an overview of submitted events and quick-action cards.
 */
public class DashboardFragment extends Fragment {

    private RequestItemAdapter   adapter;
    private TabLayout            tabLayout;
    private View                 scrollChipsCurrent, scrollChipsPast;
    private ChipGroup            chipGroupCurrent, chipGroupPast;
    private RecyclerView         recyclerView;
    private TextView             tvEmpty;

    private boolean isCurrentTab = true;

    // Live data from Firestore
    private final List<FirestoreEvent> currentEvents = new ArrayList<>();
    private final List<FirestoreEvent> pastEvents    = new ArrayList<>();

    private ListenerRegistration listenerRegistration;

    private final FirestoreEventRepository repository = FirestoreEventRepository.getInstance();

    // ── Lifecycle ─────────────────────────────────────────────────────────────

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.organiser_fragment_dashboard, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        tabLayout          = view.findViewById(R.id.tabLayout);
        scrollChipsCurrent = view.findViewById(R.id.scrollChipsCurrent);
        scrollChipsPast    = view.findViewById(R.id.scrollChipsPast);
        chipGroupCurrent   = view.findViewById(R.id.chipGroupCurrent);
        chipGroupPast      = view.findViewById(R.id.chipGroupPast);
        recyclerView       = view.findViewById(R.id.recyclerView);
        tvEmpty            = view.findViewById(R.id.tvEmpty);

        setupRecyclerView();
        setupTabs();
        setupChips();

        subscribeToEvents();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (listenerRegistration != null) {
            listenerRegistration.remove();
            listenerRegistration = null;
        }
    }

    // ── Firestore subscription ─────────────────────────────────────────────────

    private void subscribeToEvents() {
        String uid = OrganiserSession.getInstance().getUid();
        if (uid == null) return;

        listenerRegistration = repository.listenToOrganiserEvents(uid,
                new FirestoreEventRepository.OnEventsLoadedCallback() {
                    @Override
                    public void onSuccess(List<FirestoreEvent> events) {
                        if (!isAdded()) return;

                        // Auto-complete any events whose date has passed
                        repository.autoCompleteExpiredEvents(events);

                        // Partition into current vs past
                        currentEvents.clear();
                        pastEvents.clear();
                        for (FirestoreEvent e : events) {
                            if (e.isCurrentEvent()) {
                                currentEvents.add(e);
                            } else {
                                pastEvents.add(e);
                            }
                        }

                        refreshList(null);
                    }

                    @Override
                    public void onFailure(String message) {
                        if (isAdded()) {
                            tvEmpty.setVisibility(View.VISIBLE);
                            tvEmpty.setText("Failed to load events.");
                            recyclerView.setVisibility(View.GONE);
                        }
                    }
                });
    }

    // ── RecyclerView ──────────────────────────────────────────────────────────

    private void setupRecyclerView() {
        adapter = new RequestItemAdapter();
        recyclerView.setLayoutManager(new LinearLayoutManager(requireContext()));
        recyclerView.setAdapter(adapter);
        adapter.setOnItemClickListener(item -> {
            if (item.getType() != RequestItem.Type.EVENT) return;
            if (item.getId() == null) return;

            Intent intent = new Intent(requireContext(), ViewEventActivity.class);
            intent.putExtra(ViewEventActivity.EXTRA_EVENT_ID, item.getId());
            startActivity(intent);
        });
    }

    // ── Tabs ──────────────────────────────────────────────────────────────────

    private void setupTabs() {
        tabLayout.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                isCurrentTab = tab.getPosition() == 0;
                scrollChipsCurrent.setVisibility(isCurrentTab ? View.VISIBLE : View.GONE);
                scrollChipsPast.setVisibility(isCurrentTab ? View.GONE : View.VISIBLE);
                if (isCurrentTab) {
                    ((Chip) chipGroupCurrent.getChildAt(0)).setChecked(true);
                } else {
                    ((Chip) chipGroupPast.getChildAt(0)).setChecked(true);
                }
                refreshList(null);
            }

            @Override public void onTabUnselected(TabLayout.Tab tab) {}
            @Override public void onTabReselected(TabLayout.Tab tab) {}
        });
    }

    // ── Chips ─────────────────────────────────────────────────────────────────

    private void setupChips() {
        chipGroupCurrent.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.isEmpty()) return;
            int id = checkedIds.get(0);
            Status filter = null;
            if (id == R.id.chipApproved)           filter = Status.APPROVED;
            else if (id == R.id.chipPending)       filter = Status.PENDING;
            else if (id == R.id.chipRejectedCurrent) filter = Status.REJECTED;
            refreshList(filter);
        });

        chipGroupPast.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.isEmpty()) return;
            int id = checkedIds.get(0);
            Status filter = null;
            if (id == R.id.chipCompleted)          filter = Status.COMPLETED;
            else if (id == R.id.chipCancelled)     filter = Status.CANCELLED;
            else if (id == R.id.chipRejectedPast)  filter = Status.REJECTED;
            refreshList(filter);
        });
    }

    // ── Refresh ───────────────────────────────────────────────────────────────

    private void refreshList(@Nullable Status statusFilter) {
        List<FirestoreEvent> source = isCurrentTab ? currentEvents : pastEvents;

        List<RequestItem> items;
        if (statusFilter == null) {
            items = source.stream()
                    .map(FirestoreEvent::toRequestItem)
                    .collect(Collectors.toList());
        } else {
            final String statusName = statusFilter.name();
            items = source.stream()
                    .filter(e -> statusName.equals(e.getStatus()))
                    .map(FirestoreEvent::toRequestItem)
                    .collect(Collectors.toList());
        }

        adapter.updateData(items);

        boolean empty = items.isEmpty();
        tvEmpty.setVisibility(empty ? View.VISIBLE : View.GONE);
        recyclerView.setVisibility(empty ? View.GONE : View.VISIBLE);
        tvEmpty.setText(isCurrentTab ? R.string.empty_current : R.string.empty_past);
    }
}
