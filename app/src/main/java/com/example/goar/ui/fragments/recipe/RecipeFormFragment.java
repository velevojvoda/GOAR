package com.example.goar.ui.fragments.recipe;

import android.content.Context;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.fragment.NavHostFragment;
import androidx.core.content.ContextCompat;
import com.example.goar.R;
import com.example.goar.databinding.FragmentRecipeFormBinding;
import com.example.goar.ui.fragments.recipe.RecipeFormViewModel.Field;
import com.google.android.material.textfield.TextInputLayout;
import androidx.appcompat.app.ActionBar;
import androidx.appcompat.app.AppCompatActivity;
import com.example.goar.data.model.Origin;
import com.example.goar.data.model.Recipe;
import androidx.appcompat.app.AlertDialog;

import com.example.goar.data.model.PreparationType;
import com.example.goar.data.model.RecipeStep;
import com.example.goar.databinding.DialogRecipeStepBinding;
import com.example.goar.databinding.ItemRecipeFormStepBinding;
import com.example.goar.ui.fragments.recipe.RecipeFormViewModel.StepField;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import android.widget.ArrayAdapter;

import com.example.goar.data.model.Ingredient;
import com.example.goar.data.model.RecipeIngredient;
import com.example.goar.databinding.DialogRecipeIngredientBinding;
import com.example.goar.databinding.ItemRecipeFormIngredientBinding;
import com.example.goar.ui.fragments.recipe.RecipeFormViewModel.IngredientError;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;

public class RecipeFormFragment extends Fragment {

    private FragmentRecipeFormBinding binding;
    private RecipeFormViewModel viewModel;

