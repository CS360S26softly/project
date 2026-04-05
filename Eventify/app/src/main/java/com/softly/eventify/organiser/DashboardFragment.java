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
import com.softly.eventify.R;
import com.softly.eventify.organiser.adapter.RequestItemAdapter;
import com.softly.eventify.model.RequestItem;
import com.softly.eventify.model.RequestItem.Status;
import com.softly.eventify.model.RequestItem.Type;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

public class DashboardFragment extends Fragment {

    private RequestItemAdapter adapter;
    private TabLayout tabLayout;
    private View scrollChipsCurrent, scrollChipsPast;
    private ChipGroup chipGroupCurrent, chipGroupPast;
    private RecyclerView recyclerView;
    private TextView tvEmpty;

    private boolean isCurrentTab = true;

    // ── Mock data ───────────────────────────────────────────────────────────

    private final List<RequestItem> currentItems = Arrays.asList(
            new RequestItem(Type.EVENT, Status.APPROVED,
                    "Observatory Session", "Mar 15, 2026", "LUMS Observatory", 25, 60),
            new RequestItem(Type.STALL, Status.PENDING,
                    "LSS Registration Desk", "Mar 16, 2026", "SSE Entrance", 0, 100),
            new RequestItem(Type.EVENT, Status.PENDING,
                    "NSTC Session", "Mar 23, 2026", "SSE Seminar Hall", 0, 100)
    );

    private final List<RequestItem> pastItems = Arrays.asList(
            new RequestItem(Type.EVENT, Status.COMPLETED,
                    "PsiFi", "Dec 27, 2025", "LUMS Observatory", 150, 150),
            new RequestItem(Type.EVENT, Status.REJECTED,
                    "Flight Sim Workshop", "Jan 5, 2026", "Embedded Lab", 0, 100),
            new RequestItem(Type.STALL, Status.CANCELLED,
                    "SPADES Hoodie Sale", "Feb 13, 2026", "REDC Lawn", 0, 100)
    );

    // ── Lifecycle ────────────────────────────────────────────────────────────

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

        tabLayout         = view.findViewById(R.id.tabLayout);
        scrollChipsCurrent = view.findViewById(R.id.scrollChipsCurrent);
        scrollChipsPast   = view.findViewById(R.id.scrollChipsPast);
        chipGroupCurrent  = view.findViewById(R.id.chipGroupCurrent);
        chipGroupPast     = view.findViewById(R.id.chipGroupPast);
        recyclerView      = view.findViewById(R.id.recyclerView);
        tvEmpty           = view.findViewById(R.id.tvEmpty);

        setupRecyclerView();
        setupTabs();
        setupChips();

        // Initial render – current tab, no filter
        refreshList(null);
    }

    private void setupRecyclerView() {
        adapter = new RequestItemAdapter();
        recyclerView.setLayoutManager(new LinearLayoutManager(requireContext()));
        recyclerView.setAdapter(adapter);
        adapter.setOnItemClickListener(item -> {
            // Only navigate for EVENT type items
            if (item.getType() != RequestItem.Type.EVENT) return;
            Intent intent = new Intent(requireContext(), ViewEventActivity.class);
            intent.putExtra(ViewEventActivity.EXTRA_TITLE,    item.getTitle());
            intent.putExtra(ViewEventActivity.EXTRA_DATE,     item.getDate());
            intent.putExtra(ViewEventActivity.EXTRA_VENUE,    item.getVenue());
            intent.putExtra(ViewEventActivity.EXTRA_SIGNUPS,  item.getSignups());
            intent.putExtra(ViewEventActivity.EXTRA_CAPACITY, item.getCapacity());
            intent.putExtra(ViewEventActivity.EXTRA_STATUS,   item.getStatus().name());
            intent.putExtra(ViewEventActivity.EXTRA_TYPE,     item.getType().name());
            intent.putExtra(ViewEventActivity.EXTRA_CATEGORY, "Academic");
            // Pass rating for completed events (mock: 4.0 for PsiFi)
            float rating = item.getStatus() == RequestItem.Status.COMPLETED ? 4.0f : 0f;
            intent.putExtra(ViewEventActivity.EXTRA_RATING, rating);
            startActivity(intent);
        });
    }

    private void setupTabs() {
        tabLayout.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                isCurrentTab = tab.getPosition() == 0;
                scrollChipsCurrent.setVisibility(isCurrentTab ? View.VISIBLE : View.GONE);
                scrollChipsPast.setVisibility(isCurrentTab ? View.GONE : View.VISIBLE);
                // Reset to "All" for the newly active tab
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

    private void setupChips() {
        chipGroupCurrent.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.isEmpty()) return;
            int id = checkedIds.get(0);
            Status filter = null;
            if (id == R.id.chipApproved)       filter = Status.APPROVED;
            else if (id == R.id.chipPending)   filter = Status.PENDING;
            else if (id == R.id.chipRejectedCurrent) filter = Status.REJECTED;
            refreshList(filter);
        });

        chipGroupPast.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.isEmpty()) return;
            int id = checkedIds.get(0);
            Status filter = null;
            if (id == R.id.chipCompleted)      filter = Status.COMPLETED;
            else if (id == R.id.chipCancelled) filter = Status.CANCELLED;
            else if (id == R.id.chipRejectedPast) filter = Status.REJECTED;
            refreshList(filter);
        });
    }

    private void refreshList(@Nullable Status statusFilter) {
        List<RequestItem> source = isCurrentTab ? currentItems : pastItems;
        List<RequestItem> filtered = statusFilter == null
                ? source
                : source.stream()
                        .filter(i -> i.getStatus() == statusFilter)
                        .collect(Collectors.toList());

        adapter.updateData(filtered);

        boolean empty = filtered.isEmpty();
        tvEmpty.setVisibility(empty ? View.VISIBLE : View.GONE);
        recyclerView.setVisibility(empty ? View.GONE : View.VISIBLE);
        tvEmpty.setText(isCurrentTab
                ? R.string.empty_current
                : R.string.empty_past);
    }
}
