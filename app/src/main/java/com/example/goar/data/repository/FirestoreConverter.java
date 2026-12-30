package com.example.goar.data.repository;

import com.example.goar.data.model.Ingredient;
import com.example.goar.data.model.IngredientType;
import com.example.goar.data.model.MeasurementUnit;
import com.google.firebase.Timestamp;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;

final class FirestoreConverter {

    private FirestoreConverter() {
    }

    static Ingredient toIngredient(String id, String name, String type, MeasurementUnit unit) {
        for (Ingredient ingredient : MockData.getIngredients()) {
            if (ingredient.getId().equals(id)) return ingredient;
        }
        return new Ingredient(id, name != null ? name : "", null,
                unit != null ? unit : MeasurementUnit.PIECE,
                IngredientType.BRANDED.name().equals(type) ? IngredientType.BRANDED : IngredientType.GENERIC);
    }

    static MeasurementUnit toUnit(String name) {
        for (MeasurementUnit unit : MeasurementUnit.values()) {
            if (unit.name().equals(name)) return unit;
        }
        return null;
    }

    static Timestamp toTimestamp(LocalDateTime dateTime) {
        if (dateTime == null) return null;
        Instant instant = dateTime.atZone(ZoneId.systemDefault()).toInstant();
        return new Timestamp(instant.getEpochSecond(), instant.getNano());
    }

    static LocalDateTime toLocalDateTime(Timestamp timestamp) {
        return timestamp == null ? null : LocalDateTime.ofInstant(
                Instant.ofEpochSecond(timestamp.getSeconds(), timestamp.getNanoseconds()),
                ZoneId.systemDefault());
    }
}
