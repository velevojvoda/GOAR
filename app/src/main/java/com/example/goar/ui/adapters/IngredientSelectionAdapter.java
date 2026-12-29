package com.example.goar.ui.adapters;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.goar.R;
import com.example.goar.data.model.Ingredient;
import com.example.goar.databinding.ItemIngredientSelectionBinding;
import com.google.android.material.color.MaterialColors;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public class IngredientSelectionAdapter
        extends RecyclerView.Adapter<IngredientSelectionAdapter.IngredientViewHolder> {

    public interface OnSelectionChangeListener {
        void onSelectionChange(String ingredientId, boolean selected);
    }

    private final List<Ingredient> ingredients = new ArrayList<>();
    private final Set<String> selectedIds;
    private final OnSelectionChangeListener listener;

    public IngredientSelectionAdapter(Set<String> selectedIds, OnSelectionChangeListener listener) {
        this.selectedIds = selectedIds;
        this.listener = listener;
    }

    public void setIngredients(List<Ingredient> newIngredients) {
        ingredients.clear();
        ingredients.addAll(newIngredients);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public IngredientViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new IngredientViewHolder(ItemIngredientSelectionBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull IngredientViewHolder holder, int position) {
        holder.bind(ingredients.get(position));
    }

    @Override
    public int getItemCount() {
        return ingredients.size();
    }

    class IngredientViewHolder extends RecyclerView.ViewHolder {
        private final ItemIngredientSelectionBinding binding;

        IngredientViewHolder(ItemIngredientSelectionBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(Ingredient ingredient) {
            binding.checkIngredient.setOnCheckedChangeListener(null);
            binding.checkIngredient.setText(ingredient.getName());
            binding.checkIngredient.setTextColor(ingredient.isBranded()
                    ? ContextCompat.getColor(binding.getRoot().getContext(), R.color.branded_ingredient)
                    : MaterialColors.getColor(binding.checkIngredient,
                            com.google.android.material.R.attr.colorOnSurface));
            binding.checkIngredient.setChecked(selectedIds.contains(ingredient.getId()));
            binding.checkIngredient.setOnCheckedChangeListener((button, checked) ->
                    listener.onSelectionChange(ingredient.getId(), checked));
        }
    }
}
