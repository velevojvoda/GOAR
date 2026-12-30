package com.example.goar.ui.fragments.shopping;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.fragment.NavHostFragment;

import com.example.goar.R;
import com.example.goar.data.model.Ingredient;
import com.example.goar.data.model.Recipe;
import com.example.goar.data.model.RecipeIngredient;
import com.example.goar.data.model.ShoppingList;
import com.example.goar.databinding.FragmentAddToShoppingListBinding;
import com.example.goar.databinding.ItemRecipeIngredientSelectionBinding;
import com.google.android.material.checkbox.MaterialCheckBox;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class AddToShoppingListFragment extends Fragment {
    public static final String ARG_RECIPE_ID = "recipeId";

    private final Map<String, MaterialCheckBox> checkBoxes = new HashMap<>();
    private FragmentAddToShoppingListBinding binding;
    private AddToShoppingListViewModel viewModel;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentAddToShoppingListBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(this).get(AddToShoppingListViewModel.class);
        viewModel.setRecipeId(requireArguments().getString(ARG_RECIPE_ID));

        binding.buttonAll.setOnClickListener(v -> viewModel.selectAll());
        binding.buttonMissing.setOnClickListener(v -> viewModel.selectMissing());
        binding.buttonClear.setOnClickListener(v -> viewModel.clearSelection());
        binding.buttonAdd.setOnClickListener(v -> addToList());

        viewModel.getPantryItems().observe(getViewLifecycleOwner(), items ->
                binding.buttonMissing.setEnabled(true));
        viewModel.getRecipe().observe(getViewLifecycleOwner(), this::showRecipe);
        viewModel.getSelectedIds().observe(getViewLifecycleOwner(), this::showSelection);
        viewModel.getActiveLists().observe(getViewLifecycleOwner(), this::showLists);
    }

    private void showRecipe(Recipe recipe) {
        binding.textRecipe.setText(recipe.getName());
        if (textOf(binding.inputNewName.getText()).isEmpty()) {
            binding.inputNewName.setText(recipe.getName());
        }

        binding.containerIngredients.removeAllViews();
        checkBoxes.clear();
        for (RecipeIngredient item : recipe.getIngredients()) {
            addRow(item);
        }
        showSelection(viewModel.getSelectedIds().getValue());
    }

    private void addRow(RecipeIngredient item) {
        Ingredient ingredient = item.getIngredient();
        ItemRecipeIngredientSelectionBinding row = ItemRecipeIngredientSelectionBinding.inflate(
                getLayoutInflater(), binding.containerIngredients, true);
        row.checkIngredient.setText(ingredient.getName());
        if (ingredient.isBranded()) {
            row.checkIngredient.setTextColor(
                    ContextCompat.getColor(requireContext(), R.color.branded_ingredient));
        }
        row.checkIngredient.setSaveEnabled(false);
        row.checkIngredient.setOnCheckedChangeListener((button, checked) ->
                viewModel.setSelected(ingredient.getId(), checked));
        row.textQuantity.setText(quantityText(item));
        checkBoxes.put(ingredient.getId(), row.checkIngredient);
    }

    private void showSelection(Set<String> selectedIds) {
        for (Map.Entry<String, MaterialCheckBox> entry : checkBoxes.entrySet()) {
            entry.getValue().setChecked(selectedIds.contains(entry.getKey()));
        }
        binding.buttonAdd.setEnabled(!selectedIds.isEmpty());
        binding.buttonAdd.setText(getString(R.string.shopping_add_selected, selectedIds.size()));
    }

    private void showLists(List<ShoppingList> lists) {
        String[] names = new String[lists.size() + 1];
        int selected = lists.size();
        for (int i = 0; i < lists.size(); i++) {
            names[i] = lists.get(i).getName();
            if (lists.get(i).getId().equals(viewModel.getTargetListId())) selected = i;
        }
        names[lists.size()] = getString(R.string.shopping_create_new);

        binding.inputList.setSimpleItems(names);
        binding.inputList.setText(names[selected], false);
        binding.inputList.setOnItemClickListener((parent, view, position, id) -> {
            viewModel.setTargetListId(position < lists.size() ? lists.get(position).getId() : null);
            showNewNameField();
        });
        showNewNameField();
    }

    private void showNewNameField() {
        binding.layoutNewName.setVisibility(
                viewModel.getTargetListId() == null ? View.VISIBLE : View.GONE);
    }

    private void addToList() {
        String newName = textOf(binding.inputNewName.getText());
        if (viewModel.getTargetListId() == null && newName.trim().isEmpty()) {
            binding.layoutNewName.setError(getString(R.string.shopping_error_name));
            return;
        }
        String listName = viewModel.addToList(newName);
        if (listName == null) return;
        Toast.makeText(requireContext(), getString(R.string.shopping_added_to, listName),
                Toast.LENGTH_SHORT).show();
        NavHostFragment.findNavController(this).navigateUp();
    }

    private String quantityText(RecipeIngredient item) {
        Double quantity = item.getQuantity();
        if (quantity == null) return getString(R.string.recipe_to_taste);
        String number = quantity == Math.floor(quantity)
                ? String.valueOf(quantity.longValue())
                : String.valueOf(quantity);
        return item.getUnit() != null ? number + " " + item.getUnit().getSymbol() : number;
    }

    private String textOf(CharSequence text) {
        return text == null ? "" : text.toString();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        checkBoxes.clear();
        binding = null;
    }
}
