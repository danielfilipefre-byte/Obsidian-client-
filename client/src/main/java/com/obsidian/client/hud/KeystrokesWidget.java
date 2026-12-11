package com.obsidian.client.hud;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.option.KeyBinding;

public final class KeystrokesWidget extends HudWidget {
    private static final int KEY_WIDTH = 16;
    private static final int KEY_HEIGHT = 13;
    private static final int GAP = 2;

    public KeystrokesWidget() {
        super("keystrokes", "Keystrokes", 12, 54, 0xA98AD8);
    }

    @Override
    public int width() {
        return 52;
    }

    @Override
    public int height() {
        return 69;
    }

    @Override
    public void render(DrawContext context, MinecraftClient client) {
        drawPanel(context);
        int row = KEY_HEIGHT + GAP;
        drawKey(context, client, "W", client.options.forwardKey, 18, 0);
        drawKey(context, client, "A", client.options.leftKey, 0, row);
        drawKey(context, client, "S", client.options.backKey, 18, row);
        drawKey(context, client, "D", client.options.rightKey, 36, row);
        drawKey(context, client, "J", client.options.jumpKey, 0, row * 2);
        drawKey(context, client, "SP", client.options.sprintKey, 18, row * 2);
        drawKey(context, client, "L", client.options.attackKey, 0, row * 3);
        drawKey(context, client, "R", client.options.useKey, 18, row * 3);
    }

    private void drawKey(DrawContext context, MinecraftClient client, String label, KeyBinding binding, int offsetX, int offsetY) {
        int x1 = x() + offsetX;
        int y1 = y() + offsetY;
        context.fill(x1, y1, x1 + KEY_WIDTH, y1 + KEY_HEIGHT, binding.isPressed() ? 0xFF735A93 : 0xFF24212B);
        context.drawTextWithShadow(client.textRenderer, label, x1 + 4, y1 + 3, 0xFFECE8F3);
    }
}
