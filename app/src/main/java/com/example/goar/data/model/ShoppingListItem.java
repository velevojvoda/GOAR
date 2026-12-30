package com.example.goar.data.model;

public class ShoppingListItem {
    private String id;
    private Ingredient ingredient;
    private Double quantity;
    private MeasurementUnit unit;
    private boolean purchased;

    public ShoppingListItem(String id, Ingredient ingredient, Double quantity, MeasurementUnit unit) {
        this.id = id;
        this.ingredient = ingredient;
        this.quantity = quantity;
        this.unit = unit;
    }

    boolean canMergeWith(ShoppingListItem other) {
        return ingredient.getId().equals(other.ingredient.getId())
                && (quantity == null || other.quantity == null || unit == other.unit);
    }

    void merge(ShoppingListItem other) {
        if (other.quantity == null) return;
        if (quantity == null) {
            quantity = other.quantity;
            unit = other.unit;
        } else {
            quantity = Math.round((quantity + other.quantity) * 1000) / 1000.0;
        }
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public Ingredient getIngredient() { return ingredient; }
    public void setIngredient(Ingredient ingredient) { this.ingredient = ingredient; }

    public Double getQuantity() { return quantity; }
    public void setQuantity(Double quantity) { this.quantity = quantity; }

    public MeasurementUnit getUnit() { return unit; }
    public void setUnit(MeasurementUnit unit) { this.unit = unit; }

    public boolean isPurchased() { return purchased; }
    public void setPurchased(boolean purchased) { this.purchased = purchased; }
}
