package com.example.goar.data.repository;

import android.util.Log;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.goar.data.model.Ingredient;
import com.example.goar.data.model.MeasurementUnit;
import com.example.goar.data.model.ShoppingList;
import com.example.goar.data.model.ShoppingListItem;
import com.example.goar.data.model.User;
import com.google.firebase.Timestamp;
import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class ShoppingListRepository {
    private static final String TAG = "ShoppingListRepository";
    private static ShoppingListRepository instance;

    private final FirebaseFirestore db = FirebaseFirestore.getInstance();
    private final MutableLiveData<List<ShoppingList>> listsLiveData = new MutableLiveData<>();

    private List<ShoppingList> lists = new ArrayList<>();
    private String userId;
    private ListenerRegistration registration;

    private ShoppingListRepository() {
    }

    public static ShoppingListRepository getInstance() {
        if (instance == null) {
            instance = new ShoppingListRepository();
        }
        return instance;
    }

    public LiveData<List<ShoppingList>> getLists() {
        listenForCurrentUser();
        return listsLiveData;
    }

    public ShoppingList getListById(String id) {
        for (ShoppingList list : lists) {
            if (list.getId().equals(id)) return list;
        }
        return null;
    }

    public void add(ShoppingList list) {
        CollectionReference collection = shoppingLists();
        if (collection == null) return;
        list.setId(collection.document().getId());
        lists.add(0, list);
        save(list);
    }

    public String copyList(String listId) {
        ShoppingList original = getListById(listId);
        if (original == null) return null;

        ShoppingList copy = new ShoppingList(null, original.getName(), LocalDateTime.now());
        copy.setPermanent(original.isPermanent());
        for (ShoppingListItem item : original.getItems()) {
            copy.getItems().add(new ShoppingListItem(newItemId(), item.getIngredient(),
                    item.getQuantity(), item.getUnit()));
        }
        add(copy);
        return copy.getId();
    }

    public void setArchived(String listId, boolean archived) {
        ShoppingList list = getListById(listId);
        if (list == null) return;
        list.setArchived(archived);
        save(list);
    }

    public void addItem(String listId, ShoppingListItem item) {
        ShoppingList list = getListById(listId);
        if (list == null) return;
        item.setId(newItemId());
        list.getItems().add(item);
        save(list);
    }

    public void addItems(String listId, List<ShoppingListItem> items) {
        ShoppingList list = getListById(listId);
        if (list == null) return;
        for (ShoppingListItem item : items) {
            item.setId(newItemId());
            list.addOrIncrease(item);
        }
        save(list);
    }

    public void updateItem(String listId, String itemId, Double quantity, MeasurementUnit unit) {
        ShoppingList list = getListById(listId);
        if (list == null) return;
        for (ShoppingListItem item : list.getItems()) {
            if (item.getId().equals(itemId)) {
                item.setQuantity(quantity);
                item.setUnit(unit);
                break;
            }
        }
        save(list);
    }

    public void deleteItem(String listId, String itemId) {
        ShoppingList list = getListById(listId);
        if (list == null) return;
        list.getItems().removeIf(item -> item.getId().equals(itemId));
        save(list);
    }

    public boolean setItemPurchased(String listId, String itemId, boolean purchased) {
        ShoppingList list = getListById(listId);
        if (list == null) return false;
        for (ShoppingListItem item : list.getItems()) {
            if (item.getId().equals(itemId)) {
                item.setPurchased(purchased);
                break;
            }
        }
        boolean archived = archiveIfCompleted(list);
        save(list);
        return archived;
    }

    public boolean markAllPurchased(String listId) {
        ShoppingList list = getListById(listId);
        if (list == null) return false;
        for (ShoppingListItem item : list.getItems()) {
            item.setPurchased(true);
        }
        boolean archived = archiveIfCompleted(list);
        save(list);
        return archived;
    }

    private boolean archiveIfCompleted(ShoppingList list) {
        if (list.isCompleted() && !list.isPermanent() && !list.isArchived()) {
            list.setArchived(true);
            return true;
        }
        return false;
    }

    private void save(ShoppingList list) {
        publish();
        CollectionReference collection = shoppingLists();
        if (collection == null) return;
        collection.document(list.getId()).set(toMap(list))
                .addOnFailureListener(e -> Log.e(TAG, "Save failed", e));
    }

    private void publish() {
        listsLiveData.setValue(new ArrayList<>(lists));
    }

    private CollectionReference shoppingLists() {
        User user = SessionManager.getCurrentUser();
        return user == null ? null
                : db.collection("users").document(user.getId()).collection("shoppingLists");
    }

    private void listenForCurrentUser() {
        User user = SessionManager.getCurrentUser();
        String currentId = user != null ? user.getId() : null;
        if (currentId != null && currentId.equals(userId)) return;

        stopListening();
        if (currentId == null) return;

        userId = currentId;
        registration = shoppingLists().addSnapshotListener((snapshot, error) -> {
            if (!currentId.equals(userId)) return;
            if (error != null || snapshot == null) {
                Log.w(TAG, "Listening stopped", error);
                stopListening();
                return;
            }
            List<ShoppingList> loaded = new ArrayList<>();
            for (DocumentSnapshot document : snapshot.getDocuments()) {
                loaded.add(toList(document));
            }
            loaded.sort(Comparator.comparing(ShoppingList::getCreatedAt).reversed());
            lists = loaded;
            publish();
        });
    }

    private void stopListening() {
        if (registration == null) return;
        registration.remove();
        registration = null;
        userId = null;
        lists = new ArrayList<>();
        publish();
    }

    private static String newItemId() {
        return UUID.randomUUID().toString();
    }

    private static Map<String, Object> toMap(ShoppingList list) {
        List<Map<String, Object>> items = new ArrayList<>();
        for (ShoppingListItem item : list.getItems()) {
            items.add(toMap(item));
        }

        Map<String, Object> data = new HashMap<>();
        data.put("name", list.getName());
        data.put("createdAt", toTimestamp(list.getCreatedAt()));
        data.put("plannedDateTime", toTimestamp(list.getPlannedDateTime()));
        data.put("permanent", list.isPermanent());
        data.put("archived", list.isArchived());
        data.put("items", items);
        return data;
    }

    private static Map<String, Object> toMap(ShoppingListItem item) {
        Ingredient ingredient = item.getIngredient();
        Map<String, Object> data = new HashMap<>();
        data.put("id", item.getId());
        data.put("ingredientId", ingredient.getId());
        data.put("ingredientName", ingredient.getName());
        data.put("type", ingredient.getType().name());
        data.put("quantity", item.getQuantity());
        data.put("unit", item.getUnit() != null ? item.getUnit().name() : null);
        data.put("purchased", item.isPurchased());
        return data;
    }

    private static ShoppingList toList(DocumentSnapshot document) {
        LocalDateTime createdAt = toLocalDateTime(document.getTimestamp("createdAt"));
        ShoppingList list = new ShoppingList(document.getId(), document.getString("name"),
                createdAt != null ? createdAt : LocalDateTime.now());
        list.setPlannedDateTime(toLocalDateTime(document.getTimestamp("plannedDateTime")));
        list.setPermanent(Boolean.TRUE.equals(document.getBoolean("permanent")));
        list.setArchived(Boolean.TRUE.equals(document.getBoolean("archived")));

        Object items = document.get("items");
        if (items instanceof List) {
            for (Object item : (List<?>) items) {
                list.getItems().add(toItem((Map<?, ?>) item));
            }
        }
        return list;
    }

    private static ShoppingListItem toItem(Map<?, ?> data) {
        String id = (String) data.get("id");
        Number quantity = (Number) data.get("quantity");
        MeasurementUnit unit = FirestoreConverter.toUnit((String) data.get("unit"));
        Ingredient ingredient = FirestoreConverter.toIngredient((String) data.get("ingredientId"),
                (String) data.get("ingredientName"), (String) data.get("type"), unit);

        ShoppingListItem item = new ShoppingListItem(id != null ? id : newItemId(), ingredient,
                quantity != null ? quantity.doubleValue() : null, unit);
        item.setPurchased(Boolean.TRUE.equals(data.get("purchased")));
        return item;
    }

    private static Timestamp toTimestamp(LocalDateTime dateTime) {
        if (dateTime == null) return null;
        Instant instant = dateTime.atZone(ZoneId.systemDefault()).toInstant();
        return new Timestamp(instant.getEpochSecond(), instant.getNano());
    }

    private static LocalDateTime toLocalDateTime(Timestamp timestamp) {
        return timestamp == null ? null : LocalDateTime.ofInstant(
                Instant.ofEpochSecond(timestamp.getSeconds(), timestamp.getNanoseconds()),
                ZoneId.systemDefault());
    }
}
