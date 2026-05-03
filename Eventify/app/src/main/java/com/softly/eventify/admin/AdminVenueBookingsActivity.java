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
import com.softly.eventify.admin.adapter.AdminVenueBookingAdapter;
import com.softly.eventify.model.FirestoreVenueBooking;
import com.softly.eventify.service.FirestoreEventRepository;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Admin screen listing venue booking requests split into current and past requests.
 */
public class AdminVenueBookingsActivity extends AppCompatActivity {

    private TabLayout               tabLayout;
    private ChipGroup               chipGroupStatus;
    private RecyclerView            recyclerView;
    private TextView                tvEmpty;
    private AdminVenueBookingAdapter adapter;

    private final List<FirestoreVenueBooking> currentBookings = new ArrayList<>();
    private final List<FirestoreVenueBooking> pastBookings    = new ArrayList<>();

    private ListenerRegistration venueListener;
    private boolean updatingStatusChips = false;

    private final ActivityResultLauncher<Intent> detailLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(),
                    result -> { /* real-time listener handles refresh */ });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.admin_activity_venue_bookings);

        tabLayout    = findViewById(R.id.tabLayout);
        chipGroupStatus = findViewById(R.id.chipGroupStatus);
        recyclerView = findViewById(R.id.recyclerView);
        tvEmpty      = findViewById(R.id.tvEmpty);

        ((ImageButton) findViewById(R.id.btnBack)).setOnClickListener(v -> finish());

        adapter = new AdminVenueBookingAdapter();
        adapter.setOnItemClickListener(booking -> {
            Intent intent = new Intent(this, AdminVenueDetailActivity.class);
            intent.putExtra(AdminVenueDetailActivity.EXTRA_BOOKING_ID, booking.getId());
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

        loadVenueBookings();
    }

    private void loadVenueBookings() {
        String dept = com.softly.eventify.admin.AdminSession.getInstance().getDepartment();
        venueListener = FirestoreEventRepository.getInstance()
                .listenToAllVenueBookingsByDepartment(dept, new FirestoreEventRepository.OnVenueBookingsLoadedCallback() {
                    @Override
                    public void onSuccess(List<FirestoreVenueBooking> bookings) {
                        currentBookings.clear();
                        pastBookings.clear();
                        for (FirestoreVenueBooking b : bookings) {
                            if (isCurrentRequest(b)) currentBookings.add(b);
                            else                     pastBookings.add(b);
                        }
                        tabLayout.getTabAt(0).setText("Current Requests (" + currentBookings.size() + ")");
                        tabLayout.getTabAt(1).setText("Past Requests (" + pastBookings.size() + ")");
                        updateListForTab(tabLayout.getSelectedTabPosition());
                    }

                    @Override
                    public void onFailure(String message) {
                        tvEmpty.setText("Failed to load venue bookings: " + message);
                        tvEmpty.setVisibility(View.VISIBLE);
                        recyclerView.setVisibility(View.GONE);
                    }
                });
    }

    private void updateListForTab(int tabIndex) {
        List<FirestoreVenueBooking> source = tabIndex == 0 ? currentBookings : pastBookings;
        updateStatusChips(source);
        String statusFilter = selectedStatusFilter();
        List<FirestoreVenueBooking> list = new ArrayList<>();
        for (FirestoreVenueBooking booking : source) {
            if (statusFilter == null || statusFilter.equalsIgnoreCase(booking.getStatus())) {
                list.add(booking);
            }
        }
        adapter.setItems(list);
        tvEmpty.setVisibility(list.isEmpty() ? View.VISIBLE : View.GONE);
        recyclerView.setVisibility(list.isEmpty() ? View.GONE : View.VISIBLE);
        tvEmpty.setText(tabIndex == 0 ? "No current venue booking requests found." : "No past venue booking requests found.");
    }

    private void updateStatusChips(List<FirestoreVenueBooking> source) {
        Set<String> statuses = new HashSet<>();
        for (FirestoreVenueBooking booking : source) {
            statuses.add(normalizedStatus(booking.getStatus()));
        }

        updatingStatusChips = true;
        findViewById(R.id.chipAll).setVisibility(View.VISIBLE);
        setChipVisible(R.id.chipPending, statuses.contains("PENDING"));
        setChipVisible(R.id.chipApproved, statuses.contains("APPROVED"));
        setChipVisible(R.id.chipRejected, statuses.contains("REJECTED"));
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
        if (checkedId == R.id.chipCancelled) return "CANCELLED";
        return null;
    }

    private String normalizedStatus(String status) {
        return status != null && !status.isEmpty() ? status.toUpperCase() : "PENDING";
    }

    private boolean isCurrentRequest(FirestoreVenueBooking booking) {
        return !booking.isDatePassed();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (venueListener != null) venueListener.remove();
    }
}
