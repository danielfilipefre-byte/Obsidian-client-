package com.obsidian.client.hud;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

public final class HudEditorScreen extends Screen {
    private static final int PANEL_WIDTH = 176;
    private final HudManager hudManager;
    private HudWidget selected;
    private boolean dragging;
    private int dragOffsetX;
    private int dragOffsetY;

    public HudEditorScreen(HudManager hudManager) {
        super(Text.translatable("screen.obsidian.hud_editor"));
        this.hudManager = hudManager;
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        context.fill(0, 0, width, height, 0xB20B0A10);
        drawGrid(context);
        MinecraftClient client = MinecraftClient.getInstance();
        hudManager.render(context, client);
        drawSelectedOutline(context);
        drawPanel(context, client);
        super.render(context, mouseX, mouseY, delta);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int panelX = width - PANEL_WIDTH - 12;
        int listTop = 104;
        if (button == GLFW.GLFW_MOUSE_BUTTON_LEFT && mouseX >= panelX && mouseY >= listTop && mouseY < listTop + hudManager.widgets().length * 18) {
            int index = (int) ((mouseY - listTop) / 18);
            HudWidget widget = hudManager.widgets()[index];
            selected = widget;
            hudManager.toggle(widget);
            return true;
        }
        if (button == GLFW.GLFW_MOUSE_BUTTON_LEFT && mouseX >= panelX && mouseY >= 73 && mouseY < 86) {
            hudManager.setSnapToGrid(!hudManager.snapToGrid());
            return true;
        }
        if (button == GLFW.GLFW_MOUSE_BUTTON_RIGHT && selected != null) {
            hudManager.cycleColor(selected);
            return true;
        }
        if (button == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            selected = hudManager.widgetAt(mouseX, mouseY);
            if (selected != null) {
                dragging = true;
                dragOffsetX = (int) mouseX - selected.x();
                dragOffsetY = (int) mouseY - selected.y();
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double deltaX, double deltaY) {
        if (dragging && selected != null && button == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            hudManager.move(selected, (int) mouseX - dragOffsetX, (int) mouseY - dragOffsetY, width, height);
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, deltaX, deltaY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (button == GLFW.GLFW_MOUSE_BUTTON_LEFT && dragging) {
            dragging = false;
            hudManager.save();
            return true;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (selected != null && keyCode == GLFW.GLFW_KEY_C) {
            hudManager.cycleColor(selected);
            return true;
        }
        if (selected != null && keyCode == GLFW.GLFW_KEY_H) {
            hudManager.toggle(selected);
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_G) {
            hudManager.setSnapToGrid(!hudManager.snapToGrid());
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public void close() {
        hudManager.save();
        super.close();
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    private void drawGrid(DrawContext context) {
        int color = 0x337F6AA0;
        for (int x = 8; x < width; x += 16) {
            context.fill(x, 0, x + 1, height, color);
        }
        for (int y = 8; y < height; y += 16) {
            context.fill(0, y, width, y + 1, color);
        }
    }

    private void drawSelectedOutline(DrawContext context) {
        if (selected == null || !selected.enabled()) {
            return;
        }
        int left = selected.x() - 5;
        int top = selected.y() - 4;
        int right = selected.x() + selected.width() + 5;
        int bottom = selected.y() + selected.height() + 4;
        int color = 0xDDBB9BF0;
        context.fill(left, top, right, top + 1, color);
        context.fill(left, bottom - 1, right, bottom, color);
        context.fill(left, top, left + 1, bottom, color);
        context.fill(right - 1, top, right, bottom, color);
    }

    private void drawPanel(DrawContext context, MinecraftClient client) {
        int left = width - PANEL_WIDTH - 12;
        int top = 24;
        context.fill(left, top, width - 12, Math.min(height - 14, top + 184), 0xEE121019);
        context.fill(left, top, width - 12, top + 1, 0xFF9074B7);
        context.drawTextWithShadow(client.textRenderer, "OBSIDIAN HUD", left + 10, top + 11, 0xFFEDE7F5);
        context.drawTextWithShadow(client.textRenderer, "Arraste para reposicionar", left + 10, top + 27, 0xFFAAA2B2);
        context.drawTextWithShadow(client.textRenderer, "Snap: " + (hudManager.snapToGrid() ? "ON" : "OFF") + "  [G]", left + 10, top + 49, 0xFFC9B9DC);
        context.drawTextWithShadow(client.textRenderer, "Cor [C]  ·  Visibilidade [H]", left + 10, top + 62, 0xFFAAA2B2);
        int rowY = top + 80;
        for (HudWidget widget : hudManager.widgets()) {
            boolean active = widget.enabled();
            int color = widget == selected ? 0xFF352B43 : 0xFF1C1923;
            context.fill(left + 7, rowY - 3, width - 19, rowY + 13, color);
            context.fill(left + 9, rowY + 2, left + 15, rowY + 8, active ? (0xFF000000 | widget.color()) : 0xFF5C5664);
            String name = widget.displayName() + (active ? "" : "  OFF");
            context.drawTextWithShadow(client.textRenderer, name, left + 21, rowY, active ? 0xFFEDE7F5 : 0xFF827B89);
            rowY += 18;
        }
        context.drawTextWithShadow(client.textRenderer, "Clique na lista para alternar", left + 10, rowY + 5, 0xFF77717E);
        context.drawTextWithShadow(client.textRenderer, "ESC para salvar e fechar", left + 10, rowY + 18, 0xFF77717E);
    }
}
