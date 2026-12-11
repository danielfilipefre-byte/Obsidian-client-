package com.obsidian.client.hud;

import com.obsidian.client.config.HudConfigStore;
import com.obsidian.client.config.HudSettings;
import com.obsidian.client.module.ClientModule;
import com.obsidian.client.module.ModuleRegistry;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

public final class HudManager {
    private static final Logger LOGGER = LoggerFactory.getLogger("obsidian-client/hud");
    private static final int GRID_SIZE = 8;

    private final HudConfigStore configStore;
    private final CpsCounter cpsCounter;
    private final ModuleRegistry modules = new ModuleRegistry();
    private final HudWidget[] widgets;
    private final Map<String, HudWidget> byId = new HashMap<>();
    private boolean snapToGrid;
    private long ticks;

    public HudManager(HudConfigStore configStore) {
        this.configStore = configStore;
        this.cpsCounter = new CpsCounter();
        modules.register(new FpsWidget());
        modules.register(new CpsWidget(cpsCounter));
        modules.register(new KeystrokesWidget());
        modules.register(new ArmorWidget());
        ClientModule[] registered = modules.renderSnapshot();
        widgets = new HudWidget[registered.length];
        for (int index = 0; index < registered.length; index++) {
            HudWidget widget = (HudWidget) registered[index];
            widgets[index] = widget;
            byId.put(widget.id(), widget);
        }
        apply(configStore.load());
    }

    public CpsCounter cpsCounter() {
        return cpsCounter;
    }

    public HudWidget[] widgets() {
        return widgets;
    }

    public boolean snapToGrid() {
        return snapToGrid;
    }

    public void setSnapToGrid(boolean snapToGrid) {
        this.snapToGrid = snapToGrid;
        save();
    }

    public void tick(MinecraftClient client) {
        ticks++;
        for (HudWidget widget : widgets) {
            if (widget.enabled()) {
                widget.tick(client, ticks);
            }
        }
    }

    public void render(DrawContext context, MinecraftClient client) {
        for (HudWidget widget : widgets) {
            if (widget.enabled()) {
                widget.render(context, client);
            }
        }
    }

    public HudWidget widgetAt(double mouseX, double mouseY) {
        for (int index = widgets.length - 1; index >= 0; index--) {
            if (widgets[index].contains(mouseX, mouseY)) {
                return widgets[index];
            }
        }
        return null;
    }

    public HudWidget widget(String id) {
        return byId.get(id);
    }

    public void move(HudWidget widget, int x, int y, int screenWidth, int screenHeight) {
        int boundedX = clamp(x, 0, Math.max(0, screenWidth - widget.width()));
        int boundedY = clamp(y, 0, Math.max(0, screenHeight - widget.height()));
        if (snapToGrid) {
            boundedX = Math.round((float) boundedX / GRID_SIZE) * GRID_SIZE;
            boundedY = Math.round((float) boundedY / GRID_SIZE) * GRID_SIZE;
            boundedX = Math.min(boundedX, Math.max(0, screenWidth - widget.width()));
            boundedY = Math.min(boundedY, Math.max(0, screenHeight - widget.height()));
        }
        widget.moveTo(boundedX, boundedY);
    }

    public void toggle(HudWidget widget) {
        widget.setEnabled(!widget.enabled());
        save();
    }

    public void cycleColor(HudWidget widget) {
        int[] palette = {0xB496DD, 0xA9C9B5, 0xD2A8BE, 0x89B9D8, 0xE3BF82};
        int next = 0;
        for (int index = 0; index < palette.length; index++) {
            if (palette[index] == widget.color()) {
                next = (index + 1) % palette.length;
                break;
            }
        }
        widget.setColor(palette[next]);
        save();
    }

    public void save() {
        Map<String, HudSettings.WidgetLayout> layouts = new HashMap<>();
        for (HudWidget widget : widgets) {
            layouts.put(widget.id(), new HudSettings.WidgetLayout(widget.x(), widget.y(), widget.color(), widget.enabled()));
        }
        try {
            configStore.save(new HudSettings(snapToGrid, layouts));
        } catch (IOException exception) {
            LOGGER.warn("Unable to save HUD settings", exception);
        }
    }

    private void apply(HudSettings settings) {
        snapToGrid = settings.snapToGrid();
        settings.widgets().forEach((id, layout) -> {
            HudWidget widget = byId.get(id);
            if (widget != null) {
                widget.moveTo(layout.x(), layout.y());
                widget.setColor(layout.color());
                widget.setEnabled(layout.enabled());
            }
        });
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }
}
