package com.softly.eventify.organiser;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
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
import com.softly.eventify.model.FirestoreStall;
import com.softly.eventify.model.RequestItem;
import com.softly.eventify.model.RequestItem.Status;
import com.softly.eventify.organiser.adapter.RequestItemAdapter;
import com.softly.eventify.service.FirestoreEventRepository;
import com.softly.eventify.service.FirestoreStallRepository;

import java.util.ArrayList;
import java.util.List;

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
    private final List<FirestoreStall> currentStalls = new ArrayList<>();
    private final List<FirestoreStall> pastStalls    = new ArrayList<>();

    private ListenerRegistration listenerRegistration;
    private ListenerRegistration stallListenerRegistration;

    private final FirestoreEventRepository repository      = FirestoreEventRepository.getInstance();
    private final FirestoreStallRepository stallRepository = FirestoreStallRepository.getInstance();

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

        ImageButton btnNotification = view.findViewById(R.id.btnHeaderNotification);
        if (btnNotification != null) {
            btnNotification.setOnClickListener(v ->
                    startActivity(new Intent(requireContext(), OrganiserNotificationsActivity.class)));
        }

        setupRecyclerView();
        setupTabs();
        setupChips();

        subscribeToEvents();
        subscribeToStalls();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (listenerRegistration != null) {
            listenerRegistration.remove();
            listenerRegistration = null;
        }
        if (stallListenerRegistration != null) {
            stallListenerRegistration.remove();
            stallListenerRegistration = null;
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

    private void subscribeToStalls() {
        String uid = OrganiserSession.getInstance().getUid();
        if (uid == null) return;

        stallListenerRegistration = stallRepository.listenToOrganiserStalls(uid,
                new FirestoreStallRepository.OnStallsLoadedCallback() {
                    @Override
                    public void onSuccess(List<FirestoreStall> stalls) {
                        if (!isAdded()) return;
                        currentStalls.clear();
                        pastStalls.clear();
                        for (FirestoreStall s : stalls) {
                            if (s.isCurrentStall()) {
                                currentStalls.add(s);
                            } else {
                                pastStalls.add(s);
                            }
                        }
                        refreshList(null);
                    }

                    @Override
                    public void onFailure(String message) {
                        // Stall load failure is non-fatal — events still show
                    }
                });
    }

    // ── RecyclerView ──────────────────────────────────────────────────────────

    private void setupRecyclerView() {
        adapter = new RequestItemAdapter();
        recyclerView.setLayoutManager(new LinearLayoutManager(requireContext()));
        recyclerView.setAdapter(adapter);
        adapter.setOnItemClickListener(item -> {
            if (item.getId() == null) return;

            Intent intent;
            if (item.getType() == RequestItem.Type.STALL) {
                intent = new Intent(requireContext(), ViewStallActivity.class);
                intent.putExtra(ViewStallActivity.EXTRA_STALL_ID, item.getId());
            } else {
                intent = new Intent(requireContext(), ViewEventActivity.class);
                intent.putExtra(ViewEventActivity.EXTRA_EVENT_ID, item.getId());
            }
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
        List<FirestoreEvent> eventSource = isCurrentTab ? currentEvents : pastEvents;
        List<FirestoreStall> stallSource = isCurrentTab ? currentStalls : pastStalls;

        List<RequestItem> items = new ArrayList<>();

        if (statusFilter == null) {
            eventSource.stream().map(FirestoreEvent::toRequestItem).forEach(items::add);
            stallSource.stream().map(FirestoreStall::toRequestItem).forEach(items::add);
        } else {
            final String statusName = statusFilter.name();
            eventSource.stream()
                    .filter(e -> statusName.equals(e.getStatus()))
                    .map(FirestoreEvent::toRequestItem)
                    .forEach(items::add);
            stallSource.stream()
                    .filter(s -> statusName.equals(s.getStatus()))
                    .map(FirestoreStall::toRequestItem)
                    .forEach(items::add);
        }

        adapter.updateData(items);

        boolean empty = items.isEmpty();
        tvEmpty.setVisibility(empty ? View.VISIBLE : View.GONE);
        recyclerView.setVisibility(empty ? View.GONE : View.VISIBLE);
        tvEmpty.setText(isCurrentTab ? R.string.empty_current : R.string.empty_past);
    }
}
