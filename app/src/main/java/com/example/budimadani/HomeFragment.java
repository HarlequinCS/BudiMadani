package com.example.budimadani;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;

import com.example.budimadani.databinding.FragmentHomeBinding;

import android.content.Context;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class HomeFragment extends Fragment {

    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    private FragmentHomeBinding binding;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        binding = FragmentHomeBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        binding.buttonOpenCalculator.setOnClickListener(v ->
                Navigation.findNavController(v).navigate(R.id.calculatorFragment));

        View programsHeader = view.findViewById(R.id.header_programs);
        if (programsHeader != null) {
            TextView sectionTitle = programsHeader.findViewById(R.id.section_title);
            TextView sectionSubtitle = programsHeader.findViewById(R.id.section_subtitle);
            if (sectionTitle != null) {
                sectionTitle.setText(R.string.landing_programs_title);
            }
            if (sectionSubtitle != null) {
                sectionSubtitle.setText(R.string.landing_programs_subtitle);
                sectionSubtitle.setVisibility(View.VISIBLE);
            }
        }

        fetchSubsidyHighlight();
    }

    private void fetchSubsidyHighlight() {
        if (getContext() != null && !NetworkUtils.isOnline(requireContext())) {
            return;
        }

        final Context appContext = requireContext().getApplicationContext();
        executor.execute(() -> {
            String highlight = null;
            try {
                FuelPrices prices = FuelPriceApi.fetchLatest();
                highlight = appContext.getString(R.string.landing_subsidy_highlight_live,
                        prices.getRon95Budi95());
            } catch (Exception ignored) {
                // Keep default static highlight from layout
            }

            final String text = highlight;
            if (text == null) {
                return;
            }
            View root = getView();
            if (root != null) {
                root.post(() -> {
                    if (binding != null) {
                        binding.textSubsidyHighlight.setText(text);
                    }
                });
            }
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        executor.shutdown();
    }
}
