package com.example.goar.ui.fragments.auth;

import android.text.Editable;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;

import com.google.android.material.textfield.TextInputLayout;

final class AuthUi {

    private AuthUi() {
    }

    static String trimmed(EditText input) {
        return raw(input).trim();
    }

    static String raw(EditText input) {
        Editable text = input.getText();
        return text == null ? "" : text.toString();
    }

    static void setFieldError(TextInputLayout layout, Integer errorRes) {
        layout.setError(errorRes == null ? null : layout.getContext().getString(errorRes));
    }

    static void showMessage(TextView view, Integer messageRes) {
        if (messageRes == null) {
            view.setVisibility(View.GONE);
        } else {
            view.setText(messageRes);
            view.setVisibility(View.VISIBLE);
        }
    }
}