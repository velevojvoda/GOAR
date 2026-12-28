package com.example.goar.ui.fragments.recipe;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.example.goar.R;
import com.example.goar.data.model.Allergen;
import com.example.goar.data.model.Origin;
import com.example.goar.data.model.PreparationType;
import com.example.goar.data.model.Recipe;
import com.example.goar.data.model.RecipeIngredient;
import com.example.goar.data.model.RecipeStep;
import com.example.goar.databinding.FragmentRecipeDetailBinding;
import com.example.goar.databinding.ItemRecipeIngredientBinding;
import com.example.goar.databinding.ItemRecipeStepBinding;

import android.content.Context;
import android.view.Menu;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.widget.Toast;

import androidx.core.view.MenuProvider;
import androidx.lifecycle.Lifecycle;
import androidx.navigation.fragment.NavHostFragment;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class RecipeDetailFragment extends Fragment {
    public static final String ARG_RECIPE_ID = "recipeId";

    private FragmentRecipeDetailBinding binding;
    private RecipeDetailViewModel viewModel;
    private Recipe currentRecipe;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentRecipeDetailBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        String recipeId = requireArguments().getString(ARG_RECIPE_ID);
        viewModel = new ViewModelProvider(this).get(RecipeDetailViewModel.class);
        setupMenu();
        viewModel.getRecipe(recipeId).observe(getViewLifecycleOwner(), this::showRecipe);
    }

    private void setupMenu() {
        requireActivity().addMenuProvider(new MenuProvider() {
            @Override
            public void onCreateMenu(@NonNull Menu menu, @NonNull MenuInflater menuInflater) {
                menuInflater.inflate(R.menu.recipe_detail_menu, menu);
            }

            @Override
            public void onPrepareMenu(@NonNull Menu menu) {
                boolean canDelete = currentRecipe != null && viewModel.isAuthor(currentRecipe);
                menu.findItem(R.id.action_delete_recipe).setVisible(canDelete);
            }

            @Override
            public boolean onMenuItemSelected(@NonNull MenuItem menuItem) {
                if (menuItem.getItemId() == R.id.action_delete_recipe) {
                    confirmDelete(currentRecipe);
                    return true;
                }
                return false;
            }
        }, getViewLifecycleOwner(), Lifecycle.State.RESUMED);
    }

    private void confirmDelete(Recipe recipe) {
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(getString(R.string.recipe_delete_title, recipe.getName()))
                .setMessage(R.string.recipe_delete_message)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.recipe_delete_confirm, (dialog, which) -> deleteRecipe(recipe))
                .show();
    }

    private void deleteRecipe(Recipe recipe) {
        // The result can arrive after this screen is closed
        Context appContext = requireContext().getApplicationContext();
        viewModel.delete(recipe)
                .addOnSuccessListener(unused ->
                        Toast.makeText(appContext, R.string.recipe_deleted, Toast.LENGTH_SHORT).show())
                .addOnFailureListener(e ->
                        Toast.makeText(appContext, R.string.recipe_delete_failed, Toast.LENGTH_LONG).show());
        NavHostFragment.findNavController(this).popBackStack();
    }

    private void showRecipe(@Nullable Recipe recipe) {
        currentRecipe = recipe;
        requireActivity().invalidateMenu();
        binding.progress.setVisibility(View.GONE);
        binding.textNotFound.setVisibility(recipe == null ? View.VISIBLE : View.GONE);
        binding.content.setVisibility(recipe == null ? View.GONE : View.VISIBLE);
        if (recipe == null) return;

        showBasicInfo(recipe);
        showAllergens(recipe.getAllergens());
        showIngredients(recipe.getIngredients());
        showSteps(recipe.getSteps());
        showSection(binding.titleOrigin, binding.textOrigin, originText(recipe.getOrigin()));
        showSection(binding.titleStory, binding.textStory, recipe.getStory());
    }

    private void showBasicInfo(Recipe recipe) {
        binding.textName.setText(recipe.getName());
        binding.textAuthor.setText(getString(R.string.recipe_author, recipe.getAuthor().getUsername()));
        binding.textTypes.setText(getString(R.string.recipe_types, nameOrDash(recipe.getMealType()),
                nameOrDash(recipe.getDishType()), nameOrDash(recipe.getDietType())));
        binding.textTimeServings.setText(getString(R.string.recipe_time_servings,
                recipe.getTotalTimeMinutes(), recipe.getServings()));
        if (recipe.getRatingCount() > 0) {
            binding.textRating.setText(getString(R.string.recipe_rating,
                    String.format(Locale.US, "%.1f", recipe.getAverageRating()), recipe.getRatingCount()));
        } else {
            binding.textRating.setText(R.string.recipe_no_ratings);
        }
    }

    private void showAllergens(List<Allergen> allergens) {
        List<String> names = new ArrayList<>();
        for (Allergen allergen : allergens) {
            names.add(allergen.getName());
        }
        binding.textAllergens.setText(names.isEmpty()
                ? getString(R.string.recipe_no_allergens)
                : getString(R.string.recipe_allergens, String.join(", ", names)));
    }

    private void showIngredients(List<RecipeIngredient> ingredients) {
        binding.containerIngredients.removeAllViews();
        for (RecipeIngredient item : ingredients) {
            ItemRecipeIngredientBinding row = ItemRecipeIngredientBinding.inflate(
                    getLayoutInflater(), binding.containerIngredients, true);
            row.textName.setText(item.getIngredient().getName());
            if (item.getIngredient().isBranded()) {
                row.textName.setTextColor(
                        ContextCompat.getColor(requireContext(), R.color.branded_ingredient));
            }
            row.textQuantity.setText(quantityText(item));
        }
    }

    private void showSteps(List<RecipeStep> steps) {
        binding.containerSteps.removeAllViews();
        int number = 1;
        for (RecipeStep step : steps) {
            ItemRecipeStepBinding row = ItemRecipeStepBinding.inflate(
                    getLayoutInflater(), binding.containerSteps, true);
            row.textTitle.setText(getString(R.string.recipe_step_title, number++, step.getTitle()));
            row.textInfo.setText(stepInfo(step));
            row.textDescription.setText(step.getDescription());
        }
    }

    private void showSection(TextView title, TextView content, @Nullable String text) {
        int visibility = text == null || text.isEmpty() ? View.GONE : View.VISIBLE;
        title.setVisibility(visibility);
        content.setVisibility(visibility);
        content.setText(text);
    }

    private String quantityText(RecipeIngredient item) {
        if (item.getQuantity() == null) return getString(R.string.recipe_to_taste);
        double quantity = item.getQuantity();
        String number = quantity == Math.floor(quantity)
                ? String.valueOf((long) quantity)
                : String.valueOf(quantity);
        return item.getUnit() != null ? number + " " + item.getUnit().getSymbol() : number;
    }

    private String stepInfo(RecipeStep step) {
        List<String> parts = new ArrayList<>();
        if (step.getPreparationType() != null) {
            parts.add(getString(preparationTypeName(step.getPreparationType())));
        }
        if (step.getDurationMinutes() != null) {
            parts.add(getString(R.string.recipe_minutes, step.getDurationMinutes()));
        }
        return String.join(" · ", parts);
    }

    @Nullable
    private String originText(@Nullable Origin origin) {
        if (origin == null) return null;
        List<String> parts = new ArrayList<>();
        for (String part : new String[]{origin.getCity(), origin.getRegion(), origin.getCountry()}) {
            if (part != null && !part.isEmpty()) parts.add(part);
        }
        return String.join(", ", parts);
    }

    private int preparationTypeName(PreparationType type) {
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

    private String nameOrDash(@Nullable Object type) {
        return type != null ? type.toString() : "-";
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}