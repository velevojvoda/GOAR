package com.example.goar.ui.fragments.search;

import android.text.Editable;
import android.text.TextWatcher;

class AfterTextChanged implements TextWatcher {

    interface Listener {
        void onTextChanged(String text);
    }

    private final Listener listener;

    AfterTextChanged(Listener listener) {
        this.listener = listener;
    }

    @Override
    public void beforeTextChanged(CharSequence text, int start, int count, int after) {
    }

    @Override
    public void onTextChanged(CharSequence text, int start, int before, int count) {
    }

    @Override
    public void afterTextChanged(Editable text) {
        listener.onTextChanged(text.toString());
    }
}
