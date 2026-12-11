package com.obsidian.client.event;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

/**
 * Typed, exact-class event routing. Listener arrays are rebuilt only when subscriptions change;
 * the steady-state publish path performs one map lookup and no listener-list allocation.
 */
public final class ClientEventBus {
    private final Map<Class<?>, List<Listener<?>>> registrations = new HashMap<>();
    private final ConcurrentHashMap<Class<?>, Listener<?>[]> dispatchCache = new ConcurrentHashMap<>();

    public synchronized <E extends ClientEvent> Subscription subscribe(Class<E> eventType, Consumer<? super E> consumer) {
        if (eventType == null || consumer == null) {
            throw new IllegalArgumentException("Event type and listener are required");
        }
        Listener<E> listener = new Listener<>(eventType, consumer);
        registrations.computeIfAbsent(eventType, ignored -> new ArrayList<>()).add(listener);
        dispatchCache.remove(eventType);
        return () -> unsubscribe(listener);
    }

    public <E extends ClientEvent> void publish(E event) {
        if (event == null) {
            throw new IllegalArgumentException("Event is required");
        }
        Class<?> eventType = event.getClass();
        Listener<?>[] listeners = dispatchCache.get(eventType);
        if (listeners == null) {
            listeners = snapshot(eventType);
        }
        for (Listener<?> listener : listeners) {
            listener.dispatch(event);
        }
    }

    private synchronized Listener<?>[] snapshot(Class<?> eventType) {
        Listener<?>[] cached = dispatchCache.get(eventType);
        if (cached != null) {
            return cached;
        }
        List<Listener<?>> listeners = registrations.get(eventType);
        Listener<?>[] created = listeners == null ? new Listener<?>[0] : listeners.toArray(Listener<?>[]::new);
        dispatchCache.put(eventType, created);
        return created;
    }

    private synchronized void unsubscribe(Listener<?> listener) {
        List<Listener<?>> listeners = registrations.get(listener.eventType);
        if (listeners == null || !listeners.remove(listener)) {
            return;
        }
        if (listeners.isEmpty()) {
            registrations.remove(listener.eventType);
        }
        dispatchCache.remove(listener.eventType);
    }

    @FunctionalInterface
    public interface Subscription {
        void unsubscribe();
    }

    private static final class Listener<E extends ClientEvent> {
        private final Class<E> eventType;
        private final Consumer<? super E> consumer;

        private Listener(Class<E> eventType, Consumer<? super E> consumer) {
            this.eventType = eventType;
            this.consumer = consumer;
        }

        private void dispatch(ClientEvent event) {
            consumer.accept(eventType.cast(event));
        }
    }
}
