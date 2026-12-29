package com.example.goar.ui.fragments.recipe;

import androidx.lifecycle.ViewModel;

import com.example.goar.data.model.DietType;
import com.example.goar.data.model.DishType;
import com.example.goar.data.model.MealType;
import com.example.goar.data.model.Origin;
import com.example.goar.data.model.Recipe;
import com.example.goar.data.repository.MockData;
import com.example.goar.data.repository.RecipeRepository;
import com.example.goar.data.repository.SessionManager;
import com.google.android.gms.tasks.Task;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.goar.data.model.PreparationType;
import com.example.goar.data.model.RecipeStep;
import com.example.goar.data.model.Allergen;
import com.example.goar.data.model.Ingredient;
import com.example.goar.data.model.MeasurementUnit;
import com.example.goar.data.model.RecipeIngredient;
import androidx.lifecycle.Transformations;
import com.example.goar.data.model.User;

import java.util.LinkedHashSet;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

public class RecipeFormViewModel extends ViewModel {

    public enum Field { NAME, MEAL_TYPE, DISH_TYPE, DIET_TYPE, SERVINGS, TOTAL_TIME, INGREDIENTS, STEPS }
    public enum StepField { TITLE, DESCRIPTION, TYPE, DURATION }
    public enum IngredientError { UNKNOWN, DUPLICATE, QUANTITY }
    private final List<MealType> mealTypes = MockData.getMealTypes();
    private final List<DishType> dishTypes = MockData.getDishTypes();
    private final List<DietType> dietTypes = MockData.getDietTypes();
    private final List<Ingredient> availableIngredients = MockData.getIngredients();
    private final MutableLiveData<List<RecipeIngredient>> ingredients = new MutableLiveData<>(new ArrayList<>());
    private final MutableLiveData<List<RecipeStep>> steps = new MutableLiveData<>(new ArrayList<>());

    private LiveData<Recipe> recipe;
    private Recipe original;

    public LiveData<Recipe> getRecipe(String recipeId) {
        if (recipe == null) {
            RecipeRepository repository = RecipeRepository.getInstance();
            recipe = Transformations.map(repository.getRecipes(),
                    recipes -> repository.getRecipeById(recipeId));
        }
        return recipe;
    }
    public boolean startEditing(Recipe recipe) {
        if (recipe == null || original != null) return false;
        original = recipe;
        ingredients.setValue(new ArrayList<>(recipe.getIngredients()));
        steps.setValue(new ArrayList<>(recipe.getSteps()));
        return true;
    }

    public boolean isEditing() {
        return original != null;
    }

    public String[] getMealTypeNames() {
        return namesOf(mealTypes);
    }

    public String[] getDishTypeNames() {
        return namesOf(dishTypes);
    }

    public String[] getDietTypeNames() {
        return namesOf(dietTypes);
    }

    Set<Field> validate(RecipeFormInput input) {
        Set<Field> errors = EnumSet.noneOf(Field.class);
        if (input.name.trim().isEmpty()) errors.add(Field.NAME);
        if (findByName(mealTypes, input.mealType) == null) errors.add(Field.MEAL_TYPE);
        if (findByName(dishTypes, input.dishType) == null) errors.add(Field.DISH_TYPE);
        if (findByName(dietTypes, input.dietType) == null) errors.add(Field.DIET_TYPE);
        if (toPositiveInt(input.servings) == null) errors.add(Field.SERVINGS);
        if (toPositiveInt(input.totalTime) == null) errors.add(Field.TOTAL_TIME);
        if (ingredients.getValue().isEmpty()) errors.add(Field.INGREDIENTS);
        if (steps.getValue().isEmpty()) errors.add(Field.STEPS);
        return errors;
    }

    Task<Void> save(RecipeFormInput input) {
        RecipeRepository repository = RecipeRepository.getInstance();
        Recipe recipe = createRecipe(input);
        return isEditing() ? repository.update(recipe) : repository.add(recipe);
    }

    Recipe createRecipe(RecipeFormInput input) {
        String id = isEditing() ? original.getId() : null;
        User author = isEditing() ? original.getAuthor() : SessionManager.getCurrentUser();
        Recipe recipe = new Recipe(id, input.name.trim(), author,
                findByName(mealTypes, input.mealType),
                findByName(dishTypes, input.dishType),
                findByName(dietTypes, input.dietType),
                toPositiveInt(input.servings), toPositiveInt(input.totalTime));
        recipe.setOrigin(createOrigin(input));
        recipe.setStory(emptyToNull(input.story));
        recipe.setIngredients(new ArrayList<>(ingredients.getValue()));
        recipe.setSteps(numberedSteps());
        if (isEditing()) {
            // Not in the form, but update() would clear them
            recipe.setMainImageUrl(original.getMainImageUrl());
            recipe.setAdditionalImageUrls(original.getAdditionalImageUrls());
            recipe.setVideoUrl(original.getVideoUrl());
            recipe.setModificationNote(original.getModificationNote());
        }
        return recipe;
    }

    public LiveData<List<RecipeIngredient>> getIngredients() {
        return ingredients;
    }

