package com.softly.eventify.student;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.chip.ChipGroup;
import com.google.android.material.textfield.TextInputEditText;
import com.softly.eventify.R;
import com.softly.eventify.model.enums.Category;
import com.softly.eventify.student.adapter.EventCardAdapter;
import com.softly.eventify.student.model.EventCardItem;

import java.util.ArrayList;
import java.util.List;

public class ExploreFragment extends Fragment {

    private EventCardAdapter adapter;
    private List<EventCardItem> allEvents;

    // Student's selected interests — passed in via newInstance()
    private List<Category> userInterests = new ArrayList<>();

    // Active filter: null = All, "interests" = Your Interests, else Category enum name
    private String activeFilter = null;
    private String searchQuery  = "";

    public static ExploreFragment newInstance(ArrayList<String> interestNames) {
        ExploreFragment f = new ExploreFragment();
        Bundle args = new Bundle();
        args.putStringArrayList(MainActivity.EXTRA_INTERESTS, interestNames);
        f.setArguments(args);
        return f;
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        allEvents = StudentEventRepository.getCardItems();

        if (getArguments() != null) {
            List<String> names = getArguments().getStringArrayList(MainActivity.EXTRA_INTERESTS);
            if (names != null) {
                for (String name : names) {
                    try { userInterests.add(Category.valueOf(name)); }
                    catch (IllegalArgumentException ignored) {}
                }
            }
        }
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.student_fragment_explore, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        // Today card — navigate to HappeningTodayFragment
        view.findViewById(R.id.cardToday).setOnClickListener(v ->
                ((MainActivity) requireActivity()).showHappeningToday());

        // RecyclerView
        RecyclerView rv = view.findViewById(R.id.rvEvents);
        adapter = new EventCardAdapter(requireContext());
        adapter.setOnEventClickListener(title -> {
            Intent intent = new Intent(requireContext(), EventDetailActivity.class);
            intent.putExtra(EventDetailActivity.EXTRA_EVENT_TITLE, title);
            startActivity(intent);
        });
        rv.setLayoutManager(new LinearLayoutManager(requireContext()));
        rv.setAdapter(adapter);

        // Search
        TextInputEditText etSearch = view.findViewById(R.id.etSearch);
        etSearch.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                searchQuery = s.toString().trim().toLowerCase();
                applyFilter();
            }
            @Override public void afterTextChanged(Editable s) {}
        });

        // Filter chips
        ChipGroup chipGroup = view.findViewById(R.id.chipGroupFilter);
        chipGroup.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.isEmpty()) return;
            int id = checkedIds.get(0);
            if      (id == R.id.chipAll)          activeFilter = null;
            else if (id == R.id.chipYourInterests) activeFilter = "interests";
            else if (id == R.id.chipTechnology)   activeFilter = Category.TECHNOLOGY.name();
            else if (id == R.id.chipArts)         activeFilter = Category.ARTS_AND_CULTURE.name();
            else if (id == R.id.chipCareer)       activeFilter = Category.CAREER_DEVELOPMENT.name();
            else if (id == R.id.chipSocialImpact) activeFilter = Category.SOCIAL_IMPACT.name();
            else if (id == R.id.chipBusiness)     activeFilter = Category.BUSINESS.name();
            else if (id == R.id.chipSports)       activeFilter = Category.SPORTS.name();
            else if (id == R.id.chipAcademic)     activeFilter = Category.ACADEMIC.name();
            applyFilter();
        });

        // Header buttons
        view.findViewById(R.id.btnBookmark).setOnClickListener(v ->
                ((MainActivity) requireActivity()).showLiked());
        view.findViewById(R.id.btnNotification).setOnClickListener(v ->
                startActivity(new Intent(requireContext(), NotificationsActivity.class)));

        applyFilter();
    }

    private void applyFilter() {
        List<EventCardItem> filtered = new ArrayList<>();
        for (EventCardItem item : allEvents) {
            // Category / interests filter
            boolean passesCategory;
            if (activeFilter == null) {
                passesCategory = true;
            } else if (activeFilter.equals("interests")) {
                passesCategory = userInterests.isEmpty() || userInterests.contains(item.category);
            } else {
                passesCategory = item.category.name().equals(activeFilter);
            }

            // Search query filter
            boolean passesSearch = searchQuery.isEmpty()
                    || item.title.toLowerCase().contains(searchQuery)
                    || item.organizer.toLowerCase().contains(searchQuery)
                    || item.venue.toLowerCase().contains(searchQuery);

            if (passesCategory && passesSearch) {
                filtered.add(item);
            }
        }
        adapter.setItems(filtered);
    }
}
