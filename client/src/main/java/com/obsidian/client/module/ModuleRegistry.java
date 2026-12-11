package com.obsidian.client.module;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/** Registration is a startup/configuration operation; frame iteration uses the cached array. */
public final class ModuleRegistry {
    private final Map<String, ClientModule> byId = new LinkedHashMap<>();
    private ClientModule[] snapshot = new ClientModule[0];

    public synchronized void register(ClientModule module) {
        if (module == null) {
            throw new IllegalArgumentException("Module is required");
        }
        if (byId.putIfAbsent(module.id(), module) != null) {
            throw new IllegalArgumentException("Duplicate module id: " + module.id());
        }
        snapshot = byId.values().toArray(ClientModule[]::new);
    }

    public ClientModule get(String id) {
        return byId.get(id);
    }

    public ClientModule[] renderSnapshot() {
        return snapshot;
    }

    public Collection<ClientModule> all() {
        return Collections.unmodifiableCollection(new ArrayList<>(byId.values()));
    }
}
