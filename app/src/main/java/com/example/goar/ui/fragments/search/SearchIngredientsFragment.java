package com.example.goar.ui.fragments.search;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.fragment.NavHostFragment;

import com.example.goar.R;
import com.example.goar.data.model.IngredientCategory;
import com.example.goar.data.model.PantryItem;
import com.example.goar.data.repository.MockData;
import com.example.goar.databinding.FragmentSearchIngredientsBinding;
import com.example.goar.ui.adapters.IngredientSelectionAdapter;
import com.example.goar.ui.adapters.PantryAdapter;
import com.google.android.material.chip.Chip;

import java.util.List;

public class SearchIngredientsFragment extends Fragment {

    private FragmentSearchIngredientsBinding binding;
    private SearchViewModel viewModel;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentSearchIngredientsBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = SearchFragment.getSharedViewModel(this);

        setupSource();
        setupManualSelection();
        setupPantry();
        setupMaxMissing();
        setupButtons();
    }

    private void setupSource() {
        binding.toggleSource.check(viewModel.getSource().getValue() == IngredientSource.PANTRY
                ? R.id.button_pantry
                : R.id.button_manual);
        binding.toggleSource.addOnButtonCheckedListener((group, checkedId, checked) -> {
            if (checked) {
                viewModel.setSource(checkedId == R.id.button_pantry
                        ? IngredientSource.PANTRY
                        : IngredientSource.MANUAL);
            }
        });
        viewModel.getSource().observe(getViewLifecycleOwner(), source -> {
            boolean pantry = source == IngredientSource.PANTRY;
            binding.groupPantry.setVisibility(pantry ? View.VISIBLE : View.GONE);
            binding.groupManual.setVisibility(pantry ? View.GONE : View.VISIBLE);
        });
    }

    private void setupManualSelection() {
        IngredientSelectionAdapter adapter = new IngredientSelectionAdapter(
                viewModel.getSelectedIngredientIds(), viewModel::setIngredientSelected);
        binding.recyclerIngredients.setAdapter(adapter);
        binding.inputIngredient.addTextChangedListener(new AfterTextChanged(viewModel::setIngredientQuery));

        for (IngredientCategory category : MockData.getIngredientCategories()) {
            Chip chip = (Chip) getLayoutInflater().inflate(
                    R.layout.item_filter_chip, binding.chipsCategory, false);
            chip.setId(View.generateViewId());
            chip.setText(category.getName());
            chip.setTag(category.getId());
            chip.setChecked(category.getId().equals(viewModel.getIngredientCategoryId()));
            binding.chipsCategory.addView(chip);
        }
        binding.chipsCategory.setOnCheckedStateChangeListener((group, checkedIds) ->
                viewModel.setIngredientCategoryId(checkedIds.isEmpty()
                        ? null
                        : (String) group.findViewById(checkedIds.get(0)).getTag()));

        viewModel.getVisibleIngredients().observe(getViewLifecycleOwner(), ingredients -> {
            adapter.setIngredients(ingredients);
            binding.textNoIngredients.setVisibility(ingredients.isEmpty() ? View.VISIBLE : View.GONE);
        });
    }

    private void setupPantry() {
        PantryAdapter adapter = new PantryAdapter(null);
        binding.recyclerPantry.setAdapter(adapter);
        binding.buttonEditPantry.setOnClickListener(v ->
                NavHostFragment.findNavController(this).navigate(R.id.action_ingredients_to_pantry));
        viewModel.getPantryItems().observe(getViewLifecycleOwner(), items -> showPantry(adapter, items));
    }

    private void showPantry(PantryAdapter adapter, List<PantryItem> items) {
        adapter.setItems(items);
        binding.textPantryEmpty.setVisibility(items.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private void setupMaxMissing() {
        binding.buttonLess.setOnClickListener(v -> viewModel.changeMaxMissing(-1));
        binding.buttonMore.setOnClickListener(v -> viewModel.changeMaxMissing(1));
        viewModel.getMaxMissing().observe(getViewLifecycleOwner(), count -> {
            binding.textMaxMissing.setText(String.valueOf(count));
            binding.buttonLess.setEnabled(count > 0);
        });
    }

    private void setupButtons() {
        viewModel.getAvailableCount().observe(getViewLifecycleOwner(), count -> {
            binding.textSelectedCount.setText(getString(R.string.search_available_count, count));
            binding.buttonShow.setEnabled(count > 0);
        });
        binding.buttonTurnOff.setVisibility(viewModel.isIngredientSearchActive() ? View.VISIBLE : View.GONE);
        binding.buttonTurnOff.setOnClickListener(v -> close(false));
        binding.buttonShow.setOnClickListener(v -> close(true));
    }

    private void close(boolean active) {
        viewModel.setIngredientSearchActive(active);
        NavHostFragment.findNavController(this).navigateUp();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
