package com.softly.eventify.organiser;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.softly.eventify.R;

/**
 * Organiser dashboard hub with independent request sections.
 */
public class DashboardFragment extends Fragment {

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

        View bellBtn = view.findViewById(R.id.btnHeaderNotification);
        if (bellBtn != null) {
            bellBtn.setOnClickListener(v ->
                    startActivity(new Intent(requireContext(), OrganiserNotificationsActivity.class)));
        }

        view.findViewById(R.id.cardEvents).setOnClickListener(v ->
                openRequestSection(OrganiserRequestListActivity.TYPE_EVENTS));

        view.findViewById(R.id.cardStalls).setOnClickListener(v ->
                openRequestSection(OrganiserRequestListActivity.TYPE_STALLS));

        view.findViewById(R.id.cardPRRequests).setOnClickListener(v ->
                openRequestSection(OrganiserRequestListActivity.TYPE_PRS));

        view.findViewById(R.id.cardVenues).setOnClickListener(v ->
                openRequestSection(OrganiserRequestListActivity.TYPE_VENUES));
    }

    private void openRequestSection(String type) {
        Intent intent = new Intent(requireContext(), OrganiserRequestListActivity.class);
        intent.putExtra(OrganiserRequestListActivity.EXTRA_TYPE, type);
        startActivity(intent);
    }
}
