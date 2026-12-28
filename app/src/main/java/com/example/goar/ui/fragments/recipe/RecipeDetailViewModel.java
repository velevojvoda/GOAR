package com.example.goar.ui.fragments.recipe;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.Transformations;
import androidx.lifecycle.ViewModel;

import com.example.goar.data.model.Recipe;
import com.example.goar.data.repository.RecipeRepository;

public class RecipeDetailViewModel extends ViewModel {
    private final RecipeRepository repository = RecipeRepository.getInstance();
    private LiveData<Recipe> recipe;

    public LiveData<Recipe> getRecipe(String recipeId) {
        if (recipe == null) {
            recipe = Transformations.map(repository.getRecipes(),
                    recipes -> repository.getRecipeById(recipeId));
        }
        return recipe;
    }
}