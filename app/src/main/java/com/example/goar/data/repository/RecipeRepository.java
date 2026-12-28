package com.example.goar.data.repository;

import android.util.Log;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.goar.data.model.Recipe;
import com.example.goar.data.model.User;
import com.google.android.gms.tasks.Task;
import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.Source;
import com.google.firebase.firestore.WriteBatch;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

public final class RecipeRepository {
    private static final String TAG = "RecipeRepository";
    private static RecipeRepository instance;

    private final FirebaseFirestore db = FirebaseFirestore.getInstance();
    private final CollectionReference recipesCollection = db.collection("recipes");
    private final MutableLiveData<List<Recipe>> recipesLiveData = new MutableLiveData<>();

    private List<Recipe> recipes = new ArrayList<>();
    private String userId;
    private ListenerRegistration registration;

    private RecipeRepository() {
    }

    public static RecipeRepository getInstance() {
        if (instance == null) {
            instance = new RecipeRepository();
        }
        return instance;
    }

    public LiveData<List<Recipe>> getRecipes() {
        listenForCurrentUser();
        return recipesLiveData;
    }

    public Recipe getRecipeById(String id) {
        for (Recipe recipe : recipes) {
            if (recipe.getId().equals(id)) return recipe;
        }
        return null;
    }

    public Task<Void> add(Recipe recipe) {
        DocumentReference document = recipesCollection.document();
        recipe.setId(document.getId());

        WriteBatch batch = db.batch();
        batch.set(document, RecipeConverter.toNewMap(recipe));
        batch.update(userDocument(recipe.getAuthor().getId()),
                "recipeCount", FieldValue.increment(1));
        return batch.commit()
                .addOnFailureListener(e -> Log.e(TAG, "Add failed", e));
    }

    public Task<Void> update(Recipe recipe) {
        return recipesCollection.document(recipe.getId())
                .update(RecipeConverter.toEditableMap(recipe))
                .addOnFailureListener(e -> Log.e(TAG, "Update failed", e));
    }

    public Task<Void> delete(Recipe recipe) {
        WriteBatch batch = db.batch();
        batch.delete(recipesCollection.document(recipe.getId()));
        batch.update(userDocument(recipe.getAuthor().getId()),
                "recipeCount", FieldValue.increment(-1));
        return batch.commit()
                .addOnFailureListener(e -> Log.e(TAG, "Delete failed", e));
    }

    public void seedIfEmpty() {
        User user = SessionManager.getCurrentUser();
        if (user == null) return;
        // Ask the server, because the local cache can be empty even when recipes exist
        recipesCollection.limit(1).get(Source.SERVER)
                .addOnSuccessListener(snapshot -> {
                    if (snapshot.isEmpty()) seed(user);
                })
                .addOnFailureListener(e -> Log.w(TAG, "Seed check failed", e));
    }

    private void seed(User user) {
        List<Recipe> testRecipes = MockData.getRecipes();
        WriteBatch batch = db.batch();
        for (Recipe recipe : testRecipes) {
            Map<String, Object> data = RecipeConverter.toNewMap(recipe);
            data.put("authorId", user.getId());
            data.put("authorUsername", user.getUsername());
            batch.set(recipesCollection.document(recipe.getId()), data);
        }
        batch.update(userDocument(user.getId()),
                "recipeCount", FieldValue.increment(testRecipes.size()));
        batch.commit()
                .addOnSuccessListener(unused -> Log.d(TAG, "Seed completed"))
                .addOnFailureListener(e -> Log.e(TAG, "Seed failed", e));
    }

    private DocumentReference userDocument(String id) {
        return db.collection("users").document(id);
    }

    private void listenForCurrentUser() {
        User user = SessionManager.getCurrentUser();
        String currentId = user != null ? user.getId() : null;
        if (currentId != null && currentId.equals(userId)) return;

        stopListening();
        if (currentId == null) return;

        userId = currentId;
        registration = recipesCollection.addSnapshotListener((snapshot, error) -> {
            if (!currentId.equals(userId)) return;
            if (error != null || snapshot == null) {
                Log.w(TAG, "Listening stopped", error);
                stopListening();
                return;
            }
            List<Recipe> loaded = new ArrayList<>();
            for (DocumentSnapshot document : snapshot.getDocuments()) {
                loaded.add(RecipeConverter.toRecipe(document.getId(), document.getData()));
            }
            loaded.sort(Comparator.comparing(Recipe::getCreatedAt).reversed());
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

    private void publish(List<Recipe> newRecipes) {
        recipes = newRecipes;
        recipesLiveData.setValue(new ArrayList<>(newRecipes));
    }
}