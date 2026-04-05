package com.softly.eventify.organiser;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.softly.eventify.R;
import com.softly.eventify.view.BarChartView;

import java.util.Arrays;

public class AnalyticsFragment extends Fragment {

    // Mock data – replace with live data once backend is connected
    private static final Object[][] PERFORMANCE_DATA = {
            { "PsiFi",                   1500, 1500 },
            { "LSS",                      500,  500 },
            { "Startup Weekend Lahore",   150,  150 },
            { "Observatory Session",       25,   60 },
            { "NSTC Session",              50,  100 },
    };

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.organiser_fragment_analytics, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        setupBarChart(view);
        setupPerformanceList(view);
    }

    private void setupBarChart(View root) {
        BarChartView chart = root.findViewById(R.id.barChartView);
        chart.setData(Arrays.asList(
                new BarChartView.Entry("PsiFi",            1500),
                new BarChartView.Entry("LSS",               500),
                new BarChartView.Entry("Startup Weekend",   150),
                new BarChartView.Entry("Observatory Ses.",   25),
                new BarChartView.Entry("NSTC Session",       50)
        ));
    }

    private void setupPerformanceList(View root) {
        LinearLayout container = root.findViewById(R.id.eventPerformanceContainer);
        LayoutInflater inflater = LayoutInflater.from(requireContext());

        for (Object[] row : PERFORMANCE_DATA) {
            String name     = (String) row[0];
            int signups     = (int)    row[1];
            int capacity    = (int)    row[2];

            View item = inflater.inflate(R.layout.organiser_item_performance, container, false);

            ((TextView) item.findViewById(R.id.tvPerfEventName)).setText(name);
            ((TextView) item.findViewById(R.id.tvPerfCapacity))
                    .setText(signups + "/" + capacity);

            ProgressBar pb = item.findViewById(R.id.progressBar);
            pb.setMax(capacity);
            pb.setProgress(signups);

            container.addView(item);
        }
    }
}
