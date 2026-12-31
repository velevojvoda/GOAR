package com.example.goar.data.repository;

import android.util.Log;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.goar.data.model.Report;
import com.example.goar.data.model.ReportStatus;
import com.example.goar.data.model.ReportTargetType;
import com.example.goar.data.model.User;
import com.google.android.gms.tasks.Task;
import com.google.firebase.Timestamp;
import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.FirebaseFirestoreException;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.Transaction;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class ReportRepository {
    private static final String TAG = "ReportRepository";
    private static ReportRepository instance;

    private final FirebaseFirestore db = FirebaseFirestore.getInstance();
    private final CollectionReference reports = db.collection("reports");

    private ReportRepository() {
    }

    public static ReportRepository getInstance() {
        if (instance == null) {
            instance = new ReportRepository();
        }
        return instance;
    }

    public LiveData<List<Report>> getMyReports() {
        User user = SessionManager.getCurrentUser();
        if (user == null) return new MutableLiveData<>(new ArrayList<>());
        return listen(reports.whereEqualTo("reporterId", user.getId()));
    }

    public LiveData<List<Report>> getAllReports() {
        return listen(reports);
    }

    public LiveData<Report> getReport(String id) {
        return new SnapshotLiveData<>(publish -> reports.document(id)
                .addSnapshotListener((document, error) -> {
                    if (error != null || document == null) {
                        Log.w(TAG, "Listening stopped", error);
                        return;
                    }
                    publish.accept(document.exists() ? toReport(document) : null);
                }));
    }

    public void add(ReportTargetType type, String targetId, String recipeId, String targetText, String reason) {
        User user = SessionManager.getCurrentUser();
        if (user == null) return;
        Map<String, Object> data = new HashMap<>();
        data.put("targetType", type.name());
        data.put("targetId", targetId);
        data.put("targetText", targetText);
        data.put("recipeId", recipeId);
        data.put("commentId", type == ReportTargetType.COMMENT ? targetId : null);
        data.put("photoUrl", null);
        data.put("reason", reason);
        data.put("reporterId", user.getId());
        data.put("reporterUsername", user.getUsername());
        data.put("createdAt", Timestamp.now());
        data.put("status", ReportStatus.NEW.name());
        data.put("rejectionReason", null);
        reports.document().set(data)
                .addOnFailureListener(e -> Log.e(TAG, "Add failed", e));
    }

    public Task<Void> withdraw(Report report) {
        DocumentReference document = reports.document(report.getId());
        return db.<Void>runTransaction(transaction -> {
            requireNew(transaction, document);
            transaction.delete(document);
            return null;
        }).addOnFailureListener(e -> Log.e(TAG, "Withdraw failed", e));
    }

    public Task<Void> accept(Report report, boolean removeContent) {
        DocumentReference document = reports.document(report.getId());
        return db.<Void>runTransaction(transaction -> {
            requireNew(transaction, document);
            if (removeContent) {
                removeContent(transaction, report);
            }
            transaction.update(document, "status", ReportStatus.ACCEPTED.name());
            return null;
        }).addOnSuccessListener(unused -> notifyReporter(report, "Report accepted",
                "Your report for \"" + report.getTargetText() + "\" was accepted."))
                .addOnFailureListener(e -> Log.e(TAG, "Accept failed", e));
    }

    public Task<Void> reject(Report report, String rejectionReason) {
        DocumentReference document = reports.document(report.getId());
        return db.<Void>runTransaction(transaction -> {
            requireNew(transaction, document);
            transaction.update(document, "status", ReportStatus.REJECTED.name(),
                    "rejectionReason", rejectionReason);
            return null;
        }).addOnSuccessListener(unused -> notifyReporter(report, "Report rejected",
                "Your report for \"" + report.getTargetText() + "\" was rejected. Reason: " + rejectionReason))
                .addOnFailureListener(e -> Log.e(TAG, "Reject failed", e));
    }

    private void requireNew(Transaction transaction, DocumentReference document)
            throws FirebaseFirestoreException {
        DocumentSnapshot current = transaction.get(document);
        if (!ReportStatus.NEW.name().equals(current.getString("status"))) {
            throw new FirebaseFirestoreException("Report is already processed or withdrawn",
                    FirebaseFirestoreException.Code.FAILED_PRECONDITION);
        }
    }

    private void removeContent(Transaction transaction, Report report) throws FirebaseFirestoreException {
        DocumentReference recipeDocument = db.collection("recipes").document(report.getRecipeId());
        if (report.getTargetType() == ReportTargetType.COMMENT) {
            DocumentReference commentDocument = recipeDocument.collection("comments")
                    .document(report.getTargetId());
            if (transaction.get(commentDocument).exists()) {
                transaction.update(commentDocument, "deleted", true, "text", "",
                        "imageUrls", new ArrayList<>());
            }
        } else if (report.getTargetType() == ReportTargetType.RECIPE) {
            DocumentSnapshot recipe = transaction.get(recipeDocument);
            if (!recipe.exists()) return;
            String authorId = recipe.getString("authorId");
            if (authorId != null) {
                DocumentReference authorDocument = db.collection("users").document(authorId);
                if (transaction.get(authorDocument).exists()) {
                    transaction.update(authorDocument, "recipeCount", FieldValue.increment(-1));
                }
            }
            transaction.delete(recipeDocument);
        }
    }

    private void notifyReporter(Report report, String title, String message) {
        Map<String, Object> data = new HashMap<>();
        data.put("title", title);
        data.put("message", message);
        data.put("type", "REPORT");
        data.put("relatedId", report.getId());
        data.put("createdAt", Timestamp.now());
        data.put("read", false);
        db.collection("users").document(report.getReporter().getId())
                .collection("notifications").document().set(data)
                .addOnFailureListener(e -> Log.e(TAG, "Notification failed", e));
    }

    private LiveData<List<Report>> listen(Query query) {
        return new SnapshotLiveData<>(publish -> query.addSnapshotListener((snapshot, error) -> {
            if (error != null || snapshot == null) {
                Log.w(TAG, "Listening stopped", error);
                return;
            }
            List<Report> loaded = new ArrayList<>();
            for (DocumentSnapshot document : snapshot.getDocuments()) {
                loaded.add(toReport(document));
            }
            loaded.sort(Comparator.comparing(Report::getCreatedAt).reversed());
            publish.accept(loaded);
        }));
    }

    private static Report toReport(DocumentSnapshot document) {
        User reporter = new User(document.getString("reporterId"), document.getString("reporterUsername"),
                null, null, null);
        LocalDateTime createdAt = FirestoreConverter.toLocalDateTime(document.getTimestamp("createdAt"));
        Report report = new Report(document.getId(),
                ReportTargetType.valueOf(document.getString("targetType")), document.getString("targetId"),
                document.getString("reason"), reporter, createdAt != null ? createdAt : LocalDateTime.now());
        report.setTargetText(document.getString("targetText"));
        report.setRecipeId(document.getString("recipeId"));
        report.setStatus(ReportStatus.valueOf(document.getString("status")));
        report.setRejectionReason(document.getString("rejectionReason"));
        return report;
    }
}
