package com.example.goar.ui.fragments.search;

import com.example.goar.data.model.Ingredient;
import com.example.goar.data.model.Recipe;

import java.util.List;

class SearchResult {
    private final Recipe recipe;
    private final List<Ingredient> missingIngredients;

    SearchResult(Recipe recipe, List<Ingredient> missingIngredients) {
        this.recipe = recipe;
        this.missingIngredients = missingIngredients;
    }

    Recipe getRecipe() { return recipe; }

    List<Ingredient> getMissingIngredients() { return missingIngredients; }
}
