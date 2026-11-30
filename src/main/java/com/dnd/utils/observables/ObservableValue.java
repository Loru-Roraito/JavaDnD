package com.dnd.utils.observables;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;

public class ObservableValue<T> implements Observable<T> {
    private T value;
    private final List<Consumer<T>> listeners = new ArrayList<>();

    public ObservableValue(T initialValue) {
        this.value = initialValue;
    }

    public void set(T newValue) {
        if (!Objects.equals(value, newValue)) {
            value = newValue;
            for (Consumer<T> listener : List.copyOf(listeners)) {
                listener.accept(value);
            }
        }
    }

    @Override
    public T get() {
        return value;
    }

    @Override
    public Runnable addListener(Consumer<T> listener) {
        listeners.add(listener);
        return () -> listeners.remove(listener);
    }
}