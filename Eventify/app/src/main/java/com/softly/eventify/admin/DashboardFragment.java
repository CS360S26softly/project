package com.softly.eventify.admin;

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
 * Admin dashboard fragment; provides a navigation entry point to event-request management.
 */
public class DashboardFragment extends Fragment {

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.admin_fragment_dashboard, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        view.findViewById(R.id.cardEvents).setOnClickListener(v ->
                startActivity(new Intent(requireContext(), AdminEventRequestsActivity.class)));

        view.findViewById(R.id.cardStalls).setOnClickListener(v ->
                startActivity(new Intent(requireContext(), AdminStallRequestsActivity.class)));

        view.findViewById(R.id.cardPRRequests).setOnClickListener(v ->
                startActivity(new Intent(requireContext(), AdminPRRequestsActivity.class)));

        view.findViewById(R.id.cardVenues).setOnClickListener(v ->
                startActivity(new Intent(requireContext(), AdminVenueBookingsActivity.class)));

        view.findViewById(R.id.cardCreateOrganiser).setOnClickListener(v ->
                new CreateOrganiserDialog()
                        .show(getChildFragmentManager(), "createOrganiser"));
    }
}
