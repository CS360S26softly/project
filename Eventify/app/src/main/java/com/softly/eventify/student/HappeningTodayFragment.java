package com.softly.eventify.student;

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

import com.google.firebase.firestore.ListenerRegistration;
import com.softly.eventify.R;
import com.softly.eventify.model.FirestoreStall;
import com.softly.eventify.service.FirestoreStallRepository;
import com.softly.eventify.student.adapter.StallAdapter;
import com.softly.eventify.student.dialog.StallDetailDialog;
import com.softly.eventify.student.model.StallItem;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * Student fragment showing approved stalls happening today, sourced from Firestore.
 */
public class HappeningTodayFragment extends Fragment {

    private StallAdapter         adapter;
    private TextView             tvEmpty;
    private ListenerRegistration stallsListener;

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

        tvEmpty = view.findViewById(R.id.tvEmpty);

        // Stalls RecyclerView
        RecyclerView rv = view.findViewById(R.id.rvStalls);
        adapter = new StallAdapter(requireContext());
        adapter.setOnStallClickListener(stall ->
                StallDetailDialog.newInstance(stall)
                        .show(getChildFragmentManager(), "stallDetail"));
        rv.setLayoutManager(new LinearLayoutManager(requireContext()));
        rv.setAdapter(adapter);

        // Header buttons
        view.findViewById(R.id.btnBookmark).setOnClickListener(v ->
                ((MainActivity) requireActivity()).showLiked());
        view.findViewById(R.id.btnNotification).setOnClickListener(v ->
                startActivity(new Intent(requireContext(), NotificationsActivity.class)));

        // Subscribe to live stall data
        loadTodayStalls();
    }

    private void loadTodayStalls() {
        stallsListener = FirestoreStallRepository.getInstance()
                .listenToApprovedStalls(new FirestoreStallRepository.OnStallsLoadedCallback() {
                    @Override
                    public void onSuccess(List<FirestoreStall> stalls) {
                        if (getView() == null) return;

                        // Filter to today's stalls client-side
                        List<StallItem> items = new ArrayList<>();
                        for (FirestoreStall stall : stalls) {
                            if (stall.isTodayStall()) {
                                items.add(toStallItem(stall));
                            }
                        }

                        adapter.setItems(items);
                        if (tvEmpty != null) {
                            tvEmpty.setVisibility(items.isEmpty() ? View.VISIBLE : View.GONE);
                        }
                    }

                    @Override
                    public void onFailure(String message) {
                        if (tvEmpty != null) tvEmpty.setVisibility(View.VISIBLE);
                    }
                });
    }

    /** Maps a Firestore stall document to the lightweight StallItem used by StallAdapter. */
    private StallItem toStallItem(FirestoreStall stall) {
        String orgName = stall.getOrganizationName();
        if (orgName == null || orgName.isEmpty()) orgName = stall.getOrganiserName();
        if (orgName == null) orgName = "";

        return new StallItem(
                stall.getStallName()    != null ? stall.getStallName()    : "",
                orgName,
                stall.getDescription()  != null ? stall.getDescription()  : "",
                stall.getVenue()        != null ? stall.getVenue()        : "",
                stall.getFormattedHours()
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
