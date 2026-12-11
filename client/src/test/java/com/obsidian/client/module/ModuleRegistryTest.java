package com.obsidian.client.module;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ModuleRegistryTest {
    @Test
    void cachesRegistrationOrderAndRejectsDuplicateIds() {
        ModuleRegistry registry = new ModuleRegistry();
        ClientModule first = new TestModule("first");
        ClientModule second = new TestModule("second");
        registry.register(first);
        registry.register(second);

        assertEquals(2, registry.renderSnapshot().length);
        assertEquals(first, registry.renderSnapshot()[0]);
        assertEquals(second, registry.get("second"));
        assertThrows(IllegalArgumentException.class, () -> registry.register(new TestModule("first")));
    }

    @Test
    void enableTransitionsCallHooksExactlyOnce() {
        TestModule module = new TestModule("toggle");
        module.setEnabled(true);
        module.setEnabled(true);
        module.setEnabled(false);

        assertFalse(module.enabled());
        assertEquals(1, module.enableCount);
        assertEquals(1, module.disableCount);
    }

    private static final class TestModule extends ClientModule {
        private int enableCount;
        private int disableCount;

        private TestModule(String id) {
            super(id, id, false);
        }

        @Override
        protected void onEnable() {
            enableCount++;
        }

        @Override
        protected void onDisable() {
            disableCount++;
        }
    }
}
