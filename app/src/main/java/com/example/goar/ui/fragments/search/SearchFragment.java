package com.example.goar.ui.fragments.search;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;

import com.example.goar.R;
import com.example.goar.data.model.Ingredient;
import com.example.goar.data.model.Recipe;
import com.example.goar.databinding.FragmentSearchBinding;
import com.example.goar.ui.adapters.RecipeCardAdapter;
import com.example.goar.ui.fragments.home.RecentRecipesTracker;
import com.example.goar.ui.fragments.recipe.RecipeDetailFragment;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class SearchFragment extends Fragment {

    private FragmentSearchBinding binding;
    private SearchViewModel viewModel;
    private RecipeCardAdapter adapter;

    static SearchViewModel getSharedViewModel(Fragment fragment) {
        NavController navController = NavHostFragment.findNavController(fragment);
        return new ViewModelProvider(navController.getBackStackEntry(R.id.nav_search))
                .get(SearchViewModel.class);
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentSearchBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = getSharedViewModel(this);

        adapter = new RecipeCardAdapter(this::openRecipe);
        binding.recyclerResults.setAdapter(adapter);
        binding.inputSearch.addTextChangedListener(new AfterTextChanged(viewModel::setQuery));
        binding.buttonFilters.setOnClickListener(v -> openFilters());
        binding.buttonIngredients.setOnClickListener(v ->
                NavHostFragment.findNavController(this).navigate(R.id.action_search_to_ingredients));

        viewModel.getResults().observe(getViewLifecycleOwner(), this::showResults);
        viewModel.getFilter().observe(getViewLifecycleOwner(), this::showFilterCount);
        viewModel.getIngredientSearchActive().observe(getViewLifecycleOwner(), active -> showIngredientSearch());
        viewModel.getAvailableCount().observe(getViewLifecycleOwner(), count -> showIngredientSearch());
    }

    private void openFilters() {
        if (getChildFragmentManager().findFragmentByTag(SearchFilterSheet.TAG) == null) {
            new SearchFilterSheet().show(getChildFragmentManager(), SearchFilterSheet.TAG);
        }
    }

    private void showFilterCount(SearchFilter filter) {
        int count = filter.activeCount();
        binding.buttonFilters.setText(count == 0
                ? getString(R.string.search_filters)
                : getString(R.string.search_filters_count, count));
    }

    private void showIngredientSearch() {
        if (!viewModel.isIngredientSearchActive()) {
            binding.textIngredientSearch.setVisibility(View.GONE);
            return;
        }
        Integer count = viewModel.getAvailableCount().getValue();
        int text = viewModel.getSource().getValue() == IngredientSource.PANTRY
                ? R.string.search_using_pantry
                : R.string.search_using_selected;
        binding.textIngredientSearch.setText(getString(text, count != null ? count : 0,
                viewModel.getMaxMissing().getValue()));
        binding.textIngredientSearch.setVisibility(View.VISIBLE);
    }

    private void showResults(List<SearchResult> results) {
        List<Recipe> recipes = new ArrayList<>();
        Map<String, String> notes = new HashMap<>();
        for (SearchResult result : results) {
            recipes.add(result.getRecipe());
            if (viewModel.isIngredientSearchActive()) {
                notes.put(result.getRecipe().getId(), noteFor(result.getMissingIngredients()));
            }
        }
        adapter.setRecipes(recipes, notes);
        binding.textEmpty.setVisibility(recipes.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private String noteFor(List<Ingredient> missing) {
        if (missing.isEmpty()) return getString(R.string.search_can_make);
        List<String> names = new ArrayList<>();
        for (Ingredient ingredient : missing) {
            names.add(ingredient.getName());
        }
        return getString(R.string.search_missing, missing.size(), String.join(", ", names));
    }

    private void openRecipe(Recipe recipe) {
        RecentRecipesTracker.markViewed(recipe.getId());
        Bundle args = new Bundle();
        args.putString(RecipeDetailFragment.ARG_RECIPE_ID, recipe.getId());
        NavHostFragment.findNavController(this).navigate(R.id.nav_recipe_detail, args);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
