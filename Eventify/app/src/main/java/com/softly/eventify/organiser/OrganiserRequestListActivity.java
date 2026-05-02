package com.softly.eventify.organiser;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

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
import java.util.EnumSet;
import java.util.List;

/**
 * Per-section organiser request list.
 * Events, stalls, and venues use Current/Past tabs; PR requests use status chips.
 */
public class OrganiserRequestListActivity extends AppCompatActivity {

    public static final String EXTRA_TYPE = "extra_request_type";
    public static final String TYPE_EVENTS = "events";
    public static final String TYPE_STALLS = "stalls";
    public static final String TYPE_PRS = "prs";
    public static final String TYPE_VENUES = "venues";

    private String requestType;
    private TabLayout tabLayout;
    private View chipScroll;
    private ChipGroup chipGroupStatus;
    private RecyclerView recyclerView;
    private TextView tvTitle;
    private TextView tvEmpty;
    private RequestItemAdapter adapter;

    private final List<RequestItem> currentItems = new ArrayList<>();
    private final List<RequestItem> pastItems = new ArrayList<>();
    private final List<RequestItem> allItems = new ArrayList<>();

    private ListenerRegistration listener;
    private boolean hasLoadedOnce = false;
    private boolean updatingStatusChips = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.organiser_activity_request_list);

        requestType = getIntent().getStringExtra(EXTRA_TYPE);
        if (requestType == null) requestType = TYPE_EVENTS;

        tabLayout = findViewById(R.id.tabLayout);
        chipScroll = findViewById(R.id.scrollChips);
        chipGroupStatus = findViewById(R.id.chipGroupStatus);
        recyclerView = findViewById(R.id.recyclerView);
        tvTitle = findViewById(R.id.tvTitle);
        tvEmpty = findViewById(R.id.tvEmpty);

        ((ImageButton) findViewById(R.id.btnBack)).setOnClickListener(v -> finish());

        adapter = new RequestItemAdapter();
        adapter.setOnItemClickListener(this::openRequest);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(adapter);

        configureHeader();
        configureSelectors();
        loadRequests();
    }

    private void configureHeader() {
        tvTitle.setText(titleForType());
        boolean prMode = TYPE_PRS.equals(requestType);
        tabLayout.setVisibility(prMode ? View.GONE : View.VISIBLE);
        chipScroll.setVisibility(View.VISIBLE);
        if (prMode) {
            chipGroupStatus.check(R.id.chipAll);
        } else {
            chipGroupStatus.check(R.id.chipAll);
            if (tabLayout.getSelectedTabPosition() != 0 && tabLayout.getTabAt(0) != null) {
                tabLayout.selectTab(tabLayout.getTabAt(0));
            }
        }
    }

    private void configureSelectors() {
        tabLayout.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override public void onTabSelected(TabLayout.Tab tab) { refreshList(); }
            @Override public void onTabUnselected(TabLayout.Tab tab) {}
            @Override public void onTabReselected(TabLayout.Tab tab) {}
        });

        chipGroupStatus.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (!updatingStatusChips && !checkedIds.isEmpty()) refreshList();
        });
    }

    private void loadRequests() {
        String uid = OrganiserSession.getInstance().getUid();
        if (uid == null) {
            showEmpty("No organiser session found.");
            return;
        }

        if (TYPE_EVENTS.equals(requestType)) {
            listener = FirestoreEventRepository.getInstance().listenToOrganiserEvents(uid,
                    new FirestoreEventRepository.OnEventsLoadedCallback() {
                        @Override public void onSuccess(List<FirestoreEvent> events) {
                            hasLoadedOnce = true;
                            currentItems.clear();
                            pastItems.clear();
                            for (FirestoreEvent event : events) {
                                if (isCurrentDate(event.getDateEpoch())) currentItems.add(event.toRequestItem());
                                else pastItems.add(event.toRequestItem());
                            }
                            refreshList();
                        }

                        @Override public void onFailure(String message) {
                            showLoadFailure("Failed to load events.");
                        }
                    });
        } else if (TYPE_STALLS.equals(requestType)) {
            listener = FirestoreStallRepository.getInstance().listenToOrganiserStalls(uid,
                    new FirestoreStallRepository.OnStallsLoadedCallback() {
                        @Override public void onSuccess(List<FirestoreStall> stalls) {
                            hasLoadedOnce = true;
                            currentItems.clear();
                            pastItems.clear();
                            for (FirestoreStall stall : stalls) {
                                if (isCurrentDay(stall.getDateEpoch())) currentItems.add(stall.toRequestItem());
                                else pastItems.add(stall.toRequestItem());
                            }
                            refreshList();
                        }

                        @Override public void onFailure(String message) {
                            showLoadFailure("Failed to load stalls.");
                        }
                    });
        } else if (TYPE_PRS.equals(requestType)) {
            listener = FirestoreEventRepository.getInstance().listenToOrganiserPRRequests(uid,
                    new FirestoreEventRepository.OnPRRequestsLoadedCallback() {
                        @Override public void onSuccess(List<FirestorePRRequest> requests) {
                            hasLoadedOnce = true;
                            allItems.clear();
                            for (FirestorePRRequest request : requests) {
                                allItems.add(request.toRequestItem());
                            }
                            refreshList();
                        }

                        @Override public void onFailure(String message) {
                            showLoadFailure("Failed to load PR requests.");
                        }
                    });
        } else if (TYPE_VENUES.equals(requestType)) {
            listener = FirestoreEventRepository.getInstance().listenToOrganiserVenueBookings(uid,
                    new FirestoreEventRepository.OnVenueBookingsLoadedCallback() {
                        @Override public void onSuccess(List<FirestoreVenueBooking> bookings) {
                            hasLoadedOnce = true;
                            currentItems.clear();
                            pastItems.clear();
                            for (FirestoreVenueBooking booking : bookings) {
                                if (isCurrentDate(booking.getBookingDateEpoch())) currentItems.add(booking.toRequestItem());
                                else pastItems.add(booking.toRequestItem());
                            }
                            refreshList();
                        }

                        @Override public void onFailure(String message) {
                            showLoadFailure("Failed to load venue bookings.");
                        }
                    });
        }
    }

    private void refreshList() {
        List<RequestItem> source = TYPE_PRS.equals(requestType)
                ? allItems
                : (selectedTabPosition() == 0 ? currentItems : pastItems);

        updateStatusChips(source);

        Status statusFilter = selectedStatusFilter();
        List<RequestItem> filtered = new ArrayList<>();
        for (RequestItem item : source) {
            if (statusFilter == null || item.getStatus() == statusFilter) {
                filtered.add(item);
            }
        }

        adapter.updateData(filtered);
        boolean empty = filtered.isEmpty();
        tvEmpty.setVisibility(empty ? View.VISIBLE : View.GONE);
        recyclerView.setVisibility(empty ? View.GONE : View.VISIBLE);
        tvEmpty.setText(emptyText());
    }

    private void updateStatusChips(List<RequestItem> source) {
        EnumSet<Status> availableStatuses = EnumSet.noneOf(Status.class);
        for (RequestItem item : source) {
            if (item.getStatus() != null) {
                availableStatuses.add(item.getStatus());
            }
        }

        updatingStatusChips = true;

        findViewById(R.id.chipAll).setVisibility(View.VISIBLE);
        setChipVisible(R.id.chipPending, availableStatuses.contains(Status.PENDING));
        setChipVisible(R.id.chipApproved, availableStatuses.contains(Status.APPROVED));
        setChipVisible(R.id.chipRejected, availableStatuses.contains(Status.REJECTED));
        setChipVisible(R.id.chipCompleted, availableStatuses.contains(Status.COMPLETED));
        setChipVisible(R.id.chipCancelled, availableStatuses.contains(Status.CANCELLED));

        int checkedId = chipGroupStatus.getCheckedChipId();
        if (checkedId == View.NO_ID || findViewById(checkedId).getVisibility() != View.VISIBLE) {
            chipGroupStatus.check(R.id.chipAll);
        }

        updatingStatusChips = false;
    }

    private void setChipVisible(int chipId, boolean visible) {
        findViewById(chipId).setVisibility(visible ? View.VISIBLE : View.GONE);
    }

    @Nullable
    private Status selectedStatusFilter() {
        int checkedId = chipGroupStatus.getCheckedChipId();
        if (checkedId == R.id.chipApproved) return Status.APPROVED;
        if (checkedId == R.id.chipPending) return Status.PENDING;
        if (checkedId == R.id.chipRejected) return Status.REJECTED;
        if (checkedId == R.id.chipCompleted) return Status.COMPLETED;
        if (checkedId == R.id.chipCancelled) return Status.CANCELLED;
        return null;
    }

    private void openRequest(RequestItem item) {
        if (item.getId() == null) return;

        if (item.getType() == RequestItem.Type.EVENT) {
            Intent intent = new Intent(this, ViewEventActivity.class);
            intent.putExtra(ViewEventActivity.EXTRA_EVENT_ID, item.getId());
            startActivity(intent);
        } else if (item.getType() == RequestItem.Type.STALL) {
            Intent intent = new Intent(this, ViewStallActivity.class);
            intent.putExtra(ViewStallActivity.EXTRA_STALL_ID, item.getId());
            startActivity(intent);
        } else if (item.getType() == RequestItem.Type.PR) {
            if (item.getStatus() == Status.PENDING) {
                Intent intent = new Intent(this, CreatePRRequestActivity.class);
                intent.putExtra(CreatePRRequestActivity.EXTRA_PR_ID, item.getId());
                startActivity(intent);
            } else {
                Intent intent = new Intent(this, OrganiserPRDetailActivity.class);
                intent.putExtra(OrganiserPRDetailActivity.EXTRA_PR_ID, item.getId());
                startActivity(intent);
            }
        } else if (item.getType() == RequestItem.Type.VENUE) {
            if (item.getStatus() == Status.PENDING) {
                Intent intent = new Intent(this, CreateVenueBookingActivity.class);
                intent.putExtra(CreateVenueBookingActivity.EXTRA_BOOKING_ID, item.getId());
                startActivity(intent);
            } else {
                Intent intent = new Intent(this, OrganiserVenueDetailActivity.class);
                intent.putExtra(OrganiserVenueDetailActivity.EXTRA_BOOKING_ID, item.getId());
                startActivity(intent);
            }
        }
    }

    private boolean isCurrentDate(long epochMillis) {
        return epochMillis <= 0 || epochMillis >= System.currentTimeMillis();
    }

    private boolean isCurrentDay(long epochMillis) {
        if (epochMillis <= 0) return true;
        long endOfDay = epochMillis + (24L * 60L * 60L * 1000L);
        return endOfDay >= System.currentTimeMillis();
    }

    private String titleForType() {
        if (TYPE_STALLS.equals(requestType)) return "Stall Requests";
        if (TYPE_PRS.equals(requestType)) return "PR Requests";
        if (TYPE_VENUES.equals(requestType)) return "Venue Bookings";
        return "Event Requests";
    }

    private String emptyText() {
        if (TYPE_PRS.equals(requestType)) return "No PR requests found.";
        if (selectedTabPosition() == 0) return "No current requests found.";
        return "No past requests found.";
    }

    private int selectedTabPosition() {
        int position = tabLayout.getSelectedTabPosition();
        return position < 0 ? 0 : position;
    }

    private void showEmpty(String message) {
        tvEmpty.setText(message);
        tvEmpty.setVisibility(View.VISIBLE);
        recyclerView.setVisibility(View.GONE);
    }

    private void showLoadFailure(String message) {
        if (hasLoadedOnce || hasAnyItems()) {
            refreshList();
        } else {
            showEmpty(message);
        }
    }

    private boolean hasAnyItems() {
        return !currentItems.isEmpty() || !pastItems.isEmpty() || !allItems.isEmpty();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (listener != null) {
            listener.remove();
            listener = null;
        }
    }
}
