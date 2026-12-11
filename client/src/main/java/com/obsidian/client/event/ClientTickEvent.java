package com.obsidian.client.event;

import net.minecraft.client.MinecraftClient;

public final class ClientTickEvent implements ClientEvent {
    public static final ClientTickEvent INSTANCE = new ClientTickEvent();

    private MinecraftClient client;
    private long tick;

    private ClientTickEvent() {
    }

    public ClientTickEvent update(MinecraftClient client, long tick) {
        this.client = client;
        this.tick = tick;
        return this;
    }

    public MinecraftClient client() {
        return client;
    }

    public long tick() {
        return tick;
    }
}
