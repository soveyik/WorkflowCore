package com.workflowcore.context;

import java.util.Collections;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Shared execution context for passing variables and state across workflow steps.
 * Backed by {@link ConcurrentHashMap} for thread safety during parallel execution.
 */
public class ExecutionContext {

    private final Map<String, Object> store = new ConcurrentHashMap<>();

    public void put(String key, Object value) {
        Objects.requireNonNull(key, "Context key cannot be null");
        if (value == null) {
            store.remove(key);
        } else {
            store.put(key, value);
        }
    }

    @SuppressWarnings("unchecked")
    public <T> T get(String key, Class<T> clazz) {
        Objects.requireNonNull(key, "Context key cannot be null");
        Object val = store.get(key);
        if (val != null && clazz.isInstance(val)) {
            return (T) val;
        }
        return null;
    }

    @SuppressWarnings("unchecked")
    public <T> T getOrDefault(String key, T defaultValue) {
        Objects.requireNonNull(key, "Context key cannot be null");
        Object val = store.get(key);
        if (val != null) {
            try {
                return (T) val;
            } catch (ClassCastException e) {
                return defaultValue;
            }
        }
        return defaultValue;
    }

    public boolean containsKey(String key) {
        return store.containsKey(key);
    }

    public void remove(String key) {
        store.remove(key);
    }

    public Map<String, Object> snapshot() {
        return Collections.unmodifiableMap(new ConcurrentHashMap<>(store));
    }

    @Override
    public String toString() {
        return "ExecutionContext" + store.toString();
    }
}
