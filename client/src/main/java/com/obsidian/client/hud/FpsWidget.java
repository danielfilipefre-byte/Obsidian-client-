package com.obsidian.client.hud;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;

public final class FpsWidget extends HudWidget {
    private String text = "FPS --";
    private int cachedFps = -1;

    public FpsWidget() {
        super("fps", "FPS", 12, 12, 0xB496DD);
    }

    @Override
    public int width() {
        return 70;
    }

    @Override
    public int height() {
        return 10;
    }

    @Override
    public void tick(MinecraftClient client, long tick) {
        int current = MinecraftClient.getCurrentFps();
        if (current != cachedFps) {
            cachedFps = current;
            text = "FPS " + current;
        }
    }

    @Override
    public void render(DrawContext context, MinecraftClient client) {
        drawPanel(context);
        drawText(context, client, text, 3, 1);
    }
}
