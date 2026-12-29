package com.example.goar.ui.fragments.search;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.example.goar.data.model.Ingredient;
import com.example.goar.data.model.IngredientCategory;
import com.example.goar.data.model.PantryItem;
import com.example.goar.data.model.Recipe;
import com.example.goar.data.repository.MockData;
import com.example.goar.data.repository.PantryRepository;
import com.example.goar.data.repository.RecipeRepository;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public class SearchViewModel extends ViewModel {
    private final LiveData<List<Recipe>> recipes = RecipeRepository.getInstance().getRecipes();
    private final LiveData<List<PantryItem>> pantryItems = PantryRepository.getInstance().getItems();

    private final MutableLiveData<SearchFilter> filter = new MutableLiveData<>(new SearchFilter());
    private final MutableLiveData<IngredientSource> source = new MutableLiveData<>(IngredientSource.MANUAL);
    private final MutableLiveData<Integer> maxMissing = new MutableLiveData<>(0);
    private final MutableLiveData<Boolean> ingredientSearchActive = new MutableLiveData<>(false);
    private final MutableLiveData<List<Ingredient>> visibleIngredients = new MutableLiveData<>();
    private final MediatorLiveData<Integer> availableCount = new MediatorLiveData<>();
    private final MediatorLiveData<List<SearchResult>> results = new MediatorLiveData<>();

    private final Set<String> selectedIngredientIds = new HashSet<>();
    private String query = "";
    private String ingredientQuery = "";
    private String ingredientCategoryId;

    public SearchViewModel() {
        results.addSource(recipes, loaded -> updateResults());
        results.addSource(pantryItems, items -> updateResults());
        availableCount.addSource(pantryItems, items -> updateAvailableCount());
        updateAvailableCount();
        updateVisibleIngredients();
    }

    public LiveData<List<SearchResult>> getResults() { return results; }

    public LiveData<SearchFilter> getFilter() { return filter; }

    public LiveData<List<PantryItem>> getPantryItems() { return pantryItems; }

    public LiveData<IngredientSource> getSource() { return source; }

    public LiveData<Integer> getMaxMissing() { return maxMissing; }

    public LiveData<Boolean> getIngredientSearchActive() { return ingredientSearchActive; }

    public LiveData<List<Ingredient>> getVisibleIngredients() { return visibleIngredients; }

    public LiveData<Integer> getAvailableCount() { return availableCount; }

    public Set<String> getSelectedIngredientIds() { return selectedIngredientIds; }

    public String getIngredientCategoryId() { return ingredientCategoryId; }

    public boolean isIngredientSearchActive() {
        return Boolean.TRUE.equals(ingredientSearchActive.getValue());
    }

    public void setQuery(String newQuery) {
        if (query.equals(newQuery)) return;
        query = newQuery;
        updateResults();
    }

    public void onFilterChanged() {
        filter.setValue(filter.getValue());
        updateResults();
    }

    public void clearFilter() {
        filter.setValue(new SearchFilter());
        updateResults();
    }

    public void setSource(IngredientSource newSource) {
        if (source.getValue() == newSource) return;
        source.setValue(newSource);
        updateAvailableCount();
        updateResults();
    }

    public void changeMaxMissing(int change) {
        maxMissing.setValue(Math.max(0, maxMissing.getValue() + change));
        updateResults();
    }

    public void setIngredientSearchActive(boolean active) {
        ingredientSearchActive.setValue(active);
        updateResults();
    }

    public void setIngredientSelected(String id, boolean selected) {
        if (selected) {
            selectedIngredientIds.add(id);
        } else {
            selectedIngredientIds.remove(id);
        }
        updateAvailableCount();
        updateResults();
    }

    public void setIngredientQuery(String newQuery) {
        ingredientQuery = newQuery.trim().toLowerCase(Locale.ROOT);
        updateVisibleIngredients();
    }

    public void setIngredientCategoryId(String id) {
        ingredientCategoryId = id;
        updateVisibleIngredients();
    }

    private void updateVisibleIngredients() {
        List<Ingredient> visible = new ArrayList<>();
        for (Ingredient ingredient : MockData.getIngredients()) {
            IngredientCategory category = ingredient.getCategory();
            boolean matchesCategory = ingredientCategoryId == null
                    || (category != null && ingredientCategoryId.equals(category.getId()));
            if (matchesCategory
                    && ingredient.getName().toLowerCase(Locale.ROOT).contains(ingredientQuery)) {
                visible.add(ingredient);
            }
        }
        visible.sort(Comparator.comparing(Ingredient::getName));
        visibleIngredients.setValue(visible);
    }

    private void updateAvailableCount() {
        availableCount.setValue(availableIds().size());
    }

    private Set<String> availableIds() {
        if (source.getValue() == IngredientSource.MANUAL) return selectedIngredientIds;
        Set<String> ids = new HashSet<>();
        List<PantryItem> items = pantryItems.getValue();
        if (items != null) {
            for (PantryItem item : items) {
                ids.add(item.getIngredient().getId());
            }
        }
        return ids;
    }

    private void updateResults() {
        List<Recipe> all = recipes.getValue();
        if (all == null) return;
        results.setValue(isIngredientSearchActive()
                ? RecipeSearch.searchByIngredients(all, query, filter.getValue(),
                        availableIds(), maxMissing.getValue())
                : RecipeSearch.search(all, query, filter.getValue()));
    }
}
