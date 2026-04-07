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
 * Organiser fragment providing navigation to create a new event request via CreateEventActivity.
 */
public class RequestFragment extends Fragment {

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

        view.findViewById(R.id.cardEventRequest).setOnClickListener(v ->
                startActivity(new Intent(requireContext(), CreateEventActivity.class)));

        // Stall and PR cards are visually disabled in the layout (alpha=0.45, clickable=false).
        // No click listeners attached — they will be wired up in a future release.
    }
}
