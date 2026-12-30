package com.example.goar.data.repository;

import android.util.Log;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.goar.data.model.Rating;
import com.example.goar.data.model.User;
import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;
import com.google.firebase.Timestamp;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.FirebaseFirestoreException;

import java.util.HashMap;
import java.util.Map;

public final class RatingRepository {
    private static final String TAG = "RatingRepository";
    private static RatingRepository instance;

    private final FirebaseFirestore db = FirebaseFirestore.getInstance();

    private RatingRepository() {
    }

    public static RatingRepository getInstance() {
        if (instance == null) {
            instance = new RatingRepository();
        }
        return instance;
    }

    public LiveData<Rating> getMyRating(String recipeId) {
        User user = SessionManager.getCurrentUser();
        if (user == null) return new MutableLiveData<>();
        return new SnapshotLiveData<>(publish -> ratingDocument(recipeId, user.getId())
                .addSnapshotListener((document, error) -> {
                    if (error != null || document == null) {
                        Log.w(TAG, "Listening stopped", error);
                        return;
                    }
                    Integer value = toValue(document);
                    publish.accept(value != null ? new Rating(recipeId, user.getId(), value) : null);
                }));
    }

    public Task<Void> rate(String recipeId, int value) {
        User user = SessionManager.getCurrentUser();
        if (user == null) return Tasks.forException(new IllegalStateException("Not logged in"));

        DocumentReference recipeDocument = db.collection("recipes").document(recipeId);
        DocumentReference ratingDocument = ratingDocument(recipeId, user.getId());
        return db.<Void>runTransaction(transaction -> {
            DocumentSnapshot recipe = transaction.get(recipeDocument);
            DocumentSnapshot rating = transaction.get(ratingDocument);
            if (!recipe.exists()) {
                throw new FirebaseFirestoreException("Recipe was deleted",
                        FirebaseFirestoreException.Code.NOT_FOUND);
            }

            Double average = recipe.getDouble("averageRating");
            Long count = recipe.getLong("ratingCount");
            Integer oldValue = toValue(rating);
            long oldCount = count != null ? count : 0;
            transaction.update(recipeDocument,
                    "averageRating", newAverage(average != null ? average : 0, oldCount, oldValue, value),
                    "ratingCount", oldValue == null ? oldCount + 1 : Math.max(1, oldCount));

            Timestamp now = Timestamp.now();
            Timestamp createdAt = rating.getTimestamp("createdAt");
            Map<String, Object> data = new HashMap<>();
            data.put("recipeId", recipeId);
            data.put("value", value);
            data.put("createdAt", createdAt != null ? createdAt : now);
            data.put("updatedAt", now);
            transaction.set(ratingDocument, data);
            return null;
        }).addOnFailureListener(e -> Log.e(TAG, "Rating failed", e));
    }

    static double newAverage(double average, long count, Integer oldValue, int newValue) {
        double sum = average * count;
        if (oldValue == null) return (sum + newValue) / (count + 1);
        if (count <= 1) return newValue;
        return (sum - oldValue + newValue) / count;
    }

    private static Integer toValue(DocumentSnapshot document) {
        Long value = document.getLong("value");
        return value != null ? value.intValue() : null;
    }

    private DocumentReference ratingDocument(String recipeId, String userId) {
        return db.collection("recipes").document(recipeId).collection("ratings").document(userId);
    }
}
