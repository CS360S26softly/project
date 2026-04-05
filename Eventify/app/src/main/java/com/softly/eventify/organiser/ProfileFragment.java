package com.softly.eventify.organiser;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.softly.eventify.R;

public class ProfileFragment extends Fragment {

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.organiser_fragment_profile, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        view.findViewById(R.id.tvChangePassword).setOnClickListener(v ->
                Toast.makeText(requireContext(),
                        "Change Password – coming soon", Toast.LENGTH_SHORT).show());

        view.findViewById(R.id.cardLogout).setOnClickListener(v ->
                Toast.makeText(requireContext(),
                        "Logged out", Toast.LENGTH_SHORT).show());
    }
}
