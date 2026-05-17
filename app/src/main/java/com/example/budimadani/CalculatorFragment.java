package com.example.budimadani;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.budimadani.databinding.FragmentCalculatorBinding;
import com.google.android.material.button.MaterialButtonToggleGroup;
import com.google.android.material.snackbar.Snackbar;

import java.io.IOException;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;

public class CalculatorFragment extends Fragment {

    private static final String TAG = "CalculatorFragment";

    private static final double FALLBACK_RON95 = 2.05;
    private static final double FALLBACK_RON97 = 3.56;
    private static final double FALLBACK_DIESEL = 2.15;
    private static final double FALLBACK_BUDI95 = 2.00;

    private enum FuelType { RON95, RON97, DIESEL }
    private enum InputMode { LITERS, BUDGET }

    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final AtomicBoolean fetchInProgress = new AtomicBoolean(false);

    private FragmentCalculatorBinding binding;
    private FuelType selectedFuel = FuelType.RON95;
    private InputMode inputMode = InputMode.LITERS;

    private double priceRon95 = FALLBACK_RON95;
    private double priceRon97 = FALLBACK_RON97;
    private double priceDiesel = FALLBACK_DIESEL;
    private double subsidyRon95 = FALLBACK_BUDI95;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        binding = FragmentCalculatorBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        TextView headerTitle = view.findViewById(R.id.header_title);
        TextView headerSubtitle = view.findViewById(R.id.header_subtitle);
        if (headerTitle != null) {
            headerTitle.setText(R.string.calculator_title);
        }
        if (headerSubtitle != null) {
            headerSubtitle.setText(R.string.calculator_subtitle);
        }

        View inputHeader = view.findViewById(R.id.header_input);
        if (inputHeader != null) {
            TextView sectionTitle = inputHeader.findViewById(R.id.section_title);
            if (sectionTitle != null) {
                sectionTitle.setText(R.string.input_section_label);
            }
        }

        applyPricesToUi();

        binding.cardRon95.setOnClickListener(v -> selectFuel(FuelType.RON95));
        binding.cardRon97.setOnClickListener(v -> selectFuel(FuelType.RON97));
        binding.cardDiesel.setOnClickListener(v -> selectFuel(FuelType.DIESEL));

        TextWatcher watcher = new SimpleTextWatcher(this::recalculate);
        binding.inputLiters.addTextChangedListener(watcher);
        binding.inputBudget.addTextChangedListener(watcher);
        binding.inputPricePerLiter.addTextChangedListener(watcher);
        binding.switchBudiMadani.setOnCheckedChangeListener((btn, checked) -> recalculate());

        binding.toggleInputMode.addOnButtonCheckedListener(this::onInputModeChanged);

        binding.textPriceUpdated.setOnClickListener(v -> fetchLivePrices());

