package com.example.goar.ui.fragments.recipe;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.Transformations;
import androidx.lifecycle.ViewModel;

import com.example.goar.data.model.Recipe;
import com.example.goar.data.model.User;
import com.example.goar.data.repository.RecipeRepository;
import com.example.goar.data.repository.SessionManager;
import com.google.android.gms.tasks.Task;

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

    public boolean isAuthor(Recipe recipe) {
        User user = SessionManager.getCurrentUser();
        return user != null && user.getId().equals(recipe.getAuthor().getId());
    }

    public Task<Void> delete(Recipe recipe) {
        return repository.delete(recipe);
    }
}