package com.obsidian.client.config;

import java.util.Map;

public record HudSettings(boolean snapToGrid, Map<String, WidgetLayout> widgets) {
    public static final int SCHEMA_VERSION = 1;

    public HudSettings {
        widgets = Map.copyOf(widgets);
    }

    public record WidgetLayout(int x, int y, int color, boolean enabled) {
    }
}
