package com.obsidian.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class FabricMetadataTest {
    @Test
    void packagedMetadataTargetsTheClientInitializer() throws Exception {
        try (InputStream stream = getClass().getResourceAsStream("/fabric.mod.json")) {
            assertNotNull(stream, "fabric.mod.json must be available on the runtime classpath");
            JsonObject metadata = JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8))
                    .getAsJsonObject();

            assertEquals("obsidian-client", metadata.get("id").getAsString());
            assertEquals("client", metadata.get("environment").getAsString());
            assertEquals("0.1.0", metadata.get("version").getAsString());

            JsonArray entrypoints = metadata.getAsJsonObject("entrypoints").getAsJsonArray("client");
            assertEquals(1, entrypoints.size());
            assertEquals(ObsidianClient.class.getName(), entrypoints.get(0).getAsString());
            assertEquals("obsidian-client.mixins.json", metadata.getAsJsonArray("mixins").get(0).getAsString());
            assertEquals(">=21", metadata.getAsJsonObject("depends").get("java").getAsString());
        }
    }
}