    public List<String> getAllergenNames() {
        Set<String> names = new LinkedHashSet<>();
        for (RecipeIngredient item : ingredients.getValue()) {
            for (Allergen allergen : item.getIngredient().getAllergens()) {
                names.add(allergen.getName());
            }
        }
        return new ArrayList<>(names);
    }

    public String[] getIngredientNames() {
        return namesOf(availableIngredients);
    }

    public String[] getUnitSymbols() {
        MeasurementUnit[] units = MeasurementUnit.values();
        String[] symbols = new String[units.length];
        for (int i = 0; i < units.length; i++) {
            symbols[i] = units[i].getSymbol();
        }
        return symbols;
    }

    public Ingredient findIngredient(String name) {
        for (Ingredient ingredient : availableIngredients) {
            if (ingredient.getName().equalsIgnoreCase(name.trim())) return ingredient;
        }
        return null;
    }
    public IngredientError saveIngredient(Integer position, String name,
                                          String quantityText, String unitSymbol) {
        Ingredient ingredient = findIngredient(name);
        if (ingredient == null) return IngredientError.UNKNOWN;

        List<RecipeIngredient> updated = new ArrayList<>(ingredients.getValue());
        for (int i = 0; i < updated.size(); i++) {
            boolean sameRow = position != null && position == i;
            if (!sameRow && updated.get(i).getIngredient().getId().equals(ingredient.getId())) {
                return IngredientError.DUPLICATE;
            }
        }

        Double quantity = toPositiveDouble(quantityText);
        boolean canBeEmpty = quantityText.trim().isEmpty() && ingredient.isQuantityOptional();
        if (quantity == null && !canBeEmpty) return IngredientError.QUANTITY;

        RecipeIngredient item = new RecipeIngredient(ingredient, quantity, findUnit(unitSymbol, ingredient));
        if (position == null) {
            updated.add(item);
        } else {
            updated.set(position, item);
        }
        ingredients.setValue(updated);
        return null;
    }

    public void deleteIngredient(int position) {
        List<RecipeIngredient> updated = new ArrayList<>(ingredients.getValue());
        updated.remove(position);
        ingredients.setValue(updated);
    }

    private MeasurementUnit findUnit(String symbol, Ingredient ingredient) {
        for (MeasurementUnit unit : MeasurementUnit.values()) {
            if (unit.getSymbol().equals(symbol)) return unit;
        }
        return ingredient.getDefaultUnit();
    }

    private Double toPositiveDouble(String text) {
        try {
            double number = Double.parseDouble(text.trim().replace(',', '.'));
            return number > 0 ? number : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    public LiveData<List<RecipeStep>> getSteps() {
        return steps;
    }

    public boolean isDurationRequired(PreparationType type) {
        return type != PreparationType.NO_HEAT && type != PreparationType.OTHER;
    }

    public Set<StepField> saveStep(Integer position, String title, String description,
                                   PreparationType type, String durationText) {
        Integer duration = toPositiveInt(durationText);
        boolean durationMissing = durationText.trim().isEmpty();

        Set<StepField> errors = EnumSet.noneOf(StepField.class);
        if (title.trim().isEmpty()) errors.add(StepField.TITLE);
        if (description.trim().isEmpty()) errors.add(StepField.DESCRIPTION);
        if (type == null) errors.add(StepField.TYPE);
        if (durationMissing) {
            if (type != null && isDurationRequired(type)) errors.add(StepField.DURATION);
        } else if (duration == null) {
            errors.add(StepField.DURATION);
        }
        if (!errors.isEmpty()) return errors;

        List<RecipeStep> updated = new ArrayList<>(steps.getValue());
        RecipeStep step = new RecipeStep(0, title.trim(), description.trim(), type, duration);
        if (position == null) {
            updated.add(step);
        } else {
            step.setImageUrls(updated.get(position).getImageUrls());
            updated.set(position, step);
        }
        steps.setValue(updated);
        return errors;
    }

    public void moveStep(int from, int to) {
        List<RecipeStep> updated = new ArrayList<>(steps.getValue());
        Collections.swap(updated, from, to);
        steps.setValue(updated);
    }

    public void deleteStep(int position) {
        List<RecipeStep> updated = new ArrayList<>(steps.getValue());
        updated.remove(position);
        steps.setValue(updated);
    }

    private List<RecipeStep> numberedSteps() {
        List<RecipeStep> result = new ArrayList<>(steps.getValue());
        for (int i = 0; i < result.size(); i++) {
            result.get(i).setOrder(i + 1);
        }
        return result;
    }

    private Origin createOrigin(RecipeFormInput input) {
        String country = emptyToNull(input.country);
        String region = emptyToNull(input.region);
        String city = emptyToNull(input.city);
        if (country == null && region == null && city == null) return null;
        return new Origin(country, region, city);
    }

    private String[] namesOf(List<?> types) {
        String[] names = new String[types.size()];
        for (int i = 0; i < names.length; i++) {
            names[i] = types.get(i).toString();
        }
        return names;
    }

    private <T> T findByName(List<T> types, String name) {
        for (T type : types) {
            if (type.toString().equals(name)) return type;
        }
        return null;
    }

    private Integer toPositiveInt(String text) {
        try {
            int number = Integer.parseInt(text.trim());
            return number > 0 ? number : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private String emptyToNull(String text) {
        return text.trim().isEmpty() ? null : text.trim();
    }
}