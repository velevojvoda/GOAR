package com.example.goar.data.repository;

import android.util.Log;

import com.example.goar.data.model.Role;
import com.example.goar.data.model.User;
import com.google.firebase.FirebaseNetworkException;
import com.google.firebase.FirebaseTooManyRequestsException;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException;
import com.google.firebase.auth.FirebaseAuthInvalidUserException;
import com.google.firebase.auth.FirebaseAuthUserCollisionException;
import com.google.firebase.auth.FirebaseAuthWeakPasswordException;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.FirebaseFirestoreException;

public final class AuthRepository {
    private static final String TAG = "AuthRepository";
    private static AuthRepository instance;

    public enum AuthError {
        INVALID_CREDENTIALS,
        EMAIL_NOT_VERIFIED,
        USERNAME_TAKEN,
        EMAIL_TAKEN,
        INVALID_EMAIL,
        WEAK_PASSWORD,
        USER_PROFILE_MISSING,
        NETWORK,
        TOO_MANY_REQUESTS,
        PERMISSION_DENIED,
        UNKNOWN
    }

    public interface Callback<T> {
        void onSuccess(T result);

        void onError(AuthError error);
    }

    private final FirebaseAuth auth = FirebaseAuth.getInstance();
    private final CollectionReference users = FirebaseFirestore.getInstance().collection("users");

    private AuthRepository() {
    }

    public static AuthRepository getInstance() {
        if (instance == null) {
            instance = new AuthRepository();
        }
        return instance;
    }

    public boolean hasVerifiedSession() {
        FirebaseUser firebaseUser = auth.getCurrentUser();
        return firebaseUser != null && firebaseUser.isEmailVerified();
    }

    public void restoreSession(Callback<User> callback) {
        FirebaseUser firebaseUser = auth.getCurrentUser();
        if (firebaseUser == null || !firebaseUser.isEmailVerified()) {
            callback.onError(AuthError.INVALID_CREDENTIALS);
            return;
        }
        loadUser(firebaseUser.getUid(), callback);
    }

    public void login(String identifier, String password, Callback<User> callback) {
        if (identifier.contains("@")) {
            signIn(identifier, password, callback);
            return;
        }
        users.whereEqualTo("username", identifier).limit(1).get()
                .addOnSuccessListener(snapshot -> {
                    if (snapshot.isEmpty()) {
                        callback.onError(AuthError.INVALID_CREDENTIALS);
                    } else {
                        String email = snapshot.getDocuments().get(0).getString("email");
                        signIn(email, password, callback);
                    }
                })
                .addOnFailureListener(e -> callback.onError(map(e)));
    }

    private void signIn(String email, String password, Callback<User> callback) {
        auth.signInWithEmailAndPassword(email, password)
                .addOnSuccessListener(result -> {
                    FirebaseUser firebaseUser = result.getUser();
                    if (firebaseUser == null) {
                        callback.onError(AuthError.UNKNOWN);
                    } else if (!firebaseUser.isEmailVerified()) {
                        // Not activated yet: send a new activation link and do not let them in
                        firebaseUser.sendEmailVerification().addOnCompleteListener(task -> {
                            auth.signOut();
                            callback.onError(AuthError.EMAIL_NOT_VERIFIED);
                        });
                    } else {
                        loadUser(firebaseUser.getUid(), callback);
                    }
                })
                .addOnFailureListener(e -> callback.onError(map(e)));
    }

    private void loadUser(String uid, Callback<User> callback) {
        users.document(uid).get()
                .addOnSuccessListener(document -> {
                    User user = toUser(document);
                    if (user == null) {
                        auth.signOut();
                        callback.onError(AuthError.USER_PROFILE_MISSING);
                        return;
                    }
                    SessionManager.setCurrentUser(user);
                    callback.onSuccess(user);
                })
                .addOnFailureListener(e -> callback.onError(map(e)));
    }

    public void register(String username, String email, String password, Callback<Void> callback) {
        users.whereEqualTo("username", username).limit(1).get()
                .addOnSuccessListener(snapshot -> {
                    if (!snapshot.isEmpty()) {
                        callback.onError(AuthError.USERNAME_TAKEN);
                    } else {
                        createAccount(username, email, password, callback);
                    }
                })
                .addOnFailureListener(e -> callback.onError(map(e)));
    }

    private void createAccount(String username, String email, String password, Callback<Void> callback) {
        auth.createUserWithEmailAndPassword(email, password)
                .addOnSuccessListener(result -> {
                    FirebaseUser firebaseUser = result.getUser();
                    if (firebaseUser == null) {
                        callback.onError(AuthError.UNKNOWN);
                        return;
                    }
                    User user = new User(firebaseUser.getUid(), username, email, null, Role.USER);
                    users.document(firebaseUser.getUid()).set(user)
                            .addOnSuccessListener(unused ->
                                    // Activation email; the user can log in after confirming it
                                    firebaseUser.sendEmailVerification().addOnCompleteListener(task -> {
                                        auth.signOut();
                                        callback.onSuccess(null);
                                    }))
                            .addOnFailureListener(e -> {
                                // Do not leave an account without a users/{uid} document
                                firebaseUser.delete();
                                callback.onError(map(e));
                            });
                })
                .addOnFailureListener(e -> callback.onError(map(e)));
    }

    public void sendPasswordReset(String email, Callback<Void> callback) {
        auth.sendPasswordResetEmail(email)
                .addOnSuccessListener(unused -> callback.onSuccess(null))
                .addOnFailureListener(e -> callback.onError(map(e)));
    }

    public void logout() {
        auth.signOut();
        SessionManager.logout();
    }

    private static User toUser(DocumentSnapshot document) {
        if (!document.exists()) return null;
        User user = document.toObject(User.class);
        if (user != null) {
            user.setId(document.getId());
        }
        return user;
    }

    private static AuthError map(Exception e) {
        Log.w(TAG, "Auth request failed", e);
        if (e instanceof FirebaseNetworkException) return AuthError.NETWORK;
        if (e instanceof FirebaseTooManyRequestsException) return AuthError.TOO_MANY_REQUESTS;
        if (e instanceof FirebaseAuthUserCollisionException) return AuthError.EMAIL_TAKEN;
        if (e instanceof FirebaseAuthWeakPasswordException) return AuthError.WEAK_PASSWORD;
        if (e instanceof FirebaseAuthInvalidCredentialsException) {
            String code = ((FirebaseAuthInvalidCredentialsException) e).getErrorCode();
            return "ERROR_INVALID_EMAIL".equals(code) ? AuthError.INVALID_EMAIL : AuthError.INVALID_CREDENTIALS;
        }
        if (e instanceof FirebaseAuthInvalidUserException) return AuthError.INVALID_CREDENTIALS;
        if (e instanceof FirebaseFirestoreException) {
            FirebaseFirestoreException.Code code = ((FirebaseFirestoreException) e).getCode();
            if (code == FirebaseFirestoreException.Code.PERMISSION_DENIED) return AuthError.PERMISSION_DENIED;
            if (code == FirebaseFirestoreException.Code.UNAVAILABLE) return AuthError.NETWORK;
        }
        return AuthError.UNKNOWN;
    }
}