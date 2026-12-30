package com.example.goar.data.repository;

import androidx.lifecycle.LiveData;

import com.google.firebase.firestore.ListenerRegistration;

import java.util.function.Consumer;
import java.util.function.Function;

class SnapshotLiveData<T> extends LiveData<T> {
    private final Function<Consumer<T>, ListenerRegistration> listen;
    private ListenerRegistration registration;

    SnapshotLiveData(Function<Consumer<T>, ListenerRegistration> listen) {
        this.listen = listen;
    }

    @Override
    protected void onActive() {
        registration = listen.apply(this::setValue);
    }

    @Override
    protected void onInactive() {
        if (registration != null) {
            registration.remove();
            registration = null;
        }
    }
}
