package com.example.goar.ui.fragments.search;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import com.example.goar.data.model.PreparationType;
import com.example.goar.data.model.Recipe;
import com.example.goar.data.repository.MockData;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class RecipeSearchTest {
    private final List<Recipe> recipes = MockData.getRecipes();
    private final SearchFilter filter = new SearchFilter();

    @Test
    public void nameSearchIgnoresCaseAndSpaces() {
        assertEquals(Arrays.asList("Pancakes", "Vegan pancakes"), search("  PANCAKE "));
        assertEquals(5, search("").size());
        assertEquals(Collections.emptyList(), search("sushi"));
    }

    @Test
    public void filtersCanBeCombined() {
        filter.dishTypeIds.add(MockData.PANCAKES.getId());
        filter.mealTypeIds.add(MockData.DESSERT.getId());
        assertEquals(Arrays.asList("Pancakes", "Vegan pancakes"), search(""));
        filter.dietTypeIds.add(MockData.VEGAN.getId());
        assertEquals(Collections.singletonList("Vegan pancakes"), search(""));
        filter.maxMinutes = 29;
        assertEquals(Collections.emptyList(), search(""));
        assertEquals(4, filter.activeCount());
    }

    @Test
    public void timeRangeIncludesBothLimits() {
        filter.minMinutes = 25;
        filter.maxMinutes = 30;
        assertEquals(Arrays.asList("Spaghetti al pomodoro", "Pancakes", "Vegan pancakes"), search(""));
    }

    @Test
    public void preparationTypeIsReadFromSteps() {
        filter.preparationTypes.add(PreparationType.FRYING);
        assertEquals(Collections.singletonList("Pancakes"), search(""));
    }

    @Test
    public void recipesWithExcludedAllergenAreHidden() {
        filter.excludedAllergenIds.add(MockData.GLUTEN.getId());
        assertEquals(Collections.singletonList("Grilled salmon"), search(""));
    }

    @Test
    public void ingredientSearchCountsMissingAndSkipsOptional() {
        Set<String> available = new HashSet<>(Arrays.asList(
                MockData.FLOUR.getId(), MockData.TOMATO.getId(), MockData.PASTA_INGREDIENT.getId()));

        List<SearchResult> now = RecipeSearch.searchByIngredients(recipes, "", filter, available, 0);
        assertEquals(Arrays.asList("Spaghetti al pomodoro", "Vegan pancakes"), names(now));

        List<SearchResult> two = RecipeSearch.searchByIngredients(recipes, "", filter, available, 2);
        assertEquals(Arrays.asList("Spaghetti al pomodoro", "Vegan pancakes", "Grilled salmon",
                "Homemade bread", "Pancakes"), names(two));
        assertEquals(Arrays.asList(MockData.MILK, MockData.EGG), two.get(3).getMissingIngredients());
    }

    @Test
    public void recipesWithoutIngredientsAreNotInIngredientSearch() {
        Recipe empty = new Recipe("9", "Croissant", MockData.ANA, MockData.BREAKFAST,
                MockData.PASTRY, MockData.NON_LENTEN, 4, 45);
        List<Recipe> single = Collections.singletonList(empty);
        assertEquals(1, RecipeSearch.search(single, "", filter).size());
        assertEquals(0, RecipeSearch.searchByIngredients(
                single, "", filter, Collections.emptySet(), 5).size());
    }

    @Test
    public void timeIsConvertedToMinutes() {
        assertEquals(Integer.valueOf(10), TimeLimit.toMinutes("10", false));
        assertEquals(Integer.valueOf(120), TimeLimit.toMinutes("2", true));
        assertEquals(Integer.valueOf(90), TimeLimit.toMinutes("1,5", true));
        assertNull(TimeLimit.toMinutes("0", false));
        assertNull(TimeLimit.toMinutes("", true));
        assertNull(TimeLimit.toMinutes(".", false));
    }

    private List<String> search(String query) {
        return names(RecipeSearch.search(recipes, query, filter));
    }

    private List<String> names(List<SearchResult> results) {
        List<String> names = new ArrayList<>();
        for (SearchResult result : results) {
            names.add(result.getRecipe().getName());
        }
        return names;
    }
}
