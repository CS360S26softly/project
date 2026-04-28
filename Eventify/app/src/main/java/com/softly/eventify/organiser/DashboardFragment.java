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
import com.softly.eventify.model.FirestorePRRequest;
import com.softly.eventify.model.FirestoreVenueBooking;
import com.softly.eventify.model.RequestItem;
import com.softly.eventify.model.RequestItem.Status;
import com.softly.eventify.organiser.adapter.RequestItemAdapter;
import com.softly.eventify.service.FirestoreEventRepository;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Organiser dashboard fragment showing submitted events and PR requests.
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
    private final List<FirestoreEvent>        currentEvents   = new ArrayList<>();
    private final List<FirestoreEvent>        pastEvents      = new ArrayList<>();
    private final List<FirestorePRRequest>    currentPRs      = new ArrayList<>();
    private final List<FirestorePRRequest>    pastPRs         = new ArrayList<>();
    private final List<FirestoreVenueBooking> currentVenues   = new ArrayList<>();
    private final List<FirestoreVenueBooking> pastVenues      = new ArrayList<>();

    private ListenerRegistration eventListener;
    private ListenerRegistration prListener;
    private ListenerRegistration venueListener;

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

        View bellBtn = view.findViewById(R.id.btnHeaderNotification);
        if (bellBtn != null) {
            bellBtn.setOnClickListener(v ->
                    startActivity(new Intent(requireContext(), OrganiserNotificationsActivity.class)));
        }

        setupRecyclerView();
        setupTabs();
        setupChips();
    }

    @Override
    public void onStart() {
        super.onStart();
        subscribeToEvents();
        subscribeToPRs();
        subscribeToVenues();
    }

    @Override
    public void onStop() {
        super.onStop();
        if (eventListener != null) { eventListener.remove(); eventListener = null; }
        if (prListener    != null) { prListener.remove();    prListener    = null; }
        if (venueListener != null) { venueListener.remove(); venueListener = null; }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (eventListener != null) { eventListener.remove(); eventListener = null; }
        if (prListener    != null) { prListener.remove();    prListener    = null; }
        if (venueListener != null) { venueListener.remove(); venueListener = null; }
    }

    // ── Firestore subscriptions ────────────────────────────────────────────────

    private void subscribeToEvents() {
        String uid = OrganiserSession.getInstance().getUid();
        if (uid == null) return;

        eventListener = repository.listenToOrganiserEvents(uid,
                new FirestoreEventRepository.OnEventsLoadedCallback() {
                    @Override
                    public void onSuccess(List<FirestoreEvent> events) {
                        if (!isAdded()) return;
                        repository.autoCompleteExpiredEvents(events);
                        currentEvents.clear();
                        pastEvents.clear();
                        for (FirestoreEvent e : events) {
                            if (e.isCurrentEvent()) currentEvents.add(e);
                            else                     pastEvents.add(e);
                        }
                        refreshList(null);
                    }

                    @Override
                    public void onFailure(String message) {
                        if (isAdded()) showError();
                    }
                });
    }

    private void subscribeToPRs() {
        String uid = OrganiserSession.getInstance().getUid();
        if (uid == null) return;

        prListener = repository.listenToOrganiserPRRequests(uid,
                new FirestoreEventRepository.OnPRRequestsLoadedCallback() {
                    @Override
                    public void onSuccess(List<FirestorePRRequest> prs) {
                        if (!isAdded()) return;
                        currentPRs.clear();
                        pastPRs.clear();
                        for (FirestorePRRequest pr : prs) {
                            String s = pr.getStatus() != null ? pr.getStatus() : "PENDING";
                            if ("REJECTED".equalsIgnoreCase(s)) pastPRs.add(pr);
                            else                                 currentPRs.add(pr);
                        }
                        refreshList(null);
                    }

                    @Override
                    public void onFailure(String message) {
                        // PRs unavailable — events still show fine
                    }
                });
    }

    private void subscribeToVenues() {
        String uid = OrganiserSession.getInstance().getUid();
        if (uid == null) return;

        venueListener = repository.listenToOrganiserVenueBookings(uid,
                new FirestoreEventRepository.OnVenueBookingsLoadedCallback() {
                    @Override
                    public void onSuccess(List<FirestoreVenueBooking> bookings) {
                        if (!isAdded()) return;
                        currentVenues.clear();
                        pastVenues.clear();
                        for (FirestoreVenueBooking b : bookings) {
                            // All venue bookings (including rejected) appear on the Current tab
                            // so the Rejected chip filter works. Rejected also appear on Past tab.
                            currentVenues.add(b);
                            String s = b.getStatus() != null ? b.getStatus() : "PENDING";
                            if ("REJECTED".equalsIgnoreCase(s)) pastVenues.add(b);
                        }
                        refreshList(null);
                    }

                    @Override
                    public void onFailure(String message) {
                        // Venues unavailable — other items still show fine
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
            if (item.getType() == RequestItem.Type.EVENT) {
                Intent intent = new Intent(requireContext(), ViewEventActivity.class);
                intent.putExtra(ViewEventActivity.EXTRA_EVENT_ID, item.getId());
                startActivity(intent);
            } else if (item.getType() == RequestItem.Type.PR) {
                if (item.getStatus() == Status.PENDING) {
                    Intent intent = new Intent(requireContext(), CreatePRRequestActivity.class);
                    intent.putExtra(CreatePRRequestActivity.EXTRA_PR_ID, item.getId());
                    startActivity(intent);
                } else {
                    Intent intent = new Intent(requireContext(), OrganiserPRDetailActivity.class);
                    intent.putExtra(OrganiserPRDetailActivity.EXTRA_PR_ID, item.getId());
                    startActivity(intent);
                }
            } else if (item.getType() == RequestItem.Type.VENUE) {
                if (item.getStatus() == Status.PENDING) {
                    Intent intent = new Intent(requireContext(), CreateVenueBookingActivity.class);
                    intent.putExtra(CreateVenueBookingActivity.EXTRA_BOOKING_ID, item.getId());
                    startActivity(intent);
                } else {
                    Intent intent = new Intent(requireContext(), OrganiserVenueDetailActivity.class);
                    intent.putExtra(OrganiserVenueDetailActivity.EXTRA_BOOKING_ID, item.getId());
                    startActivity(intent);
                }
            }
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
                if (isCurrentTab) ((Chip) chipGroupCurrent.getChildAt(0)).setChecked(true);
                else              ((Chip) chipGroupPast.getChildAt(0)).setChecked(true);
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
            if (id == R.id.chipApproved)             filter = Status.APPROVED;
            else if (id == R.id.chipPending)         filter = Status.PENDING;
            else if (id == R.id.chipRejectedCurrent) filter = Status.REJECTED;
            refreshList(filter);
        });

        chipGroupPast.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.isEmpty()) return;
            int id = checkedIds.get(0);
            Status filter = null;
            if (id == R.id.chipCompleted)         filter = Status.COMPLETED;
            else if (id == R.id.chipCancelled)    filter = Status.CANCELLED;
            else if (id == R.id.chipRejectedPast) filter = Status.REJECTED;
            refreshList(filter);
        });
    }

    // ── Refresh ───────────────────────────────────────────────────────────────

    private void refreshList(@Nullable Status statusFilter) {
        List<RequestItem> items = new ArrayList<>();

        // Events
        List<FirestoreEvent> eventSource = isCurrentTab ? currentEvents : pastEvents;
        for (FirestoreEvent e : eventSource) {
            if (statusFilter == null || statusFilter.name().equals(e.getStatus())) {
                items.add(e.toRequestItem());
            }
        }

        // PRs
        List<FirestorePRRequest> prSource = isCurrentTab ? currentPRs : pastPRs;
        for (FirestorePRRequest pr : prSource) {
            if (statusFilter == null || statusFilter.name().equals(pr.getStatus())) {
                items.add(pr.toRequestItem());
            }
        }

        // Venue bookings
        List<FirestoreVenueBooking> venueSource = isCurrentTab ? currentVenues : pastVenues;
        for (FirestoreVenueBooking b : venueSource) {
            if (statusFilter == null || statusFilter.name().equals(b.getStatus())) {
                items.add(b.toRequestItem());
            }
        }

        adapter.updateData(items);

        boolean empty = items.isEmpty();
        tvEmpty.setVisibility(empty ? View.VISIBLE : View.GONE);
        recyclerView.setVisibility(empty ? View.GONE : View.VISIBLE);
        tvEmpty.setText(isCurrentTab ? R.string.empty_current : R.string.empty_past);
    }

    private void showError() {
        tvEmpty.setVisibility(View.VISIBLE);
        tvEmpty.setText("Failed to load requests.");
        recyclerView.setVisibility(View.GONE);
    }
}
