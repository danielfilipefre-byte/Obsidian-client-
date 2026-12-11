package com.obsidian.client.event;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ClientEventBusTest {
    @Test
    void publishesToTypedListenersInRegistrationOrder() {
        ClientEventBus bus = new ClientEventBus();
        List<Integer> calls = new ArrayList<>();
        bus.subscribe(NumberEvent.class, event -> calls.add(1));
        bus.subscribe(NumberEvent.class, event -> calls.add(event.value()));

        bus.publish(new NumberEvent(7));

        assertEquals(List.of(1, 7), calls);
    }

    @Test
    void unsubscribeInvalidatesTheCachedListenerArray() {
        ClientEventBus bus = new ClientEventBus();
        AtomicInteger calls = new AtomicInteger();
        ClientEventBus.Subscription subscription = bus.subscribe(NumberEvent.class, event -> calls.incrementAndGet());
        bus.publish(new NumberEvent(1));
        subscription.unsubscribe();
        bus.publish(new NumberEvent(2));

        assertEquals(1, calls.get());
    }

    @Test
    void dispatchUsesExactEventTypes() {
        ClientEventBus bus = new ClientEventBus();
        AtomicInteger calls = new AtomicInteger();
        bus.subscribe(NumberEvent.class, event -> calls.incrementAndGet());
        bus.publish(new OtherEvent());

        assertEquals(0, calls.get());
    }

    @Test
    void rejectsNullEventsAndListeners() {
        ClientEventBus bus = new ClientEventBus();
        assertThrows(IllegalArgumentException.class, () -> bus.publish(null));
        assertThrows(IllegalArgumentException.class, () -> bus.subscribe(NumberEvent.class, null));
    }

    private record NumberEvent(int value) implements ClientEvent {
    }

    private record OtherEvent() implements ClientEvent {
    }
}
