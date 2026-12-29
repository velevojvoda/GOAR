package com.example.goar.ui.fragments.search;

import android.graphics.Rect;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.goar.R;
import com.example.goar.data.model.Allergen;
import com.example.goar.data.model.DietType;
import com.example.goar.data.model.DishType;
import com.example.goar.data.model.MealType;
import com.example.goar.data.model.PreparationType;
import com.example.goar.data.repository.MockData;
import com.example.goar.databinding.BottomSheetSearchFiltersBinding;
import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;

import java.util.Set;

public class SearchFilterSheet extends BottomSheetDialogFragment {
    static final String TAG = "search_filters";

    private BottomSheetSearchFiltersBinding binding;
    private SearchViewModel viewModel;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = BottomSheetSearchFiltersBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = SearchFragment.getSharedViewModel(requireParentFragment());

        String[] units = {getString(R.string.search_unit_minutes), getString(R.string.search_unit_hours)};
        binding.inputMinUnit.setSimpleItems(units);
        binding.inputMaxUnit.setSimpleItems(units);
        showFilter();
    }

    @Override
    public void onViewStateRestored(@Nullable Bundle savedInstanceState) {
        super.onViewStateRestored(savedInstanceState);
        AfterTextChanged watcher = new AfterTextChanged(text -> updateTime());
        binding.inputMinTime.addTextChangedListener(watcher);
        binding.inputMaxTime.addTextChangedListener(watcher);
        binding.inputMinUnit.addTextChangedListener(watcher);
        binding.inputMaxUnit.addTextChangedListener(watcher);

        binding.buttonClear.setOnClickListener(v -> {
            viewModel.clearFilter();
            showFilter();
        });
        binding.buttonShow.setOnClickListener(v -> {
            if (updateTime()) {
                dismiss();
            } else {
                showTimeError();
            }
        });
    }

    @Override
    public void onStart() {
        super.onStart();
        BottomSheetBehavior<?> behavior = ((BottomSheetDialog) requireDialog()).getBehavior();
        behavior.setSkipCollapsed(true);
        behavior.setState(BottomSheetBehavior.STATE_EXPANDED);
    }

    private void showFilter() {
        SearchFilter filter = viewModel.getFilter().getValue();
        clearChips();
        for (DishType type : MockData.getDishTypes()) {
            addChip(binding.chipsDish, type.getName(), type.getId(), filter.dishTypeIds);
        }
        for (DietType type : MockData.getDietTypes()) {
            addChip(binding.chipsDiet, type.getName(), type.getId(), filter.dietTypeIds);
        }
        for (MealType type : MockData.getMealTypes()) {
            addChip(binding.chipsMeal, type.getName(), type.getId(), filter.mealTypeIds);
        }
        for (PreparationType type : PreparationType.values()) {
            addChip(binding.chipsPreparation, getString(preparationName(type)), type, filter.preparationTypes);
        }
        for (Allergen allergen : MockData.getAllergens()) {
            addChip(binding.chipsAllergens, allergen.getName(), allergen.getId(), filter.excludedAllergenIds);
        }
        showTime(filter);
    }

    private void clearChips() {
        binding.chipsDish.removeAllViews();
        binding.chipsDiet.removeAllViews();
        binding.chipsMeal.removeAllViews();
        binding.chipsPreparation.removeAllViews();
        binding.chipsAllergens.removeAllViews();
    }

    private <T> void addChip(ChipGroup group, String name, T value, Set<T> selected) {
        Chip chip = (Chip) getLayoutInflater().inflate(R.layout.item_filter_chip, group, false);
        chip.setText(name);
        chip.setChecked(selected.contains(value));
        chip.setOnCheckedChangeListener((button, checked) -> {
            if (checked) {
                selected.add(value);
            } else {
                selected.remove(value);
            }
            viewModel.onFilterChanged();
        });
        group.addView(chip);
    }

    private void showTime(SearchFilter filter) {
        Integer min = filter.minMinutes;
        Integer max = filter.maxMinutes;
        binding.inputMinUnit.setText(unitFor(min), false);
        binding.inputMaxUnit.setText(unitFor(max), false);
        binding.inputMinTime.setText(valueFor(min));
        binding.inputMaxTime.setText(valueFor(max));
    }

    private boolean isWholeHours(Integer minutes) {
        return minutes != null && minutes % TimeLimit.MINUTES_IN_HOUR == 0;
    }

    private String unitFor(Integer minutes) {
        return getString(isWholeHours(minutes) ? R.string.search_unit_hours : R.string.search_unit_minutes);
    }

    private String valueFor(Integer minutes) {
        if (minutes == null) return "";
        return String.valueOf(isWholeHours(minutes) ? minutes / TimeLimit.MINUTES_IN_HOUR : minutes);
    }

    private boolean updateTime() {
        String minText = binding.inputMinTime.getText().toString();
        String maxText = binding.inputMaxTime.getText().toString();
        Integer min = TimeLimit.toMinutes(minText, isHours(binding.inputMinUnit.getText()));
        Integer max = TimeLimit.toMinutes(maxText, isHours(binding.inputMaxUnit.getText()));

        boolean minInvalid = min == null && !minText.isEmpty();
        boolean maxInvalid = max == null && !maxText.isEmpty();
        boolean wrongOrder = min != null && max != null && min > max;
        binding.layoutMinTime.setError(minInvalid ? getString(R.string.search_error_time) : null);
        binding.layoutMaxTime.setError(maxInvalid ? getString(R.string.search_error_time)
                : wrongOrder ? getString(R.string.search_error_time_order) : null);
        if (minInvalid || maxInvalid || wrongOrder) return false;

        SearchFilter filter = viewModel.getFilter().getValue();
        filter.minMinutes = min;
        filter.maxMinutes = max;
        viewModel.onFilterChanged();
        return true;
    }

    private void showTimeError() {
        View layout = binding.layoutMinTime.getError() != null
                ? binding.layoutMinTime
                : binding.layoutMaxTime;
        layout.post(() -> layout.requestRectangleOnScreen(
                new Rect(0, 0, layout.getWidth(), layout.getHeight())));
    }

    private boolean isHours(CharSequence unit) {
        return getString(R.string.search_unit_hours).contentEquals(unit);
    }

    private int preparationName(PreparationType type) {
        switch (type) {
            case BOILING: return R.string.prep_boiling;
            case BAKING: return R.string.prep_baking;
            case FRYING: return R.string.prep_frying;
            case BRAISING: return R.string.prep_braising;
            case GRILLING: return R.string.prep_grilling;
            case BREADING: return R.string.prep_breading;
            case STEAMING: return R.string.prep_steaming;
            case NO_HEAT: return R.string.prep_no_heat;
            default: return R.string.prep_other;
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
