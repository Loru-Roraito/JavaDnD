package com.dnd.utils.observables;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

public class CustomObservableList<T> {
    private final List<T> items = new ArrayList<>();
    private final List<Consumer<CustomObservableList<T>>> listeners = new ArrayList<>();

    public void add(T item) {
        items.add(item);
        notifyListeners();
    }

    public void remove(T item) {
        items.remove(item);
        notifyListeners();
    }

    public void setAll(List<T> newItems) {
        items.clear();
        items.addAll(newItems);
        notifyListeners();
    }

    public void clear() {
        items.clear();
        notifyListeners();
    }

    public List<T> getList() {
        return items;
    }

    public int size() {
        return items.size();
    }

    /** Returns a handle that removes the listener again. */
    public Runnable addListener(Consumer<CustomObservableList<T>> listener) {
        listeners.add(listener);
        return () -> listeners.remove(listener);
    }

    public boolean isEmpty() {
        return items.isEmpty();
    }

    private void notifyListeners() {
        for (Consumer<CustomObservableList<T>> listener : new ArrayList<>(listeners)) {
            listener.accept(this);
        }
    }
}