        setInputMode(InputMode.LITERS);
        selectFuel(FuelType.RON95);
        fetchLivePrices();
    }

    private void onInputModeChanged(
            @NonNull MaterialButtonToggleGroup group, int checkedId, boolean isChecked) {
        if (!isChecked) {
            return;
        }
        if (checkedId == R.id.button_mode_budget) {
            setInputMode(InputMode.BUDGET);
        } else {
            setInputMode(InputMode.LITERS);
        }
    }

    private void setInputMode(@NonNull InputMode mode) {
        inputMode = mode;
        boolean isBudget = mode == InputMode.BUDGET;
        binding.inputLayoutLiters.setVisibility(isBudget ? View.GONE : View.VISIBLE);
        binding.inputLayoutBudget.setVisibility(isBudget ? View.VISIBLE : View.GONE);
        binding.layoutBudgetResults.setVisibility(isBudget ? View.VISIBLE : View.GONE);
        binding.layoutLitersResults.setVisibility(isBudget ? View.GONE : View.VISIBLE);
        recalculate();
    }

    private void fetchLivePrices() {
        if (binding == null || !fetchInProgress.compareAndSet(false, true)) {
            return;
        }

        if (getContext() != null && !NetworkUtils.isOnline(requireContext())) {
            fetchInProgress.set(false);
            onPricesLoaded(null, new IOException(getString(R.string.fuel_prices_no_network)));
            return;
        }

        binding.progressPrices.setVisibility(View.VISIBLE);
        binding.textPriceUpdated.setText(R.string.fuel_prices_loading);

        executor.execute(() -> {
            FuelPrices latest = null;
            Exception error = null;
            try {
                latest = FuelPriceApi.fetchLatest();
            } catch (Exception e) {
                error = e;
                Log.e(TAG, "Failed to load fuel prices", e);
            }

            fetchInProgress.set(false);
            final FuelPrices result = latest;
            final Exception failure = error;
            postToUi(() -> onPricesLoaded(result, failure));
        });
    }

    private void postToUi(@NonNull Runnable action) {
        View root = getView();
        if (root != null) {
            root.post(action);
        }
    }

    private void onPricesLoaded(@Nullable FuelPrices latest, @Nullable Exception error) {
        if (binding == null) {
            return;
        }
        binding.progressPrices.setVisibility(View.GONE);

        if (latest != null) {
            priceRon95 = latest.getRon95();
            priceRon97 = latest.getRon97();
            priceDiesel = latest.getDiesel();
            subsidyRon95 = latest.getRon95Budi95();
            binding.textPriceUpdated.setText(
                    getString(R.string.fuel_prices_updated, latest.getDate()));
            applyPricesToUi();
            selectFuel(selectedFuel);
        } else {
            binding.textPriceUpdated.setText(R.string.fuel_prices_tap_retry);
            String message = error != null && error.getMessage() != null
                    ? getString(R.string.fuel_prices_error_detail, error.getMessage())
                    : getString(R.string.fuel_prices_error);
            Snackbar.make(binding.getRoot(), message, Snackbar.LENGTH_LONG)
                    .setAction(R.string.fuel_prices_retry, v -> fetchLivePrices())
                    .show();
        }
    }

    private void applyPricesToUi() {
        binding.priceRon95.setText(formatPrice(priceRon95));
        binding.priceRon97.setText(formatPrice(priceRon97));
        binding.priceDiesel.setText(formatPrice(priceDiesel));
    }

    private void selectFuel(FuelType fuel) {
        selectedFuel = fuel;
        binding.cardRon95.setBackgroundResource(
                fuel == FuelType.RON95 ? R.drawable.bg_fuel_card_selected : R.drawable.bg_fuel_card_default);
        binding.cardRon97.setBackgroundResource(
                fuel == FuelType.RON97 ? R.drawable.bg_fuel_card_selected : R.drawable.bg_fuel_card_default);
        binding.cardDiesel.setBackgroundResource(
                fuel == FuelType.DIESEL ? R.drawable.bg_fuel_card_selected : R.drawable.bg_fuel_card_default);

        double price;
        switch (fuel) {
            case RON97:
                price = priceRon97;
                break;
            case DIESEL:
                price = priceDiesel;
                break;
            case RON95:
            default:
                price = priceRon95;
                break;
        }
        binding.inputPricePerLiter.setText(formatPrice(price));
        recalculate();
    }

    private boolean isBudiApplicable(boolean eligible, double pricePerLiter) {
        return eligible
                && selectedFuel == FuelType.RON95
                && pricePerLiter > subsidyRon95
                && subsidyRon95 > 0;
    }

    private void recalculate() {
        if (binding == null) {
            return;
        }

        double pricePerLiter = parseDouble(binding.inputPricePerLiter.getText());
        boolean eligible = binding.switchBudiMadani.isChecked();
        boolean budiApplies = isBudiApplicable(eligible, pricePerLiter);

        if (inputMode == InputMode.BUDGET) {
            recalculateBudgetMode(pricePerLiter, budiApplies);
        } else {
            recalculateLitersMode(pricePerLiter, budiApplies);
        }
    }

    private void recalculateLitersMode(double pricePerLiter, boolean budiApplies) {
        double liters = parseDouble(binding.inputLiters.getText());
        double marketCost = liters * pricePerLiter;
        double totalToPay = budiApplies ? liters * subsidyRon95 : marketCost;
        double savings = Math.max(0, marketCost - totalToPay);

        binding.textTotalToPay.setText(formatRm(totalToPay));
        binding.textTotalSavings.setText(formatRm(savings));
        binding.textMarketCost.setText(formatRm(marketCost));
        binding.textLitersFilled.setText(formatLiters(liters));
    }

    private void recalculateBudgetMode(double pricePerLiter, boolean budiApplies) {
        double budget = parseDouble(binding.inputBudget.getText());

        if (budget <= 0 || pricePerLiter <= 0) {
            binding.textTotalToPay.setText(formatRm(0));
            binding.textTotalSavings.setText(formatRm(0));
            binding.textLitersMarket.setText(getString(R.string.summary_na));
            binding.textLitersBudi.setText(getString(R.string.summary_na));
            binding.textLitersExtra.setText(getString(R.string.summary_na));
            return;
        }

        double litersAtPump = budget / pricePerLiter;
        double litersWithBudi = budiApplies ? budget / subsidyRon95 : litersAtPump;
        double extraLiters = Math.max(0, litersWithBudi - litersAtPump);
        double savings = budiApplies ? (litersWithBudi * pricePerLiter) - budget : 0;

        binding.textTotalToPay.setText(formatRm(budget));
        binding.textTotalSavings.setText(formatRm(Math.max(0, savings)));
        binding.textLitersMarket.setText(formatLiters(litersAtPump));
        binding.textLitersBudi.setText(
                budiApplies ? formatLiters(litersWithBudi) : getString(R.string.summary_na));
        binding.textLitersExtra.setText(
                budiApplies ? formatExtraLiters(extraLiters) : getString(R.string.summary_na));
    }

    private static double parseDouble(@Nullable Editable text) {
        if (text == null || text.length() == 0) return 0;
        try {
            return Double.parseDouble(text.toString().trim());
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private String formatLiters(double liters) {
        return getString(R.string.summary_liters_unit, liters);
    }

    private String formatExtraLiters(double liters) {
        return String.format(Locale.US, "+%.2f L", liters);
    }

    private static String formatPrice(double value) {
        return String.format(Locale.US, "%.2f", value);
    }

    private static String formatRm(double value) {
        return String.format(Locale.US, "RM %.2f", value);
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

    private static final class SimpleTextWatcher implements TextWatcher {
        private final Runnable onChange;

        SimpleTextWatcher(Runnable onChange) {
            this.onChange = onChange;
        }

        @Override
        public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

        @Override
        public void onTextChanged(CharSequence s, int start, int before, int count) {
            onChange.run();
        }

        @Override
        public void afterTextChanged(Editable s) {}
    }
}
