package com.example.goar.ui.fragments.shopping;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.example.goar.data.model.PantryItem;
import com.example.goar.data.model.Recipe;
import com.example.goar.data.model.RecipeIngredient;
import com.example.goar.data.model.ShoppingList;
import com.example.goar.data.model.ShoppingListItem;
import com.example.goar.data.repository.PantryRepository;
import com.example.goar.data.repository.RecipeRepository;
import com.example.goar.data.repository.ShoppingListRepository;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class AddToShoppingListViewModel extends ViewModel {
    private final RecipeRepository recipeRepository = RecipeRepository.getInstance();
    private final ShoppingListRepository shoppingRepository = ShoppingListRepository.getInstance();
    private final LiveData<List<PantryItem>> pantryItems = PantryRepository.getInstance().getItems();

    private final MutableLiveData<String> recipeId = new MutableLiveData<>();
    private final MediatorLiveData<Recipe> recipe = new MediatorLiveData<>();
    private final MediatorLiveData<List<ShoppingList>> activeLists = new MediatorLiveData<>();
    private final MutableLiveData<Set<String>> selectedIds = new MutableLiveData<>(new HashSet<>());

    private boolean targetChosen;
    private String targetListId;

    public AddToShoppingListViewModel() {
        recipe.addSource(recipeRepository.getRecipes(), recipes -> updateRecipe());
        recipe.addSource(recipeId, id -> updateRecipe());
        activeLists.addSource(shoppingRepository.getLists(), this::updateActiveLists);
    }

    public LiveData<Recipe> getRecipe() { return recipe; }

    public LiveData<List<ShoppingList>> getActiveLists() { return activeLists; }

    public LiveData<List<PantryItem>> getPantryItems() { return pantryItems; }

    public LiveData<Set<String>> getSelectedIds() { return selectedIds; }

    public String getTargetListId() { return targetListId; }

    public void setRecipeId(String id) {
        if (!id.equals(recipeId.getValue())) {
            recipeId.setValue(id);
        }
    }

    public void setTargetListId(String id) {
        targetChosen = true;
        targetListId = id;
    }

    public void setSelected(String ingredientId, boolean selected) {
        Set<String> ids = new HashSet<>(selectedIds.getValue());
        boolean changed = selected ? ids.add(ingredientId) : ids.remove(ingredientId);
        if (changed) {
            selectedIds.setValue(ids);
        }
    }

    public void selectAll() {
        selectedIds.setValue(allIngredientIds());
    }

    public void selectMissing() {
        Set<String> ids = allIngredientIds();
        List<PantryItem> items = pantryItems.getValue();
        if (items != null) {
            for (PantryItem item : items) {
                ids.remove(item.getIngredient().getId());
            }
        }
        selectedIds.setValue(ids);
    }

    public void clearSelection() {
        selectedIds.setValue(new HashSet<>());
    }

    public String addToList(String newListName) {
        List<ShoppingListItem> items = selectedItems();
        if (items.isEmpty()) return null;

        ShoppingList list = targetListId != null ? shoppingRepository.getListById(targetListId) : null;
        if (list == null) {
            list = new ShoppingList(null, newListName.trim(), LocalDateTime.now());
            shoppingRepository.add(list);
        }
        shoppingRepository.addItems(list.getId(), items);
        return list.getName();
    }

    private List<ShoppingListItem> selectedItems() {
        List<ShoppingListItem> items = new ArrayList<>();
        Recipe current = recipe.getValue();
        if (current == null) return items;
        for (RecipeIngredient item : current.getIngredients()) {
            if (selectedIds.getValue().contains(item.getIngredient().getId())) {
                items.add(new ShoppingListItem(null, item.getIngredient(),
                        item.getQuantity(), item.getUnit()));
            }
        }
        return items;
    }

    private Set<String> allIngredientIds() {
        Set<String> ids = new HashSet<>();
        Recipe current = recipe.getValue();
        if (current != null) {
            for (RecipeIngredient item : current.getIngredients()) {
                ids.add(item.getIngredient().getId());
            }
        }
        return ids;
    }

    private void updateRecipe() {
        Recipe loaded = recipeRepository.getRecipeById(recipeId.getValue());
        if (loaded != null) {
            recipe.setValue(loaded);
        }
    }

    private void updateActiveLists(List<ShoppingList> lists) {
        List<ShoppingList> active = new ArrayList<>();
        boolean targetExists = false;
        for (ShoppingList list : lists) {
            if (list.isArchived()) continue;
            active.add(list);
            if (list.getId().equals(targetListId)) targetExists = true;
        }
        if (!targetChosen || (targetListId != null && !targetExists)) {
            targetListId = active.isEmpty() ? null : active.get(0).getId();
        }
        activeLists.setValue(active);
    }
}
