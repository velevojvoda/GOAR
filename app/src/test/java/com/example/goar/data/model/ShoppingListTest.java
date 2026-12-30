package com.example.goar.data.model;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import com.example.goar.data.repository.MockData;

import org.junit.Test;

import java.time.LocalDateTime;

public class ShoppingListTest {
    private final ShoppingList list = new ShoppingList("1", "Test", LocalDateTime.now());

    @Test
    public void sameIngredientAndUnitIsSummed() {
        list.addOrIncrease(item(MockData.FLOUR, 0.1, MeasurementUnit.KILOGRAM));
        list.addOrIncrease(item(MockData.FLOUR, 0.2, MeasurementUnit.KILOGRAM));
        assertEquals(1, list.getItems().size());
        assertEquals(Double.valueOf(0.3), list.getItems().get(0).getQuantity());
    }

    @Test
    public void differentUnitOrIngredientIsAddedSeparately() {
        list.addOrIncrease(item(MockData.MILK, 250.0, MeasurementUnit.MILLILITER));
        list.addOrIncrease(item(MockData.MILK, 1.0, MeasurementUnit.LITER));
        list.addOrIncrease(item(MockData.EGG, 2.0, MeasurementUnit.PIECE));
        assertEquals(3, list.getItems().size());
    }

    @Test
    public void purchasedItemIsNotChanged() {
        ShoppingListItem purchased = item(MockData.EGG, 3.0, MeasurementUnit.PIECE);
        purchased.setPurchased(true);
        list.getItems().add(purchased);
        list.addOrIncrease(item(MockData.EGG, 2.0, MeasurementUnit.PIECE));
        assertEquals(2, list.getItems().size());
        assertEquals(Double.valueOf(3), purchased.getQuantity());
    }

    @Test
    public void ingredientWithoutQuantityIsNotDuplicated() {
        list.addOrIncrease(item(MockData.SALT, null, MeasurementUnit.GRAM));
        list.addOrIncrease(item(MockData.SALT, null, MeasurementUnit.GRAM));
        assertEquals(1, list.getItems().size());
        assertNull(list.getItems().get(0).getQuantity());
        list.addOrIncrease(item(MockData.SALT, 1.0, MeasurementUnit.TEASPOON));
        assertEquals(1, list.getItems().size());
        assertEquals(Double.valueOf(1), list.getItems().get(0).getQuantity());
        assertEquals(MeasurementUnit.TEASPOON, list.getItems().get(0).getUnit());
    }

    private ShoppingListItem item(Ingredient ingredient, Double quantity, MeasurementUnit unit) {
        return new ShoppingListItem(null, ingredient, quantity, unit);
    }
}
