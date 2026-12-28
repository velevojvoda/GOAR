package com.example.goar.ui.fragments.recipe;

import android.content.Context;

import com.example.goar.R;
import com.example.goar.data.model.RecipeIngredient;

final class RecipeIngredientText {

    private RecipeIngredientText() {
    }

    static String quantity(Context context, RecipeIngredient item) {
        if (item.getQuantity() == null) return context.getString(R.string.recipe_to_taste);
        String number = number(item.getQuantity());
        return item.getUnit() != null ? number + " " + item.getUnit().getSymbol() : number;
    }

    static String number(double quantity) {
        return quantity == Math.floor(quantity)
                ? String.valueOf((long) quantity)
                : String.valueOf(quantity);
    }
}