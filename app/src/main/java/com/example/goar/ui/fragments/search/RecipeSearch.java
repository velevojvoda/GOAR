package com.example.goar.ui.fragments.search;

import com.example.goar.data.model.Ingredient;
import com.example.goar.data.model.Recipe;
import com.example.goar.data.model.RecipeIngredient;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

final class RecipeSearch {

    private RecipeSearch() {
    }

    static List<SearchResult> search(List<Recipe> recipes, String query, SearchFilter filter) {
        List<SearchResult> results = new ArrayList<>();
        for (Recipe recipe : recipes) {
            if (matchesName(recipe, query) && filter.matches(recipe)) {
                results.add(new SearchResult(recipe, Collections.emptyList()));
            }
        }
        return results;
    }

    static List<SearchResult> searchByIngredients(List<Recipe> recipes, String query, SearchFilter filter,
                                                  Set<String> availableIds, int maxMissing) {
        List<SearchResult> results = new ArrayList<>();
        for (SearchResult result : search(recipes, query, filter)) {
            if (result.getRecipe().getIngredients().isEmpty()) continue;
            List<Ingredient> missing = findMissing(result.getRecipe(), availableIds);
            if (missing.size() <= maxMissing) {
                results.add(new SearchResult(result.getRecipe(), missing));
            }
        }
        results.sort(Comparator.comparingInt(result -> result.getMissingIngredients().size()));
        return results;
    }

    private static boolean matchesName(Recipe recipe, String query) {
        String text = query.trim().toLowerCase(Locale.ROOT);
        return text.isEmpty()
                || (recipe.getName() != null && recipe.getName().toLowerCase(Locale.ROOT).contains(text));
    }

    private static List<Ingredient> findMissing(Recipe recipe, Set<String> availableIds) {
        Map<String, Ingredient> missing = new LinkedHashMap<>();
        for (RecipeIngredient item : recipe.getIngredients()) {
            Ingredient ingredient = item.getIngredient();
            if (!ingredient.isQuantityOptional() && !availableIds.contains(ingredient.getId())) {
                missing.put(ingredient.getId(), ingredient);
            }
        }
        return new ArrayList<>(missing.values());
    }
}
