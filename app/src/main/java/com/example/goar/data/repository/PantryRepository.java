package com.example.goar.data.repository;

import android.util.Log;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.goar.data.model.Ingredient;
import com.example.goar.data.model.IngredientType;
import com.example.goar.data.model.MeasurementUnit;
import com.example.goar.data.model.PantryItem;
import com.example.goar.data.model.User;
import com.google.firebase.Timestamp;
import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class PantryRepository {
    private static final String TAG = "PantryRepository";
    private static PantryRepository instance;

    private final FirebaseFirestore db = FirebaseFirestore.getInstance();
    private final MutableLiveData<List<PantryItem>> itemsLiveData = new MutableLiveData<>();

    private List<PantryItem> items = new ArrayList<>();
    private String userId;
    private ListenerRegistration registration;

    private PantryRepository() {
    }

    public static PantryRepository getInstance() {
        if (instance == null) {
            instance = new PantryRepository();
        }
        return instance;
    }

    public LiveData<List<PantryItem>> getItems() {
        listenForCurrentUser();
        return itemsLiveData;
    }

    public PantryItem getItemById(String id) {
        listenForCurrentUser();
        for (PantryItem item : items) {
            if (item.getId().equals(id)) return item;
        }
        return null;
    }

    public void add(PantryItem item) {
        CollectionReference pantry = pantry();
        if (pantry == null) return;
        DocumentReference document = pantry.document();
        item.setId(document.getId());
        save(document, item);
    }

    public void update(PantryItem item) {
        CollectionReference pantry = pantry();
        if (pantry == null) return;
        save(pantry.document(item.getId()), item);
    }

    public void delete(String id) {
        CollectionReference pantry = pantry();
        if (pantry == null) return;
        pantry.document(id).delete()
                .addOnFailureListener(e -> Log.e(TAG, "Delete failed", e));
    }

    private void save(DocumentReference document, PantryItem item) {
        document.set(toMap(item))
                .addOnFailureListener(e -> Log.e(TAG, "Save failed", e));
    }

    private CollectionReference pantry() {
        User user = SessionManager.getCurrentUser();
        return user == null ? null
                : db.collection("users").document(user.getId()).collection("pantry");
    }

    private void listenForCurrentUser() {
        User user = SessionManager.getCurrentUser();
        String currentId = user != null ? user.getId() : null;
        if (currentId != null && currentId.equals(userId)) return;

        stopListening();
        if (currentId == null) return;

        userId = currentId;
        registration = pantry().addSnapshotListener((snapshot, error) -> {
            if (!currentId.equals(userId)) return;
            if (error != null || snapshot == null) {
                Log.w(TAG, "Listening stopped", error);
                stopListening();
                return;
            }
            List<PantryItem> loaded = new ArrayList<>();
            for (DocumentSnapshot document : snapshot.getDocuments()) {
                loaded.add(toItem(document));
            }
            loaded.sort(Comparator.comparing(item -> item.getIngredient().getName(),
                    String.CASE_INSENSITIVE_ORDER));
            publish(loaded);
        });
    }

    private void stopListening() {
        if (registration == null) return;
        registration.remove();
        registration = null;
        userId = null;
        publish(new ArrayList<>());
    }

    private void publish(List<PantryItem> newItems) {
        items = newItems;
        itemsLiveData.setValue(new ArrayList<>(newItems));
    }

    private static Map<String, Object> toMap(PantryItem item) {
        Map<String, Object> data = new HashMap<>();
        data.put("ingredientId", item.getIngredient().getId());
        data.put("ingredientName", item.getIngredient().getName());
        data.put("brand", item.getBrand());
        data.put("quantity", item.getQuantity());
        data.put("unit", item.getUnit() != null ? item.getUnit().name() : null);
        data.put("expiryDate", toTimestamp(item.getExpiryDate()));
        data.put("barcode", item.getBarcode());
        return data;
    }

    private static PantryItem toItem(DocumentSnapshot document) {
        MeasurementUnit unit = toUnit(document.getString("unit"));
        Ingredient ingredient = toIngredient(document.getString("ingredientId"),
                document.getString("ingredientName"), unit);

        PantryItem item = new PantryItem(document.getId(), ingredient);
        item.setBrand(document.getString("brand"));
        item.setQuantity(document.getDouble("quantity"));
        item.setUnit(unit);
        item.setExpiryDate(toLocalDate(document.getTimestamp("expiryDate")));
        item.setBarcode(document.getString("barcode"));
        return item;
    }

    private static Ingredient toIngredient(String id, String name, MeasurementUnit unit) {
        for (Ingredient ingredient : MockData.getIngredients()) {
            if (ingredient.getId().equals(id)) return ingredient;
        }
        return new Ingredient(id, name != null ? name : "", null,
                unit != null ? unit : MeasurementUnit.PIECE, IngredientType.GENERIC);
    }

    private static MeasurementUnit toUnit(String name) {
        for (MeasurementUnit unit : MeasurementUnit.values()) {
            if (unit.name().equals(name)) return unit;
        }
        return null;
    }

    private static Timestamp toTimestamp(LocalDate date) {
        return date == null ? null
                : new Timestamp(date.atStartOfDay(ZoneOffset.UTC).toEpochSecond(), 0);
    }

    private static LocalDate toLocalDate(Timestamp timestamp) {
        return timestamp == null ? null
                : Instant.ofEpochSecond(timestamp.getSeconds()).atZone(ZoneOffset.UTC).toLocalDate();
    }
}
