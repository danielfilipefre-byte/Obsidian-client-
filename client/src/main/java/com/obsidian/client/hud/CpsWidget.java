package com.obsidian.client.hud;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;

public final class CpsWidget extends HudWidget {
    private final CpsCounter counter;
    private String text = "CPS 0";

    public CpsWidget(CpsCounter counter) {
        super("cps", "CPS", 12, 32, 0xA9C9B5);
        this.counter = counter;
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
        int cps = counter.leftClicksPerSecond(System.nanoTime());
        text = "CPS " + cps;
    }

    @Override
    public void render(DrawContext context, MinecraftClient client) {
        drawPanel(context);
        drawText(context, client, text, 3, 1);
    }
}
