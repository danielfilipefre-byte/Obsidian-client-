package com.obsidian.client.config;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HudConfigStoreTest {
    @TempDir
    Path temporaryDirectory;

    @Test
    void settingsRoundTripThroughAnAtomicConfigFile() throws IOException {
        HudConfigStore store = new HudConfigStore(temporaryDirectory.resolve("config/obsidian.json"));
        HudSettings settings = new HudSettings(false, Map.of(
                "fps", new HudSettings.WidgetLayout(24, 32, 0x7E57C2, false)));

        store.save(settings);
        HudSettings loaded = store.load();

        assertFalse(loaded.snapToGrid());
        assertEquals(new HudSettings.WidgetLayout(24, 32, 0x7E57C2, false), loaded.widgets().get("fps"));
        assertTrue(Files.isRegularFile(temporaryDirectory.resolve("config/obsidian.json")));
    }

    @Test
    void clampsCoordinatesAndRejectsUnsafeWidgetKeys() throws IOException {
        Path config = temporaryDirectory.resolve("obsidian.json");
        Files.writeString(config, """
                {"schemaVersion":1,"snapToGrid":true,"widgets":{
                  "fps":{"x":-90,"y":999999,"color":-1,"enabled":true},
                  "../escape":{"x":1,"y":1,"color":0,"enabled":true}
                }}
                """);

        HudSettings loaded = new HudConfigStore(config).load();

        assertEquals(new HudSettings.WidgetLayout(0, 8192, 0xFFFFFF, true), loaded.widgets().get("fps"));
        assertFalse(loaded.widgets().containsKey("../escape"));
    }

    @Test
    void malformedJsonFallsBackToSafeDefaults() throws IOException {
        Path config = temporaryDirectory.resolve("obsidian.json");
        Files.writeString(config, "{not-json");

        HudSettings loaded = new HudConfigStore(config).load();

        assertTrue(loaded.snapToGrid());
        assertTrue(loaded.widgets().isEmpty());
    }
}