    public static final String ARG_RECIPE_ID = "recipeId";

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentRecipeFormBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(this).get(RecipeFormViewModel.class);
        binding.buttonAddIngredient.setOnClickListener(v -> showIngredientDialog(null));
        viewModel.getIngredients().observe(getViewLifecycleOwner(), this::showIngredients);
        binding.buttonAddStep.setOnClickListener(v -> showStepDialog(null));
        binding.buttonSave.setOnClickListener(v -> save());
        viewModel.getSteps().observe(getViewLifecycleOwner(), this::showSteps);
        String recipeId = getArguments() != null ? getArguments().getString(ARG_RECIPE_ID) : null;
        if (recipeId != null) setupEditing(recipeId);
    }

    private void setupEditing(String recipeId) {
        ActionBar actionBar = ((AppCompatActivity) requireActivity()).getSupportActionBar();
        if (actionBar != null) actionBar.setTitle(R.string.recipe_edit);

        binding.buttonSave.setEnabled(viewModel.isEditing());
        viewModel.getRecipe(recipeId).observe(getViewLifecycleOwner(), recipe -> {
            if (viewModel.startEditing(recipe)) fillForm(recipe);
            binding.buttonSave.setEnabled(viewModel.isEditing());
        });
    }

    private void fillForm(Recipe recipe) {
        binding.inputName.setText(recipe.getName());
        binding.inputMealType.setText(nameOf(recipe.getMealType()), false);
        binding.inputDishType.setText(nameOf(recipe.getDishType()), false);
        binding.inputDietType.setText(nameOf(recipe.getDietType()), false);
        binding.inputServings.setText(String.valueOf(recipe.getServings()));
        binding.inputTotalTime.setText(String.valueOf(recipe.getTotalTimeMinutes()));
        binding.inputStory.setText(recipe.getStory());
        Origin origin = recipe.getOrigin();
        if (origin != null) {
            binding.inputCountry.setText(origin.getCountry());
            binding.inputRegion.setText(origin.getRegion());
            binding.inputCity.setText(origin.getCity());
        }
    }

    private String nameOf(@Nullable Object type) {
        return type != null ? type.toString() : "";
    }

    @Override
    public void onViewStateRestored(@Nullable Bundle savedInstanceState) {
        super.onViewStateRestored(savedInstanceState);
        binding.inputMealType.setSimpleItems(viewModel.getMealTypeNames());
        binding.inputDishType.setSimpleItems(viewModel.getDishTypeNames());
        binding.inputDietType.setSimpleItems(viewModel.getDietTypeNames());
    }

    private void showIngredients(List<RecipeIngredient> ingredients) {
        if (!ingredients.isEmpty()) binding.textIngredientsError.setVisibility(View.GONE);
        binding.containerIngredients.removeAllViews();
        for (int i = 0; i < ingredients.size(); i++) {
            int position = i;
            RecipeIngredient item = ingredients.get(i);
            ItemRecipeFormIngredientBinding row = ItemRecipeFormIngredientBinding.inflate(
                    getLayoutInflater(), binding.containerIngredients, true);
            row.textName.setText(item.getIngredient().getName());
            if (item.getIngredient().isBranded()) {
                row.textName.setTextColor(
                        ContextCompat.getColor(requireContext(), R.color.branded_ingredient));
            }
            row.textQuantity.setText(RecipeIngredientText.quantity(requireContext(), item));
            row.buttonDelete.setOnClickListener(v -> viewModel.deleteIngredient(position));
            row.getRoot().setOnClickListener(v -> showIngredientDialog(position));
        }

        List<String> allergens = viewModel.getAllergenNames();
        binding.textAllergens.setVisibility(allergens.isEmpty() ? View.GONE : View.VISIBLE);
        binding.textAllergens.setText(
                getString(R.string.recipe_allergens, String.join(", ", allergens)));
    }

    private void showIngredientDialog(@Nullable Integer position) {
        DialogRecipeIngredientBinding dialogBinding =
                DialogRecipeIngredientBinding.inflate(getLayoutInflater());
        dialogBinding.inputIngredient.setAdapter(new ArrayAdapter<>(requireContext(),
                android.R.layout.simple_list_item_1, viewModel.getIngredientNames()));
        dialogBinding.inputUnit.setSimpleItems(viewModel.getUnitSymbols());
        dialogBinding.inputIngredient.setOnItemClickListener((parent, v, index, id) -> {
            Ingredient selected = viewModel.findIngredient(textOf(dialogBinding.inputIngredient));
            if (selected == null) return;
            dialogBinding.inputUnit.setText(selected.getDefaultUnit().getSymbol(), false);
            showQuantityHint(dialogBinding, selected);
        });

        if (position != null) {
            RecipeIngredient item = viewModel.getIngredients().getValue().get(position);
            dialogBinding.inputIngredient.setText(item.getIngredient().getName(), false);
            if (item.getQuantity() != null) {
                dialogBinding.inputQuantity.setText(RecipeIngredientText.number(item.getQuantity()));
            }
            if (item.getUnit() != null) {
                dialogBinding.inputUnit.setText(item.getUnit().getSymbol(), false);
            }
            showQuantityHint(dialogBinding, item.getIngredient());
        }

        AlertDialog dialog = new MaterialAlertDialogBuilder(requireContext())
                .setTitle(position == null ? R.string.ingredient_add : R.string.ingredient_edit)
                .setView(dialogBinding.getRoot())
                .setCancelable(false)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.ingredient_save, null)
                .create();
        dialog.setOnShowListener(d -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            IngredientError error = viewModel.saveIngredient(position,
                    textOf(dialogBinding.inputIngredient),
                    textOf(dialogBinding.inputQuantity),
                    textOf(dialogBinding.inputUnit));
            if (error == null) {
                dialog.dismiss();
            } else {
                showIngredientError(dialogBinding, error);
            }
        }));
        dialog.show();
    }

    private void showQuantityHint(DialogRecipeIngredientBinding dialogBinding, Ingredient ingredient) {
        dialogBinding.layoutQuantity.setHint(getString(ingredient.isQuantityOptional()
                ? R.string.ingredient_quantity_optional
                : R.string.ingredient_quantity));
        dialogBinding.layoutIngredient.setError(null);
        dialogBinding.layoutQuantity.setError(null);
    }

    private void showIngredientError(DialogRecipeIngredientBinding dialogBinding, IngredientError error) {
        showError(dialogBinding.layoutIngredient, error != IngredientError.QUANTITY,
                error == IngredientError.DUPLICATE
                        ? R.string.ingredient_error_duplicate
                        : R.string.recipe_error_type);
        showError(dialogBinding.layoutQuantity, error == IngredientError.QUANTITY,
                R.string.recipe_error_number);
    }

    private void showSteps(List<RecipeStep> steps) {
        if (!steps.isEmpty()) binding.textStepsError.setVisibility(View.GONE);
        binding.containerSteps.removeAllViews();
        for (int i = 0; i < steps.size(); i++) {
            int position = i;
            RecipeStep step = steps.get(i);
            ItemRecipeFormStepBinding row = ItemRecipeFormStepBinding.inflate(
                    getLayoutInflater(), binding.containerSteps, true);
            row.textTitle.setText(getString(R.string.recipe_step_title, i + 1, step.getTitle()));
            row.textDescription.setText(step.getDescription());
            row.textInfo.setText(RecipeStepText.info(requireContext(), step));
            row.buttonUp.setVisibility(i > 0 ? View.VISIBLE : View.INVISIBLE);
            row.buttonDown.setVisibility(i < steps.size() - 1 ? View.VISIBLE : View.INVISIBLE);
            row.buttonUp.setOnClickListener(v -> viewModel.moveStep(position, position - 1));
            row.buttonDown.setOnClickListener(v -> viewModel.moveStep(position, position + 1));
            row.buttonDelete.setOnClickListener(v -> viewModel.deleteStep(position));
            row.getRoot().setOnClickListener(v -> showStepDialog(position));
        }
    }

    private void showStepDialog(@Nullable Integer position) {
        DialogRecipeStepBinding dialogBinding = DialogRecipeStepBinding.inflate(getLayoutInflater());
        dialogBinding.inputType.setSimpleItems(preparationTypeNames());
        dialogBinding.inputType.setOnItemClickListener((parent, v, index, id) ->
                showDurationHint(dialogBinding));

        if (position != null) {
            RecipeStep step = viewModel.getSteps().getValue().get(position);
            dialogBinding.inputTitle.setText(step.getTitle());
            dialogBinding.inputDescription.setText(step.getDescription());
            if (step.getPreparationType() != null) {
                dialogBinding.inputType.setText(
                        getString(RecipeStepText.typeName(step.getPreparationType())), false);
            }
            if (step.getDurationMinutes() != null) {
                dialogBinding.inputDuration.setText(String.valueOf(step.getDurationMinutes()));
            }
            showDurationHint(dialogBinding);
        }

        AlertDialog dialog = new MaterialAlertDialogBuilder(requireContext())
                .setTitle(position == null ? R.string.step_add : R.string.step_edit)
                .setView(dialogBinding.getRoot())
                .setCancelable(false)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.step_save, null)
                .create();
        dialog.setOnShowListener(d -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            Set<StepField> errors = viewModel.saveStep(position,
                    textOf(dialogBinding.inputTitle),
                    textOf(dialogBinding.inputDescription),
                    selectedType(dialogBinding),
                    textOf(dialogBinding.inputDuration));
            if (errors.isEmpty()) {
                dialog.dismiss();
            } else {
                showStepErrors(dialogBinding, errors);
            }
        }));
        dialog.show();
    }

    private void showStepErrors(DialogRecipeStepBinding dialogBinding, Set<StepField> errors) {
        showError(dialogBinding.layoutTitle, errors.contains(StepField.TITLE), R.string.step_error_title);
        showError(dialogBinding.layoutDescription, errors.contains(StepField.DESCRIPTION), R.string.step_error_description);
        showError(dialogBinding.layoutType, errors.contains(StepField.TYPE), R.string.recipe_error_type);
        showError(dialogBinding.layoutDuration, errors.contains(StepField.DURATION), R.string.recipe_error_number);
    }

    private void showDurationHint(DialogRecipeStepBinding dialogBinding) {
        PreparationType type = selectedType(dialogBinding);
        boolean optional = type != null && !viewModel.isDurationRequired(type);
        dialogBinding.layoutDuration.setHint(getString(
                optional ? R.string.step_duration_optional : R.string.step_duration));
        dialogBinding.layoutDuration.setError(null);
    }

    private String[] preparationTypeNames() {
        PreparationType[] types = PreparationType.values();
        String[] names = new String[types.length];
        for (int i = 0; i < types.length; i++) {
            names[i] = getString(RecipeStepText.typeName(types[i]));
        }
        return names;
    }

    @Nullable
    private PreparationType selectedType(DialogRecipeStepBinding dialogBinding) {
        String name = textOf(dialogBinding.inputType);
        for (PreparationType type : PreparationType.values()) {
            if (getString(RecipeStepText.typeName(type)).equals(name)) return type;
        }
        return null;
    }

    private void save() {
        RecipeFormInput input = readInput();
        Set<Field> errors = viewModel.validate(input);
        showErrors(errors);
        if (!errors.isEmpty()) return;

        if (viewModel.isEditing()) {
            confirmEdit(input);
        } else {
            saveRecipe(input);
        }
    }

    private void confirmEdit(RecipeFormInput input) {
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(getString(R.string.recipe_edit_title, input.name.trim()))
                .setMessage(R.string.recipe_edit_message)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.recipe_edit_confirm, (dialog, which) -> saveRecipe(input))
                .show();
    }

    private void saveRecipe(RecipeFormInput input) {
        Context appContext = requireContext().getApplicationContext();
        viewModel.save(input)
                .addOnSuccessListener(unused ->
                        Toast.makeText(appContext, R.string.recipe_saved, Toast.LENGTH_SHORT).show())
                .addOnFailureListener(e ->
                        Toast.makeText(appContext, R.string.recipe_save_failed, Toast.LENGTH_LONG).show());
        NavHostFragment.findNavController(this).popBackStack();
    }

    private RecipeFormInput readInput() {
        RecipeFormInput input = new RecipeFormInput();
        input.name = textOf(binding.inputName);
        input.mealType = textOf(binding.inputMealType);
        input.dishType = textOf(binding.inputDishType);
        input.dietType = textOf(binding.inputDietType);
        input.servings = textOf(binding.inputServings);
        input.totalTime = textOf(binding.inputTotalTime);
        input.country = textOf(binding.inputCountry);
        input.region = textOf(binding.inputRegion);
        input.city = textOf(binding.inputCity);
        input.story = textOf(binding.inputStory);
        return input;
    }

    private void showErrors(Set<Field> errors) {
        showError(binding.layoutName, errors.contains(Field.NAME), R.string.recipe_error_name);
        showError(binding.layoutMealType, errors.contains(Field.MEAL_TYPE), R.string.recipe_error_type);
        showError(binding.layoutDishType, errors.contains(Field.DISH_TYPE), R.string.recipe_error_type);
        showError(binding.layoutDietType, errors.contains(Field.DIET_TYPE), R.string.recipe_error_type);
        showError(binding.layoutServings, errors.contains(Field.SERVINGS), R.string.recipe_error_number);
        showError(binding.layoutTotalTime, errors.contains(Field.TOTAL_TIME), R.string.recipe_error_number);
        binding.textStepsError.setVisibility(errors.contains(Field.STEPS) ? View.VISIBLE : View.GONE);
        binding.textIngredientsError.setVisibility(
                errors.contains(Field.INGREDIENTS) ? View.VISIBLE : View.GONE);

        Set<Field> topErrors = EnumSet.range(Field.NAME, Field.TOTAL_TIME);
        topErrors.retainAll(errors);
        if (!topErrors.isEmpty()) {
            binding.getRoot().smoothScrollTo(0, 0);
        } else if (errors.contains(Field.INGREDIENTS)) {
            binding.getRoot().smoothScrollTo(0, binding.titleIngredients.getTop());
        }
    }

    private void showError(TextInputLayout layout, boolean invalid, int messageRes) {
        layout.setError(invalid ? getString(messageRes) : null);
    }

    private String textOf(TextView view) {
        return view.getText().toString();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}