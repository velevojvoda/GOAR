package com.example.goar.ui.fragments.auth;

import androidx.annotation.StringRes;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.example.goar.R;
import com.example.goar.data.model.User;
import com.example.goar.data.repository.AuthRepository;
import com.example.goar.data.repository.AuthRepository.AuthError;

public class AuthViewModel extends ViewModel {

    public enum Status { IDLE, LOADING, LOGGED_IN, REGISTERED, RESET_EMAIL_SENT, ERROR }

    private final AuthRepository repository = AuthRepository.getInstance();
    private final MutableLiveData<Status> status = new MutableLiveData<>(Status.IDLE);
    private final MutableLiveData<Integer> errorMessage = new MutableLiveData<>();

    public LiveData<Status> getStatus() {
        return status;
    }

    public LiveData<Integer> getErrorMessage() {
        return errorMessage;
    }

    public void login(String identifier, String password) {
        startLoading();
        repository.login(identifier, password, callback(Status.LOGGED_IN));
    }

    public void register(String username, String email, String password) {
        startLoading();
        repository.register(username, email, password, callback(Status.REGISTERED));
    }

    public void sendPasswordReset(String email) {
        startLoading();
        repository.sendPasswordReset(email, callback(Status.RESET_EMAIL_SENT));
    }

    public void restoreSession() {
        if (!repository.hasVerifiedSession()) return;
        status.setValue(Status.LOADING);
        repository.restoreSession(new AuthRepository.Callback<>() {
            @Override
            public void onSuccess(User result) {
                status.setValue(Status.LOGGED_IN);
            }

            @Override
            public void onError(AuthError error) {
                status.setValue(Status.IDLE);
            }
        });
    }

    public void clearStatus() {
        status.setValue(Status.IDLE);
    }

    private void startLoading() {
        errorMessage.setValue(null);
        status.setValue(Status.LOADING);
    }

    private <T> AuthRepository.Callback<T> callback(Status successStatus) {
        return new AuthRepository.Callback<>() {
            @Override
            public void onSuccess(T result) {
                status.setValue(successStatus);
            }

            @Override
            public void onError(AuthError error) {
                errorMessage.setValue(messageFor(error));
                status.setValue(Status.ERROR);
            }
        };
    }

    @StringRes
    private static int messageFor(AuthError error) {
        switch (error) {
            case INVALID_CREDENTIALS: return R.string.auth_error_invalid_credentials;
            case EMAIL_NOT_VERIFIED: return R.string.auth_error_email_not_verified;
            case USERNAME_TAKEN: return R.string.auth_error_username_taken;
            case EMAIL_TAKEN: return R.string.auth_error_email_taken;
            case INVALID_EMAIL: return R.string.auth_error_email_invalid;
            case WEAK_PASSWORD: return R.string.auth_error_password_rules;
            case USER_PROFILE_MISSING: return R.string.auth_error_profile_missing;
            case NETWORK: return R.string.auth_error_network;
            case TOO_MANY_REQUESTS: return R.string.auth_error_too_many_requests;
            case PERMISSION_DENIED: return R.string.auth_error_permission_denied;
            default: return R.string.auth_error_unknown;
        }
    }
}