package com.softly.eventify.student;

import android.content.Intent;
import android.graphics.Typeface;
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

import com.google.firebase.firestore.ListenerRegistration;
import com.softly.eventify.R;
import com.softly.eventify.model.FirestoreStall;
import com.softly.eventify.service.FirestoreStallRepository;
import com.softly.eventify.student.adapter.StallAdapter;
import com.softly.eventify.student.dialog.StallDetailDialog;
import com.softly.eventify.student.model.StallItem;

import java.text.SimpleDateFormat;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * Student fragment showing approved campus stalls, filterable by today and upcoming.
 */
public class HappeningTodayFragment extends Fragment {

    private StallAdapter         adapter;
    private TextView             tabToday;
    private TextView             tabUpcoming;
    private boolean              showingUpcoming = false;
    private TextView             tvEmpty;
    private ListenerRegistration stallsListener;
    private final List<FirestoreStall> approvedStalls = new ArrayList<>();

    @Nullable @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.student_fragment_happening_today, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        // Today's date header
        String today = new SimpleDateFormat("EEEE, MMMM d, yyyy", Locale.getDefault())
                .format(new Date());
        ((TextView) view.findViewById(R.id.tvDate)).setText(today);

        tvEmpty    = view.findViewById(R.id.tvEmpty);
        tabToday   = view.findViewById(R.id.tabToday);
        tabUpcoming = view.findViewById(R.id.tabUpcoming);
        tabToday.setOnClickListener(v -> selectTab(false));
        tabUpcoming.setOnClickListener(v -> selectTab(true));

        // Stalls RecyclerView
        RecyclerView rv = view.findViewById(R.id.rvStalls);
        adapter = new StallAdapter(requireContext());
        adapter.setOnStallClickListener(stall ->
                StallDetailDialog.newInstance(stall)
                        .show(getChildFragmentManager(), "stallDetail"));
        rv.setLayoutManager(new LinearLayoutManager(requireContext()));
        rv.setAdapter(adapter);

        // Header buttons
        ImageButton btnBack = view.findViewById(R.id.btnBookmark);
        btnBack.setImageResource(R.drawable.ic_arrow_back);
        btnBack.setContentDescription("Back");
        btnBack.setColorFilter(getResources().getColor(R.color.primary_text_color, null));
        btnBack.setOnClickListener(v ->
                requireActivity().getSupportFragmentManager().popBackStack());
        ((TextView) view.findViewById(R.id.tvHeaderTitle)).setText("Stalls");
        view.findViewById(R.id.btnNotification).setOnClickListener(v ->
                startActivity(new Intent(requireContext(), NotificationsActivity.class)));

        // Subscribe to live stall data
        loadStalls();
    }

    private void loadStalls() {
        stallsListener = FirestoreStallRepository.getInstance()
                .listenToApprovedStalls(new FirestoreStallRepository.OnStallsLoadedCallback() {
                    @Override
                    public void onSuccess(List<FirestoreStall> stalls) {
                        if (getView() == null) return;

                        approvedStalls.clear();
                        approvedStalls.addAll(stalls);
                        approvedStalls.sort((a, b) -> Long.compare(a.getDateEpoch(), b.getDateEpoch()));
                        showSelectedTab();
                    }

                    @Override
                    public void onFailure(String message) {
                        if (tvEmpty != null) tvEmpty.setVisibility(View.VISIBLE);
                    }
                });
    }

    private void selectTab(boolean upcoming) {
        showingUpcoming = upcoming;
        if (tabToday == null || tabUpcoming == null) return;
        if (upcoming) {
            tabUpcoming.setBackgroundResource(R.drawable.bg_segment_selected);
            tabUpcoming.setTextColor(getResources().getColor(R.color.dark_text, null));
            tabUpcoming.setTypeface(null, Typeface.BOLD);
            tabToday.setBackground(null);
            tabToday.setTextColor(getResources().getColor(R.color.tertiary_text_color, null));
            tabToday.setTypeface(null, Typeface.NORMAL);
        } else {
            tabToday.setBackgroundResource(R.drawable.bg_segment_selected);
            tabToday.setTextColor(getResources().getColor(R.color.dark_text, null));
            tabToday.setTypeface(null, Typeface.BOLD);
            tabUpcoming.setBackground(null);
            tabUpcoming.setTextColor(getResources().getColor(R.color.tertiary_text_color, null));
            tabUpcoming.setTypeface(null, Typeface.NORMAL);
        }
        showSelectedTab();
    }

    private void showSelectedTab() {
        if (adapter == null) return;

        List<StallItem> items = new ArrayList<>();
        for (FirestoreStall stall : approvedStalls) {
            if (showingUpcoming ? isUpcomingStall(stall) : stall.isTodayStall()) {
                items.add(toStallItem(stall, showingUpcoming));
            }
        }

        adapter.setItems(items);
        if (tvEmpty != null) {
            tvEmpty.setText(showingUpcoming ? "No upcoming stalls found" : "No stalls happening today");
            tvEmpty.setVisibility(items.isEmpty() ? View.VISIBLE : View.GONE);
        }
    }

    private boolean isUpcomingStall(FirestoreStall stall) {
        if (stall.getDateEpoch() <= 0) return false;
        LocalDate stallDate = Instant.ofEpochMilli(stall.getDateEpoch())
                .atZone(ZoneId.systemDefault()).toLocalDate();
        return stallDate.isAfter(LocalDate.now(ZoneId.systemDefault()));
    }

    /** Maps a Firestore stall document to the lightweight StallItem used by StallAdapter. */
    private StallItem toStallItem(FirestoreStall stall, boolean includeDate) {
        String hours = stall.getFormattedHours();
        if (includeDate) {
            hours = stall.getFormattedDate() + " - " + hours;
        }

        return new StallItem(
                stall.getStallName()    != null ? stall.getStallName()    : "",
                stall.getDescription()  != null ? stall.getDescription()  : "",
                stall.getVenue()        != null ? stall.getVenue()        : "",
                hours
        );
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (stallsListener != null) {
            stallsListener.remove();
            stallsListener = null;
        }
    }
}
