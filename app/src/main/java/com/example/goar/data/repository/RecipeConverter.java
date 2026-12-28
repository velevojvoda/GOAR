package com.example.goar.data.repository;

import com.example.goar.data.model.Allergen;
import com.example.goar.data.model.DietType;
import com.example.goar.data.model.DishType;
import com.example.goar.data.model.Ingredient;
import com.example.goar.data.model.MealType;
import com.example.goar.data.model.MeasurementUnit;
import com.example.goar.data.model.Origin;
import com.example.goar.data.model.PreparationType;
import com.example.goar.data.model.Recipe;
import com.example.goar.data.model.RecipeIngredient;
import com.example.goar.data.model.RecipeStep;
import com.example.goar.data.model.User;
import com.google.firebase.Timestamp;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
final class RecipeConverter {

    private RecipeConverter() {
    }
    static Map<String, Object> toNewMap(Recipe recipe) {
        Map<String, Object> data = toEditableMap(recipe);
        data.put("authorId", recipe.getAuthor().getId());
        data.put("authorUsername", recipe.getAuthor().getUsername());
        data.put("authorRegion", recipe.getAuthorRegion());
        data.put("createdAt", toTimestamp(recipe.getCreatedAt()));
        data.put("averageRating", recipe.getAverageRating());
        data.put("ratingCount", recipe.getRatingCount());
        data.put("originalRecipeId", recipe.getOriginalRecipeId());
        data.put("originalRecipeName", recipe.getOriginalRecipeName());
        return data;
    }

    static Map<String, Object> toEditableMap(Recipe recipe) {
        Map<String, Object> data = new HashMap<>();
        data.put("name", recipe.getName());
        data.put("mealTypeId", recipe.getMealType() != null ? recipe.getMealType().getId() : null);
        data.put("dishTypeId", recipe.getDishType() != null ? recipe.getDishType().getId() : null);
        data.put("dietTypeId", recipe.getDietType() != null ? recipe.getDietType().getId() : null);
        data.put("servings", recipe.getServings());
        data.put("totalTimeMinutes", recipe.getTotalTimeMinutes());
        data.put("mainImageUrl", recipe.getMainImageUrl());
        data.put("additionalImageUrls", new ArrayList<>(recipe.getAdditionalImageUrls()));
        data.put("videoUrl", recipe.getVideoUrl());
        data.put("story", recipe.getStory());
        data.put("modificationNote", recipe.getModificationNote());
        data.put("origin", toMap(recipe.getOrigin()));

        List<Map<String, Object>> ingredients = new ArrayList<>();
        Set<String> ingredientIds = new LinkedHashSet<>();
        for (RecipeIngredient item : recipe.getIngredients()) {
            ingredients.add(toMap(item));
            ingredientIds.add(item.getIngredient().getId());
        }
        data.put("ingredients", ingredients);
        data.put("ingredientIds", new ArrayList<>(ingredientIds));

        List<String> allergenIds = new ArrayList<>();
        for (Allergen allergen : recipe.getAllergens()) {
            allergenIds.add(allergen.getId());
        }
        data.put("allergenIds", allergenIds);

        List<Map<String, Object>> steps = new ArrayList<>();
        Set<String> preparationTypes = new LinkedHashSet<>();
        for (RecipeStep step : recipe.getSteps()) {
            steps.add(toMap(step));
            if (step.getPreparationType() != null) {
                preparationTypes.add(step.getPreparationType().name());
            }
        }
        data.put("steps", steps);
        data.put("preparationTypes", new ArrayList<>(preparationTypes));
        return data;
    }

    static Recipe toRecipe(String id, Map<String, Object> data) {
        String region = (String) data.get("authorRegion");
        User author = new User((String) data.get("authorId"), (String) data.get("authorUsername"),
                null, region, null);

        Recipe recipe = new Recipe(id, (String) data.get("name"), author,
                findMealType((String) data.get("mealTypeId")),
                findDishType((String) data.get("dishTypeId")),
                findDietType((String) data.get("dietTypeId")),
                toInt(data.get("servings")), toInt(data.get("totalTimeMinutes")));
        recipe.setMainImageUrl((String) data.get("mainImageUrl"));
        recipe.setAdditionalImageUrls(toStrings(data.get("additionalImageUrls")));
        recipe.setVideoUrl((String) data.get("videoUrl"));
        recipe.setStory((String) data.get("story"));
        recipe.setOriginalRecipeId((String) data.get("originalRecipeId"));
        recipe.setOriginalRecipeName((String) data.get("originalRecipeName"));
        recipe.setModificationNote((String) data.get("modificationNote"));
        recipe.setRatingCount(toInt(data.get("ratingCount")));
        Number averageRating = (Number) data.get("averageRating");
        recipe.setAverageRating(averageRating != null ? averageRating.doubleValue() : 0);
        Timestamp createdAt = (Timestamp) data.get("createdAt");
        if (createdAt != null) {
            recipe.setCreatedAt(toLocalDateTime(createdAt));
        }

        Map<?, ?> origin = (Map<?, ?>) data.get("origin");
        if (origin != null) {
            recipe.setOrigin(new Origin((String) origin.get("country"),
                    (String) origin.get("region"), (String) origin.get("city")));
        }
        for (Object item : toList(data.get("ingredients"))) {
            recipe.getIngredients().add(toIngredient((Map<?, ?>) item));
        }
        for (Object item : toList(data.get("steps"))) {
            recipe.getSteps().add(toStep((Map<?, ?>) item));
        }
        recipe.getSteps().sort(Comparator.comparingInt(RecipeStep::getOrder));
        return recipe;
    }

