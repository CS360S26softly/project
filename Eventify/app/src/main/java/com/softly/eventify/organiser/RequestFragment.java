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
 * Organiser fragment providing navigation to create event requests and PR requests.
 */
public class    RequestFragment extends Fragment {

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.organiser_fragment_request, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        View bellBtn = view.findViewById(R.id.btnHeaderNotification);
        if (bellBtn != null) {
            bellBtn.setOnClickListener(v ->
                    startActivity(new Intent(requireContext(), OrganiserNotificationsActivity.class)));
        }

        view.findViewById(R.id.cardEventRequest).setOnClickListener(v ->
                startActivity(new Intent(requireContext(), CreateEventActivity.class)));

        view.findViewById(R.id.cardStallRequest).setOnClickListener(v ->
                startActivity(new Intent(requireContext(), CreateStallActivity.class)));

        view.findViewById(R.id.cardPrRequest).setOnClickListener(v ->
                startActivity(new Intent(requireContext(), CreatePRRequestActivity.class)));

        view.findViewById(R.id.cardVenueRequest).setOnClickListener(v ->
                startActivity(new Intent(requireContext(), CreateVenueBookingActivity.class)));
    }
}
