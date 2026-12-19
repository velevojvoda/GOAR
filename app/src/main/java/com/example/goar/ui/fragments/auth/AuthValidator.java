package com.example.goar.ui.fragments.auth;

import android.util.Patterns;

import androidx.annotation.Nullable;
import androidx.annotation.StringRes;

import com.example.goar.R;

public final class AuthValidator {

    public static final int MIN_PASSWORD_LENGTH = 8;

    private AuthValidator() {
    }

    @Nullable
    @StringRes
    public static Integer username(String username) {
        if (username.isEmpty()) return R.string.auth_error_required;
        if (!username.matches("[A-Za-z0-9._]{3,20}")) return R.string.auth_error_username_invalid;
        return null;
    }

    @Nullable
    @StringRes
    public static Integer email(String email) {
        if (email.isEmpty()) return R.string.auth_error_required;
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) return R.string.auth_error_email_invalid;
        return null;
    }

    @Nullable
    @StringRes
    public static Integer required(String value) {
        return value.isEmpty() ? Integer.valueOf(R.string.auth_error_required) : null;
    }

    @Nullable
    @StringRes
    public static Integer password(String password) {
        if (password.isEmpty()) return R.string.auth_error_required;
        boolean hasLetter = password.matches(".*[A-Za-z].*");
        boolean hasDigit = password.matches(".*\\d.*");
        if (password.length() < MIN_PASSWORD_LENGTH || !hasLetter || !hasDigit) {
            return R.string.auth_error_password_rules;
        }
        return null;
    }

    @Nullable
    @StringRes
    public static Integer confirmPassword(String password, String confirm) {
        if (confirm.isEmpty()) return R.string.auth_error_required;
        if (!confirm.equals(password)) return R.string.auth_error_passwords_dont_match;
        return null;
    }
}