    private static Map<String, Object> toMap(Origin origin) {
        if (origin == null) return null;
        Map<String, Object> data = new HashMap<>();
        data.put("country", origin.getCountry());
        data.put("region", origin.getRegion());
        data.put("city", origin.getCity());
        return data;
    }

    private static Map<String, Object> toMap(RecipeIngredient item) {
        Ingredient ingredient = item.getIngredient();
        Map<String, Object> data = new HashMap<>();
        data.put("ingredientId", ingredient.getId());
        data.put("ingredientName", ingredient.getName());
        data.put("type", ingredient.getType().name());
        data.put("quantity", item.getQuantity());
        data.put("unit", item.getUnit() != null ? item.getUnit().name() : null);
        return data;
    }

    private static Map<String, Object> toMap(RecipeStep step) {
        Map<String, Object> data = new HashMap<>();
        data.put("order", step.getOrder());
        data.put("title", step.getTitle());
        data.put("description", step.getDescription());
        data.put("imageUrls", new ArrayList<>(step.getImageUrls()));
        data.put("preparationType",
                step.getPreparationType() != null ? step.getPreparationType().name() : null);
        data.put("durationMinutes", step.getDurationMinutes());
        return data;
    }

    private static RecipeIngredient toIngredient(Map<?, ?> data) {
        Number quantity = (Number) data.get("quantity");
        MeasurementUnit unit = FirestoreConverter.toUnit((String) data.get("unit"));
        Ingredient ingredient = FirestoreConverter.toIngredient((String) data.get("ingredientId"),
                (String) data.get("ingredientName"), (String) data.get("type"), unit);
        return new RecipeIngredient(ingredient,
                quantity != null ? quantity.doubleValue() : null, unit);
    }

    private static RecipeStep toStep(Map<?, ?> data) {
        Number duration = (Number) data.get("durationMinutes");
        RecipeStep step = new RecipeStep(toInt(data.get("order")), (String) data.get("title"),
                (String) data.get("description"),
                toPreparationType((String) data.get("preparationType")),
                duration != null ? duration.intValue() : null);
        step.setImageUrls(toStrings(data.get("imageUrls")));
        return step;
    }

    private static PreparationType toPreparationType(String name) {
        for (PreparationType type : PreparationType.values()) {
            if (type.name().equals(name)) return type;
        }
        return null;
    }

    private static MealType findMealType(String id) {
        for (MealType type : MockData.getMealTypes()) {
            if (type.getId().equals(id)) return type;
        }
        return null;
    }

    private static DishType findDishType(String id) {
        for (DishType type : MockData.getDishTypes()) {
            if (type.getId().equals(id)) return type;
        }
        return null;
    }

    private static DietType findDietType(String id) {
        for (DietType type : MockData.getDietTypes()) {
            if (type.getId().equals(id)) return type;
        }
        return null;
    }

    private static int toInt(Object value) {
        return value instanceof Number ? ((Number) value).intValue() : 0;
    }

    private static List<?> toList(Object value) {
        return value instanceof List ? (List<?>) value : new ArrayList<>();
    }

    private static List<String> toStrings(Object value) {
        List<String> result = new ArrayList<>();
        for (Object item : toList(value)) {
            result.add((String) item);
        }
        return result;
    }

    private static Timestamp toTimestamp(LocalDateTime dateTime) {
        Instant instant = dateTime.atZone(ZoneId.systemDefault()).toInstant();
        return new Timestamp(instant.getEpochSecond(), instant.getNano());
    }

    private static LocalDateTime toLocalDateTime(Timestamp timestamp) {
        return LocalDateTime.ofInstant(
                Instant.ofEpochSecond(timestamp.getSeconds(), timestamp.getNanoseconds()),
                ZoneId.systemDefault());
    }
}