package com.softly.eventify.organiser;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.softly.eventify.R;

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

        view.findViewById(R.id.cardStallRequest).setOnClickListener(v ->
                Toast.makeText(requireContext(),
                        getString(R.string.coming_soon), Toast.LENGTH_SHORT).show());

        view.findViewById(R.id.cardPrRequest).setOnClickListener(v ->
                Toast.makeText(requireContext(),
                        getString(R.string.coming_soon), Toast.LENGTH_SHORT).show());
    }
}
