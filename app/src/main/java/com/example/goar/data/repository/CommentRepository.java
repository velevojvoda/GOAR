package com.example.goar.data.repository;

import android.util.Log;

import androidx.lifecycle.LiveData;

import com.example.goar.data.model.Comment;
import com.example.goar.data.model.User;
import com.google.firebase.Timestamp;
import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class CommentRepository {
    private static final String TAG = "CommentRepository";
    private static CommentRepository instance;

    private final FirebaseFirestore db = FirebaseFirestore.getInstance();

    private CommentRepository() {
    }

    public static CommentRepository getInstance() {
        if (instance == null) {
            instance = new CommentRepository();
        }
        return instance;
    }

    public LiveData<List<Comment>> getComments(String recipeId) {
        return new SnapshotLiveData<>(publish -> comments(recipeId)
                .addSnapshotListener((snapshot, error) -> {
                    if (error != null || snapshot == null) {
                        Log.w(TAG, "Listening stopped", error);
                        return;
                    }
                    List<Comment> loaded = new ArrayList<>();
                    for (DocumentSnapshot document : snapshot.getDocuments()) {
                        loaded.add(toComment(recipeId, document));
                    }
                    publish.accept(loaded);
                }));
    }

    public void add(String recipeId, String text, String parentCommentId) {
        User user = SessionManager.getCurrentUser();
        if (user == null) return;
        Map<String, Object> data = new HashMap<>();
        data.put("authorId", user.getId());
        data.put("authorUsername", user.getUsername());
        data.put("text", text);
        data.put("imageUrls", new ArrayList<>());
        data.put("createdAt", Timestamp.now());
        data.put("editedAt", null);
        data.put("parentCommentId", parentCommentId);
        data.put("deleted", false);
        comments(recipeId).document().set(data)
                .addOnFailureListener(e -> Log.e(TAG, "Add failed", e));
    }

    public void updateText(Comment comment, String text) {
        comments(comment.getRecipeId()).document(comment.getId())
                .update("text", text, "editedAt", Timestamp.now())
                .addOnFailureListener(e -> Log.e(TAG, "Update failed", e));
    }

    public void delete(Comment comment, boolean hasReplies) {
        if (hasReplies) {
            comments(comment.getRecipeId()).document(comment.getId())
                    .update("deleted", true, "text", "", "imageUrls", new ArrayList<>())
                    .addOnFailureListener(e -> Log.e(TAG, "Delete failed", e));
        } else {
            comments(comment.getRecipeId()).document(comment.getId()).delete()
                    .addOnFailureListener(e -> Log.e(TAG, "Delete failed", e));
        }
    }

    private CollectionReference comments(String recipeId) {
        return db.collection("recipes").document(recipeId).collection("comments");
    }

    private static Comment toComment(String recipeId, DocumentSnapshot document) {
        User author = new User(document.getString("authorId"), document.getString("authorUsername"),
                null, null, null);
        LocalDateTime createdAt = FirestoreConverter.toLocalDateTime(document.getTimestamp("createdAt"));
        Comment comment = new Comment(document.getId(), recipeId, author, document.getString("text"),
                createdAt != null ? createdAt : LocalDateTime.now());
        comment.setEditedAt(FirestoreConverter.toLocalDateTime(document.getTimestamp("editedAt")));
        comment.setParentCommentId(document.getString("parentCommentId"));
        comment.setDeleted(Boolean.TRUE.equals(document.getBoolean("deleted")));

        List<String> imageUrls = new ArrayList<>();
        Object urls = document.get("imageUrls");
        if (urls instanceof List) {
            for (Object url : (List<?>) urls) {
                imageUrls.add((String) url);
            }
        }
        comment.setImageUrls(imageUrls);
        return comment;
    }
}
