package com.obsidian.client.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Pattern;

public final class HudConfigStore {
    private static final Logger LOGGER = LoggerFactory.getLogger("obsidian-client/config");
    private static final Pattern WIDGET_ID = Pattern.compile("[a-z][a-z0-9_-]{0,63}");
    private static final int MAX_COORDINATE = 8192;

    private final Path file;
    private final Gson gson = new GsonBuilder().setPrettyPrinting().create();

    public HudConfigStore(Path file) {
        this.file = file.toAbsolutePath().normalize();
    }

    public HudSettings load() {
        if (!Files.isRegularFile(file)) {
            return defaults();
        }
        try {
            JsonElement parsed = JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8));
            if (!parsed.isJsonObject()) {
                return defaults();
            }
            JsonObject root = parsed.getAsJsonObject();
            int schema = readInt(root, "schemaVersion", 0);
            if (schema < 0 || schema > HudSettings.SCHEMA_VERSION) {
                LOGGER.warn("Ignoring HUD config with unsupported schema version {}", schema);
                return defaults();
            }

            boolean snapToGrid = readBoolean(root, "snapToGrid", true);
            Map<String, HudSettings.WidgetLayout> widgets = new LinkedHashMap<>();
            JsonElement widgetElement = root.get("widgets");
            if (widgetElement != null && widgetElement.isJsonObject()) {
                for (Map.Entry<String, JsonElement> entry : widgetElement.getAsJsonObject().entrySet()) {
                    if (!WIDGET_ID.matcher(entry.getKey()).matches() || !entry.getValue().isJsonObject()) {
                        continue;
                    }
                    JsonObject layout = entry.getValue().getAsJsonObject();
                    widgets.put(entry.getKey(), new HudSettings.WidgetLayout(
                            clamp(readInt(layout, "x", 0), 0, MAX_COORDINATE),
                            clamp(readInt(layout, "y", 0), 0, MAX_COORDINATE),
                            readInt(layout, "color", 0xC2A5F2) & 0x00FFFFFF,
                            readBoolean(layout, "enabled", true)));
                }
            }
            return new HudSettings(snapToGrid, widgets);
        } catch (IOException | RuntimeException exception) {
            LOGGER.warn("Ignoring invalid HUD config; defaults will be used", exception);
            return defaults();
        }
    }

    public void save(HudSettings settings) throws IOException {
        Path parent = file.getParent();
        if (parent == null) {
            throw new IOException("HUD config path has no parent directory");
        }
        Files.createDirectories(parent);
        Path temporary = Files.createTempFile(parent, "obsidian-client-", ".tmp");
        boolean moved = false;
        try {
            Files.writeString(temporary, gson.toJson(toJson(settings)), StandardCharsets.UTF_8);
            try {
                Files.move(temporary, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException exception) {
                Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING);
            }
            moved = true;
        } finally {
            if (!moved) {
                Files.deleteIfExists(temporary);
            }
        }
    }

    private static JsonObject toJson(HudSettings settings) {
        JsonObject root = new JsonObject();
        root.addProperty("schemaVersion", HudSettings.SCHEMA_VERSION);
        root.addProperty("snapToGrid", settings.snapToGrid());
        JsonObject widgets = new JsonObject();
        settings.widgets().forEach((id, layout) -> {
            if (!WIDGET_ID.matcher(id).matches()) {
                return;
            }
            JsonObject value = new JsonObject();
            value.addProperty("x", clamp(layout.x(), 0, MAX_COORDINATE));
            value.addProperty("y", clamp(layout.y(), 0, MAX_COORDINATE));
            value.addProperty("color", layout.color() & 0x00FFFFFF);
            value.addProperty("enabled", layout.enabled());
            widgets.add(id, value);
        });
        root.add("widgets", widgets);
        return root;
    }

    private static int readInt(JsonObject object, String key, int fallback) {
        JsonElement value = object.get(key);
        if (value == null || !value.isJsonPrimitive()) {
            return fallback;
        }
        JsonPrimitive primitive = value.getAsJsonPrimitive();
        if (!primitive.isNumber()) {
            return fallback;
        }
        try {
            return primitive.getAsInt();
        } catch (NumberFormatException exception) {
            return fallback;
        }
    }

    private static boolean readBoolean(JsonObject object, String key, boolean fallback) {
        JsonElement value = object.get(key);
        if (value == null || !value.isJsonPrimitive() || !value.getAsJsonPrimitive().isBoolean()) {
            return fallback;
        }
        return value.getAsBoolean();
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    private static HudSettings defaults() {
        return new HudSettings(true, Map.of());
    }
}
