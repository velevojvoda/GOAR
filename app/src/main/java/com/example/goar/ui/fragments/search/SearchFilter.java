package com.example.goar.ui.fragments.search;

import com.example.goar.data.model.Allergen;
import com.example.goar.data.model.PreparationType;
import com.example.goar.data.model.Recipe;
import com.example.goar.data.model.RecipeStep;

import java.util.HashSet;
import java.util.Set;

class SearchFilter {
    final Set<String> dishTypeIds = new HashSet<>();
    final Set<String> dietTypeIds = new HashSet<>();
    final Set<String> mealTypeIds = new HashSet<>();
    final Set<PreparationType> preparationTypes = new HashSet<>();
    final Set<String> excludedAllergenIds = new HashSet<>();
    Integer minMinutes;
    Integer maxMinutes;

    int activeCount() {
        int count = dishTypeIds.size() + dietTypeIds.size() + mealTypeIds.size()
                + preparationTypes.size() + excludedAllergenIds.size();
        return minMinutes != null || maxMinutes != null ? count + 1 : count;
    }

    boolean matches(Recipe recipe) {
        return matchesType(dishTypeIds, recipe.getDishType() != null ? recipe.getDishType().getId() : null)
                && matchesType(dietTypeIds, recipe.getDietType() != null ? recipe.getDietType().getId() : null)
                && matchesType(mealTypeIds, recipe.getMealType() != null ? recipe.getMealType().getId() : null)
                && matchesTime(recipe.getTotalTimeMinutes())
                && matchesPreparation(recipe)
                && hasNoExcludedAllergen(recipe);
    }

    private boolean matchesType(Set<String> selectedIds, String id) {
        return selectedIds.isEmpty() || selectedIds.contains(id);
    }

    private boolean matchesTime(int minutes) {
        return (minMinutes == null || minutes >= minMinutes)
                && (maxMinutes == null || minutes <= maxMinutes);
    }

    private boolean matchesPreparation(Recipe recipe) {
        if (preparationTypes.isEmpty()) return true;
        for (RecipeStep step : recipe.getSteps()) {
            if (preparationTypes.contains(step.getPreparationType())) return true;
        }
        return false;
    }

    private boolean hasNoExcludedAllergen(Recipe recipe) {
        for (Allergen allergen : recipe.getAllergens()) {
            if (excludedAllergenIds.contains(allergen.getId())) return false;
        }
        return true;
    }
}
