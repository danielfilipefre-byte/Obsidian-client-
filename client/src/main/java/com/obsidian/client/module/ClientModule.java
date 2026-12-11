package com.obsidian.client.module;

public abstract class ClientModule {
    private final String id;
    private final String displayName;
    private boolean enabled;

    protected ClientModule(String id, String displayName, boolean enabled) {
        if (id == null || id.isBlank() || displayName == null || displayName.isBlank()) {
            throw new IllegalArgumentException("Module id and display name are required");
        }
        this.id = id;
        this.displayName = displayName;
        this.enabled = enabled;
    }

    public final String id() {
        return id;
    }

    public final String displayName() {
        return displayName;
    }

    public final boolean enabled() {
        return enabled;
    }

    public final void setEnabled(boolean enabled) {
        if (this.enabled == enabled) {
            return;
        }
        this.enabled = enabled;
        if (enabled) {
            onEnable();
        } else {
            onDisable();
        }
    }

    protected void onEnable() {
    }

    protected void onDisable() {
    }
}
