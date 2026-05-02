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
import com.softly.eventify.model.FirestoreStall;
import com.softly.eventify.model.FirestoreVenueBooking;
import com.softly.eventify.model.RequestItem;
import com.softly.eventify.model.RequestItem.Status;
import com.softly.eventify.organiser.adapter.RequestItemAdapter;
import com.softly.eventify.service.FirestoreEventRepository;
import com.softly.eventify.service.FirestoreStallRepository;

import java.util.ArrayList;
import java.util.List;

/**
 * Organiser dashboard fragment showing submitted event, stall, PR, and venue requests.
 */
public class DashboardFragment extends Fragment {

    private RequestItemAdapter adapter;
    private TabLayout          tabLayout;
    private View               scrollChipsCurrent, scrollChipsPast;
    private ChipGroup          chipGroupCurrent, chipGroupPast;
    private RecyclerView       recyclerView;
    private TextView           tvEmpty;

    private boolean isCurrentTab = true;

    private final List<FirestoreEvent>        currentEvents = new ArrayList<>();
    private final List<FirestoreEvent>        pastEvents    = new ArrayList<>();
    private final List<FirestoreStall>        currentStalls = new ArrayList<>();
    private final List<FirestoreStall>        pastStalls    = new ArrayList<>();
    private final List<FirestorePRRequest>    currentPRs    = new ArrayList<>();
    private final List<FirestorePRRequest>    pastPRs       = new ArrayList<>();
    private final List<FirestoreVenueBooking> currentVenues = new ArrayList<>();
    private final List<FirestoreVenueBooking> pastVenues    = new ArrayList<>();

    private ListenerRegistration eventListener;
    private ListenerRegistration stallListener;
    private ListenerRegistration prListener;
    private ListenerRegistration venueListener;

    private final FirestoreEventRepository repository      = FirestoreEventRepository.getInstance();
    private final FirestoreStallRepository stallRepository = FirestoreStallRepository.getInstance();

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
        subscribeToStalls();
        subscribeToPRs();
        subscribeToVenues();
    }

    @Override
    public void onStop() {
        super.onStop();
        removeListeners();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        removeListeners();
    }

    private void removeListeners() {
        if (eventListener != null) { eventListener.remove(); eventListener = null; }
        if (stallListener != null) { stallListener.remove(); stallListener = null; }
        if (prListener    != null) { prListener.remove();    prListener    = null; }
        if (venueListener != null) { venueListener.remove(); venueListener = null; }
    }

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

    private void subscribeToStalls() {
        String uid = OrganiserSession.getInstance().getUid();
        if (uid == null) return;

        stallListener = stallRepository.listenToOrganiserStalls(uid,
                new FirestoreStallRepository.OnStallsLoadedCallback() {
                    @Override
                    public void onSuccess(List<FirestoreStall> stalls) {
                        if (!isAdded()) return;
                        currentStalls.clear();
                        pastStalls.clear();
                        for (FirestoreStall s : stalls) {
                            if (s.isCurrentStall()) currentStalls.add(s);
                            else                    pastStalls.add(s);
                        }
                        refreshList(null);
                    }

                    @Override
                    public void onFailure(String message) {
                        // Stall load failure is non-fatal; other request types can still render.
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
                            else                                currentPRs.add(pr);
                        }
                        refreshList(null);
                    }

                    @Override
                    public void onFailure(String message) {
                        // PRs unavailable; other request types can still render.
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
                            currentVenues.add(b);
                            String s = b.getStatus() != null ? b.getStatus() : "PENDING";
                            if ("REJECTED".equalsIgnoreCase(s)) pastVenues.add(b);
                        }
                        refreshList(null);
                    }

                    @Override
                    public void onFailure(String message) {
                        // Venues unavailable; other request types can still render.
                    }
                });
    }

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
            } else if (item.getType() == RequestItem.Type.STALL) {
                Intent intent = new Intent(requireContext(), ViewStallActivity.class);
                intent.putExtra(ViewStallActivity.EXTRA_STALL_ID, item.getId());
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

    private void refreshList(@Nullable Status statusFilter) {
        List<RequestItem> items = new ArrayList<>();

        for (FirestoreEvent e : isCurrentTab ? currentEvents : pastEvents) {
            if (matchesStatus(e.getStatus(), statusFilter)) items.add(e.toRequestItem());
        }

        for (FirestoreStall s : isCurrentTab ? currentStalls : pastStalls) {
            if (matchesStatus(s.getStatus(), statusFilter)) items.add(s.toRequestItem());
        }

        for (FirestorePRRequest pr : isCurrentTab ? currentPRs : pastPRs) {
            if (matchesStatus(pr.getStatus(), statusFilter)) items.add(pr.toRequestItem());
        }

        for (FirestoreVenueBooking b : isCurrentTab ? currentVenues : pastVenues) {
            if (matchesStatus(b.getStatus(), statusFilter)) items.add(b.toRequestItem());
        }

        adapter.updateData(items);

        boolean empty = items.isEmpty();
        tvEmpty.setVisibility(empty ? View.VISIBLE : View.GONE);
        recyclerView.setVisibility(empty ? View.GONE : View.VISIBLE);
        tvEmpty.setText(isCurrentTab ? R.string.empty_current : R.string.empty_past);
    }

    private boolean matchesStatus(@Nullable String status, @Nullable Status statusFilter) {
        return statusFilter == null || statusFilter.name().equalsIgnoreCase(status);
    }

    private void showError() {
        tvEmpty.setVisibility(View.VISIBLE);
        tvEmpty.setText("Failed to load requests.");
        recyclerView.setVisibility(View.GONE);
    }
}
