package com.example.goar.ui.fragments.recipe;

import android.content.Context;

import com.example.goar.R;
import com.example.goar.data.model.PreparationType;
import com.example.goar.data.model.RecipeStep;

import java.util.ArrayList;
import java.util.List;

final class RecipeStepText {

    private RecipeStepText() {
    }

    static String info(Context context, RecipeStep step) {
        List<String> parts = new ArrayList<>();
        if (step.getPreparationType() != null) {
            parts.add(context.getString(typeName(step.getPreparationType())));
        }
        if (step.getDurationMinutes() != null) {
            parts.add(context.getString(R.string.recipe_minutes, step.getDurationMinutes()));
        }
        return String.join(" · ", parts);
    }

    static int typeName(PreparationType type) {
        switch (type) {
            case BOILING: return R.string.prep_boiling;
            case BAKING: return R.string.prep_baking;
            case FRYING: return R.string.prep_frying;
            case BRAISING: return R.string.prep_braising;
            case GRILLING: return R.string.prep_grilling;
            case BREADING: return R.string.prep_breading;
            case STEAMING: return R.string.prep_steaming;
            case NO_HEAT: return R.string.prep_no_heat;
            default: return R.string.prep_other;
        }
    }
}