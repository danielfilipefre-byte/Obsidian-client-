package com.obsidian.client.hud;

import com.obsidian.client.module.ClientModule;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;

public abstract class HudWidget extends ClientModule {
    private static final int PANEL_COLOR = 0xB80B0A10;
    private int x;
    private int y;
    private int color;

    protected HudWidget(String id, String name, int x, int y, int color) {
        super(id, name, true);
        this.x = x;
        this.y = y;
        this.color = color & 0x00FFFFFF;
    }

    public final int x() {
        return x;
    }

    public final int y() {
        return y;
    }

    public final int color() {
        return color;
    }

    public final void moveTo(int x, int y) {
        this.x = Math.max(0, x);
        this.y = Math.max(0, y);
    }

    public final void setColor(int color) {
        this.color = color & 0x00FFFFFF;
    }

    public abstract int width();

    public abstract int height();

    public void tick(MinecraftClient client, long tick) {
    }

    public abstract void render(DrawContext context, MinecraftClient client);

    public final boolean contains(double mouseX, double mouseY) {
        return enabled() && mouseX >= x && mouseX <= x + width() && mouseY >= y && mouseY <= y + height();
    }

    protected final void drawPanel(DrawContext context) {
        context.fill(x - 3, y - 2, x + width() + 3, y + height() + 2, PANEL_COLOR);
        context.fill(x - 3, y - 2, x - 1, y + height() + 2, 0xFF000000 | color);
    }

    protected final void drawText(DrawContext context, MinecraftClient client, String text, int offsetX, int offsetY) {
        context.drawTextWithShadow(client.textRenderer, text, x + offsetX, y + offsetY, 0xFFECE8F3);
    }
}
