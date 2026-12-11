package com.obsidian.client.event;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;

public final class HudRenderEvent implements ClientEvent {
    public static final HudRenderEvent INSTANCE = new HudRenderEvent();

    private DrawContext context;
    private RenderTickCounter tickCounter;

    private HudRenderEvent() {
    }

    public HudRenderEvent update(DrawContext context, RenderTickCounter tickCounter) {
        this.context = context;
        this.tickCounter = tickCounter;
        return this;
    }

    public DrawContext context() {
        return context;
    }

    public RenderTickCounter tickCounter() {
        return tickCounter;
    }

    public void clear() {
        context = null;
        tickCounter = null;
    }
}
